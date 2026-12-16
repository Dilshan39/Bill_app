package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.entities.PaymentEntity
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.DebtUpsertRequest
import com.example.data.repository.PaymentEditRequest
import com.example.data.repository.SettingsRepository
import com.example.domain.CelebrationStickerCatalog
import com.example.domain.DebtCategory
import com.example.domain.DebtDirection
import com.example.domain.DebtStatus
import com.example.domain.ObligationCalculations
import com.example.domain.ObligationFilter
import com.example.domain.ObligationMetrics
import com.example.domain.ObligationSort
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTargetType
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DebtCardUiModel(
  val debtId: String,
  val lenderName: String,
  val debtCategory: DebtCategory,
  val direction: DebtDirection,
  val dueDateEpochMillis: Long?,
  val contactNumber: String,
  val interestRateBps: Int,
  val installmentAmountMinor: Long?,
  val notes: String,
  val status: DebtStatus,
  val createdAtMillis: Long,
  val paymentCount: Int,
  val metrics: ObligationMetrics,
  val payments: List<PaymentEntity> = emptyList(),
)

data class DebtsScreenUiData(
  val totalDebtsCount: Int = 0,
  val totalRemainingDebtMinor: Long = 0L,
  val totalPaidDebtMinor: Long = 0L,
  val totalOwedToMeMinor: Long = 0L,
  val items: List<DebtCardUiModel> = emptyList(),
  val searchQuery: String = "",
  val selectedFilter: ObligationFilter = ObligationFilter.ALL,
  val selectedSort: ObligationSort = ObligationSort.DUE_DATE,
  val selectedCategory: DebtCategory? = null,
)

data class DebtFormState(
  val isVisible: Boolean = false,
  val editingDebtId: String? = null,
  val lenderName: String = "",
  val debtCategory: DebtCategory = DebtCategory.PERSONAL_LOAN,
  val originalAmountText: String = "",
  val paidAmountText: String = "0",
  val dueDateEpochMillis: Long? = DateTimeUtils.nowEpochMillis(),
  val contactNumber: String = "",
  val interestRateText: String = "",
  val installmentAmountText: String = "",
  val notes: String = "",
  val lenderNameError: String? = null,
  val originalAmountError: String? = null,
  val paidAmountError: String? = null,
  val interestRateError: String? = null,
  val installmentAmountError: String? = null,
  val submitError: String? = null,
  val isSaving: Boolean = false,
)

private data class DebtQueryParams(
  val searchQuery: String = "",
  val filter: ObligationFilter = ObligationFilter.ALL,
  val sort: ObligationSort = ObligationSort.DUE_DATE,
  val categoryFilter: DebtCategory? = null,
)

class DebtsViewModel(
  private val ledgerRepository: CalmLedgerRepository,
  private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {

  private val queryParams = MutableStateFlow(DebtQueryParams())

  private val _formState = MutableStateFlow(DebtFormState())
  val formState: StateFlow<DebtFormState> = _formState.asStateFlow()

  private val _selectedDebtForDetail = MutableStateFlow<DebtCardUiModel?>(null)
  val selectedDebtForDetail: StateFlow<DebtCardUiModel?> = _selectedDebtForDetail.asStateFlow()

  private val _pendingDeleteDebt = MutableStateFlow<DebtCardUiModel?>(null)
  val pendingDeleteDebt: StateFlow<DebtCardUiModel?> = _pendingDeleteDebt.asStateFlow()

  private val _paymentSheetState = MutableStateFlow(RecordPaymentSheetState())
  val paymentSheetState: StateFlow<RecordPaymentSheetState> = _paymentSheetState.asStateFlow()

  private val _celebrationState = MutableStateFlow<PaymentCelebrationUiState?>(null)
  val celebrationState: StateFlow<PaymentCelebrationUiState?> = _celebrationState.asStateFlow()

  private val _paymentEditSheetState = MutableStateFlow(PaymentEditSheetState())
  val paymentEditSheetState: StateFlow<PaymentEditSheetState> = _paymentEditSheetState.asStateFlow()

  private val _pendingDeletePayment = MutableStateFlow<PaymentEntity?>(null)
  val pendingDeletePayment: StateFlow<PaymentEntity?> = _pendingDeletePayment.asStateFlow()

  private val _receiptSheetState = MutableStateFlow(ReceiptShareSheetState())
  val receiptSheetState: StateFlow<ReceiptShareSheetState> = _receiptSheetState.asStateFlow()

  private var inMemoryLastStickerIndex: Int? = null

  val uiState: StateFlow<UiState<DebtsScreenUiData>> =
    combine(ledgerRepository.observeDebtsOverview(), queryParams) { overview, params ->
        val now = DateTimeUtils.nowEpochMillis()

        val allModels =
          overview.debtsWithPayments
            .filter { !it.debt.isDeleted && it.debt.status != DebtStatus.ARCHIVED }
            .map { group ->
              val debt = group.debt
              val activePayments =
                group.payments
                  .filter { !it.isDeleted }
                  .sortedByDescending { it.paidAtEpochMillis }
              val metrics =
                ObligationCalculations.evaluateObligation(
                  targetMinor = debt.principalAmountMinor,
                  paidMinor = debt.effectivePaidMinor(),
                  dueDateEpochMillis = debt.dueDateEpochMillis,
                  nowEpochMillis = now,
                )
              DebtCardUiModel(
                debtId = debt.id,
                lenderName = debt.counterpartyName,
                debtCategory = debt.debtCategory,
                direction = debt.direction,
                dueDateEpochMillis = debt.dueDateEpochMillis,
                contactNumber = debt.contactNumber,
                interestRateBps = debt.interestRateBps,
                installmentAmountMinor = debt.installmentAmountMinor,
                notes = debt.notes,
                status = debt.status,
                createdAtMillis = debt.createdAtMillis,
                paymentCount = activePayments.size,
                metrics = metrics,
                payments = activePayments,
              )
            }

        val query = params.searchQuery.trim().lowercase()
        val filtered =
          allModels.filter { item ->
            val matchesQuery =
              query.isEmpty() ||
                item.lenderName.lowercase().contains(query) ||
                item.debtCategory.label.lowercase().contains(query) ||
                item.contactNumber.lowercase().contains(query) ||
                item.notes.lowercase().contains(query)
            val matchesCategory =
              params.categoryFilter == null || item.debtCategory == params.categoryFilter
            matchesQuery &&
              matchesCategory &&
              ObligationCalculations.matchesFilter(item.metrics, params.filter)
          }

        val sorted =
          ObligationCalculations.sortItems(
            items = filtered,
            sort = params.sort,
            dueDateSelector = { it.dueDateEpochMillis },
            remainingSelector = { it.metrics.remainingMinor },
            createdAtSelector = { it.createdAtMillis },
          )

        val totalRemaining =
          allModels
            .filter { it.direction == DebtDirection.OWED_BY_ME }
            .sumOf { it.metrics.remainingMinor }
        val totalPaid =
          allModels
            .filter { it.direction == DebtDirection.OWED_BY_ME }
            .sumOf { it.metrics.paidMinor }

        UiState.Success(
          DebtsScreenUiData(
            totalDebtsCount = allModels.size,
            totalRemainingDebtMinor = totalRemaining,
            totalPaidDebtMinor = totalPaid,
            totalOwedToMeMinor = overview.totalOwedToMeMinor,
            items = sorted,
            searchQuery = params.searchQuery,
            selectedFilter = params.filter,
            selectedSort = params.sort,
            selectedCategory = params.categoryFilter,
          )
        ) as UiState<DebtsScreenUiData>
      }
      .catch { throwable ->
        emit(UiState.Error(throwable.message ?: "Unable to load debts."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading,
      )

  fun onSearchQueryChanged(query: String) {
    queryParams.update { it.copy(searchQuery = query) }
  }

  fun onFilterSelected(filter: ObligationFilter) {
    queryParams.update { it.copy(filter = filter) }
  }

  fun onSortSelected(sort: ObligationSort) {
    queryParams.update { it.copy(sort = sort) }
  }

  fun onCategoryFilterSelected(category: DebtCategory?) {
    queryParams.update { it.copy(categoryFilter = category) }
  }

  fun openAddDebtSheet() {
    _formState.value =
      DebtFormState(
        isVisible = true,
        dueDateEpochMillis = DateTimeUtils.nowEpochMillis(),
      )
  }

  fun openEditDebtSheet(item: DebtCardUiModel) {
    _selectedDebtForDetail.value = null
    val interestText =
      if (item.interestRateBps > 0) {
        BigDecimal(item.interestRateBps)
          .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
          .stripTrailingZeros()
          .toPlainString()
      } else {
        ""
      }
    val installmentText =
      item.installmentAmountMinor?.let { CurrencyFormatter.minorUnitsToEditableString(it) } ?: ""

    _formState.value =
      DebtFormState(
        isVisible = true,
        editingDebtId = item.debtId,
        lenderName = item.lenderName,
        debtCategory = item.debtCategory,
        originalAmountText = CurrencyFormatter.minorUnitsToEditableString(item.metrics.targetMinor),
        paidAmountText = CurrencyFormatter.minorUnitsToEditableString(item.metrics.paidMinor),
        dueDateEpochMillis = item.dueDateEpochMillis,
        contactNumber = item.contactNumber,
        interestRateText = interestText,
        installmentAmountText = installmentText,
        notes = item.notes,
      )
  }

  fun dismissDebtSheet() {
    _formState.update { it.copy(isVisible = false, isSaving = false, submitError = null) }
  }

  fun onLenderNameChanged(value: String) {
    _formState.update { it.copy(lenderName = value, lenderNameError = null, submitError = null) }
  }

  fun onDebtCategorySelected(category: DebtCategory) {
    _formState.update { it.copy(debtCategory = category, submitError = null) }
  }

  fun onOriginalAmountChanged(value: String) {
    _formState.update {
      it.copy(originalAmountText = value, originalAmountError = null, submitError = null)
    }
  }

  fun onPaidAmountChanged(value: String) {
    _formState.update {
      it.copy(paidAmountText = value, paidAmountError = null, submitError = null)
    }
  }

  fun onDueDateSelected(localEpochMillis: Long?) {
    _formState.update { it.copy(dueDateEpochMillis = localEpochMillis, submitError = null) }
  }

  fun onContactNumberChanged(value: String) {
    _formState.update { it.copy(contactNumber = value, submitError = null) }
  }

  fun onInterestRateChanged(value: String) {
    _formState.update {
      it.copy(interestRateText = value, interestRateError = null, submitError = null)
    }
  }

  fun onInstallmentAmountChanged(value: String) {
    _formState.update {
      it.copy(installmentAmountText = value, installmentAmountError = null, submitError = null)
    }
  }

  fun onNotesChanged(value: String) {
    _formState.update { it.copy(notes = value, submitError = null) }
  }

  fun submitDebtForm() {
    val current = _formState.value
    if (current.isSaving) return

    val lenderTrimmed = current.lenderName.trim()
    val lenderError = if (lenderTrimmed.isEmpty()) "Enter a lender name." else null

    val originalMinor = CurrencyFormatter.parseLkrInputToMinor(current.originalAmountText)
    val originalError =
      when {
        current.originalAmountText.trim().isEmpty() -> "Enter original debt amount."
        originalMinor == null -> "Enter a valid non-negative amount."
        originalMinor <= 0L -> "Original amount must be greater than zero."
        else -> null
      }

    val paidRaw = current.paidAmountText.trim()
    val paidMinor = if (paidRaw.isEmpty()) 0L else CurrencyFormatter.parseLkrInputToMinor(paidRaw)
    val paidError =
      if (paidMinor == null || paidMinor < 0L) {
        "Paid amount must be 0 or greater."
      } else {
        null
      }

    val interestRaw = current.interestRateText.trim().replace(",", "")
    val interestBps: Int?
    val interestError: String?
    if (interestRaw.isEmpty()) {
      interestBps = 0
      interestError = null
    } else {
      val decimal = interestRaw.toBigDecimalOrNull()
      if (decimal == null || decimal < BigDecimal.ZERO || decimal > BigDecimal(1000)) {
        interestBps = null
        interestError = "Enter a valid interest % (0 - 1000)."
      } else {
        interestBps = decimal.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toInt()
        interestError = null
      }
    }

    val installmentRaw = current.installmentAmountText.trim()
    val installmentMinor: Long?
    val installmentError: String?
    if (installmentRaw.isEmpty()) {
      installmentMinor = null
      installmentError = null
    } else {
      val parsed = CurrencyFormatter.parseLkrInputToMinor(installmentRaw)
      if (parsed == null || parsed <= 0L) {
        installmentMinor = null
        installmentError = "Installment must be greater than zero."
      } else {
        installmentMinor = parsed
        installmentError = null
      }
    }

    if (
      lenderError != null ||
        originalError != null ||
        paidError != null ||
        interestError != null ||
        installmentError != null
    ) {
      _formState.update {
        it.copy(
          lenderNameError = lenderError,
          originalAmountError = originalError,
          paidAmountError = paidError,
          interestRateError = interestError,
          installmentAmountError = installmentError,
        )
      }
      return
    }

    viewModelScope.launch {
      _formState.update { it.copy(isSaving = true, submitError = null) }
      runCatching {
          ledgerRepository.saveOrUpdateDebt(
            DebtUpsertRequest(
              debtId = current.editingDebtId,
              lenderName = lenderTrimmed,
              debtCategory = current.debtCategory,
              originalAmountMinor = originalMinor!!,
              paidAmountMinor = paidMinor!!,
              dueDateEpochMillis = current.dueDateEpochMillis,
              contactNumber = current.contactNumber,
              interestRateBps = interestBps ?: 0,
              installmentAmountMinor = installmentMinor,
              notes = current.notes,
              direction = DebtDirection.OWED_BY_ME,
            )
          )
        }
        .onSuccess {
          _formState.value = DebtFormState(isVisible = false)
        }
        .onFailure { throwable ->
          _formState.update {
            it.copy(
              isSaving = false,
              submitError = throwable.message ?: "Unable to save loan or debt.",
            )
          }
        }
    }
  }

  fun openDebtDetails(item: DebtCardUiModel) {
    _selectedDebtForDetail.value = item
  }

  fun dismissDebtDetails() {
    _selectedDebtForDetail.value = null
  }

  fun requestDeleteDebt(item: DebtCardUiModel) {
    _pendingDeleteDebt.value = item
  }

  fun dismissDeleteDialog() {
    _pendingDeleteDebt.value = null
  }

  fun confirmDeleteOrArchiveDebt(archiveOnly: Boolean) {
    val target = _pendingDeleteDebt.value ?: return
    viewModelScope.launch {
      runCatching { ledgerRepository.archiveOrDeleteDebt(target.debtId, archiveOnly = archiveOnly) }
        .onSuccess {
          _pendingDeleteDebt.value = null
          if (_selectedDebtForDetail.value?.debtId == target.debtId) {
            _selectedDebtForDetail.value = null
          }
        }
    }
  }

  fun openRecordPaymentSheet(item: DebtCardUiModel) {
    _selectedDebtForDetail.value = null
    _paymentSheetState.value =
      RecordPaymentSheetState(
        isVisible = true,
        targetType = PaymentTargetType.DEBT,
        targetId = item.debtId,
        targetName = item.lenderName,
        targetMinor = item.metrics.targetMinor,
        paidSoFarMinor = item.metrics.paidMinor,
        remainingMinor = item.metrics.remainingMinor,
        dailyTargetMinor = item.metrics.dailyTargetMinor,
        paidAtEpochMillis = DateTimeUtils.nowEpochMillis(),
        activeRequestKey = UUID.randomUUID().toString(),
      )
  }

  fun dismissPaymentSheet() {
    _paymentSheetState.update {
      it.copy(isVisible = false, isSubmitting = false, pendingOverpaymentConfirmMinor = null)
    }
  }

  fun onPaymentAmountChanged(value: String) {
    _paymentSheetState.update {
      it.copy(
        amountText = value,
        amountError = null,
        submitError = null,
        pendingOverpaymentConfirmMinor = null,
      )
    }
  }

  fun applyQuickPaymentAdd(addMinor: Long) {
    _paymentSheetState.update {
      it.copy(
        amountText = QuickAmountHelper.addAmountToInput(it.amountText, addMinor),
        amountError = null,
        submitError = null,
        pendingOverpaymentConfirmMinor = null,
      )
    }
  }

  fun applyPayRemaining() {
    _paymentSheetState.update {
      it.copy(
        amountText = QuickAmountHelper.setExactAmount(it.remainingMinor),
        amountError = null,
        submitError = null,
        pendingOverpaymentConfirmMinor = null,
      )
    }
  }

  fun onPaymentMethodSelected(method: PaymentMethod) {
    _paymentSheetState.update { it.copy(paymentMethod = method, submitError = null) }
  }

  fun onPaymentDateSelected(epochMillis: Long) {
    _paymentSheetState.update { it.copy(paidAtEpochMillis = epochMillis, submitError = null) }
  }

  fun onPaymentNoteChanged(value: String) {
    _paymentSheetState.update { it.copy(note = value, submitError = null) }
  }

  fun dismissOverpaymentConfirm() {
    _paymentSheetState.update { it.copy(pendingOverpaymentConfirmMinor = null) }
  }

  fun submitPayment(confirmOverpayment: Boolean = false) {
    val current = _paymentSheetState.value
    if (current.isSubmitting || !current.isVisible || current.targetId.isBlank()) return

    val parsed = CurrencyFormatter.parseLkrInputToMinor(current.amountText)
    val error =
      when {
        current.amountText.trim().isEmpty() -> "Enter a payment amount."
        parsed == null || parsed <= 0L -> "Amount must be greater than zero."
        parsed > PaymentValidationLimits.MAX_SINGLE_PAYMENT_MINOR ->
          "Amount exceeds single-payment limit."
        else -> null
      }
    if (error != null) {
      _paymentSheetState.update { it.copy(amountError = error) }
      return
    }

    val validAmount = parsed!!
    if (!confirmOverpayment && validAmount > current.remainingMinor) {
      _paymentSheetState.update { it.copy(pendingOverpaymentConfirmMinor = validAmount) }
      return
    }

    viewModelScope.launch {
      _paymentSheetState.update {
        it.copy(isSubmitting = true, submitError = null, pendingOverpaymentConfirmMinor = null)
      }
      runCatching {
          ledgerRepository.recordDebtPaymentTransaction(
            debtId = current.targetId,
            amountMinor = validAmount,
            paymentMethod = current.paymentMethod,
            paidAtEpochMillis = current.paidAtEpochMillis,
            note = current.note.ifBlank { "Repayment • ${current.targetName}" },
            clientRequestKey = current.activeRequestKey,
          )
        }
        .onSuccess { celebrationSummary ->
          _paymentSheetState.value = RecordPaymentSheetState(isVisible = false)
          if (celebrationSummary != null) {
            val lastIdx =
              inMemoryLastStickerIndex
                ?: settingsRepository?.userPreferences?.firstOrNull()?.lastCelebrationStickerIndex
            val sticker = CelebrationStickerCatalog.nextNonRepeatingSticker(lastIdx)
            inMemoryLastStickerIndex = sticker.index
            settingsRepository?.setLastCelebrationStickerIndex(sticker.index)
            _celebrationState.value =
              PaymentCelebrationUiState(
                summary = celebrationSummary,
                sticker = sticker,
                encouragingMessage =
                  CelebrationStickerCatalog.encouragingMessage(
                    isFullyPaid = celebrationSummary.remainingBalanceMinor == 0L,
                    overpaidMinor = celebrationSummary.overpaidMinor,
                  ),
              )
          }
        }
        .onFailure { throwable ->
          _paymentSheetState.update {
            it.copy(
              isSubmitting = false,
              submitError = throwable.message ?: "Unable to record repayment.",
            )
          }
        }
    }
  }

  fun dismissCelebration() {
    _celebrationState.value = null
  }

  fun recordQuickDebtPayment(item: DebtCardUiModel, amountInput: String, note: String = "") {
    val amountMinor = CurrencyFormatter.parseLkrInputToMinor(amountInput) ?: return
    if (amountMinor <= 0L) return

    viewModelScope.launch {
      val now = DateTimeUtils.nowEpochMillis()
      runCatching {
          ledgerRepository.recordDebtPaymentTransaction(
            debtId = item.debtId,
            amountMinor = amountMinor,
            paymentMethod = PaymentMethod.CASH,
            paidAtEpochMillis = now,
            note = note.trim().ifEmpty { "Debt repayment • ${item.lenderName}" },
            clientRequestKey = UUID.randomUUID().toString(),
          )
        }
        .onSuccess { summary ->
          _selectedDebtForDetail.value = null
          if (summary != null) {
            val lastIdx =
              inMemoryLastStickerIndex
                ?: settingsRepository?.userPreferences?.firstOrNull()?.lastCelebrationStickerIndex
            val sticker = CelebrationStickerCatalog.nextNonRepeatingSticker(lastIdx)
            inMemoryLastStickerIndex = sticker.index
            settingsRepository?.setLastCelebrationStickerIndex(sticker.index)
            _celebrationState.value =
              PaymentCelebrationUiState(
                summary = summary,
                sticker = sticker,
                encouragingMessage =
                  CelebrationStickerCatalog.encouragingMessage(
                    isFullyPaid = summary.remainingBalanceMinor == 0L,
                    overpaidMinor = summary.overpaidMinor,
                  ),
              )
          }
        }
    }
  }

  fun openEditPaymentSheet(payment: PaymentEntity, lenderName: String) {
    _paymentEditSheetState.value =
      PaymentEditSheetState(
        isVisible = true,
        paymentId = payment.id,
        targetName = lenderName,
        amountText = CurrencyFormatter.minorUnitsToEditableString(payment.amountMinor),
        paymentMethod = PaymentMethod.fromStorageString(payment.paymentMethod),
        paidAtEpochMillis = payment.paidAtEpochMillis,
        note = payment.note,
      )
  }

  fun dismissEditPaymentSheet() {
    _paymentEditSheetState.update { it.copy(isVisible = false, isSaving = false, submitError = null) }
  }

  fun onEditPaymentAmountChanged(value: String) {
    _paymentEditSheetState.update { it.copy(amountText = value, amountError = null, submitError = null) }
  }

  fun onEditPaymentMethodSelected(method: PaymentMethod) {
    _paymentEditSheetState.update { it.copy(paymentMethod = method, submitError = null) }
  }

  fun onEditPaymentDateSelected(epochMillis: Long) {
    _paymentEditSheetState.update { it.copy(paidAtEpochMillis = epochMillis, submitError = null) }
  }

  fun onEditPaymentNoteChanged(value: String) {
    _paymentEditSheetState.update { it.copy(note = value, submitError = null) }
  }

  fun submitEditPayment() {
    val current = _paymentEditSheetState.value
    if (current.isSaving) return
    val parsed = CurrencyFormatter.parseLkrInputToMinor(current.amountText)
    val error =
      when {
        current.amountText.trim().isEmpty() -> "Enter payment amount."
        parsed == null || parsed <= 0L -> "Amount must be greater than zero."
        parsed > PaymentValidationLimits.MAX_SINGLE_PAYMENT_MINOR ->
          "Amount exceeds maximum limit."
        else -> null
      }
    if (error != null) {
      _paymentEditSheetState.update { it.copy(amountError = error) }
      return
    }
    viewModelScope.launch {
      _paymentEditSheetState.update { it.copy(isSaving = true, submitError = null) }
      runCatching {
          ledgerRepository.updatePaymentTransaction(
            PaymentEditRequest(
              paymentId = current.paymentId,
              amountMinor = parsed!!,
              paymentMethod = current.paymentMethod,
              paidAtEpochMillis = current.paidAtEpochMillis,
              note = current.note,
            )
          )
        }
        .onSuccess { _paymentEditSheetState.value = PaymentEditSheetState(isVisible = false) }
        .onFailure { throwable ->
          _paymentEditSheetState.update {
            it.copy(isSaving = false, submitError = throwable.message ?: "Unable to update payment.")
          }
        }
    }
  }

  fun requestDeletePayment(payment: PaymentEntity) {
    _pendingDeletePayment.value = payment
  }

  fun dismissDeletePaymentDialog() {
    _pendingDeletePayment.value = null
  }

  fun confirmDeletePayment() {
    val target = _pendingDeletePayment.value ?: return
    viewModelScope.launch {
      runCatching { ledgerRepository.softDeletePaymentTransaction(target.id) }
        .onSuccess { _pendingDeletePayment.value = null }
    }
  }

  fun openReceiptForDebt(item: DebtCardUiModel) {
    val latest = item.payments.firstOrNull()
    _receiptSheetState.value = ReceiptShareSheetState.fromDebt(item, latest)
  }

  fun onReceiptPhoneChanged(phone: String) {
    _receiptSheetState.update { it.copy(contactPhone = phone) }
  }

  fun onReceiptMessageChanged(message: String) {
    _receiptSheetState.update { it.copy(messageText = message) }
  }

  fun dismissReceiptSheet() {
    _receiptSheetState.value = ReceiptShareSheetState(isVisible = false)
  }
}
