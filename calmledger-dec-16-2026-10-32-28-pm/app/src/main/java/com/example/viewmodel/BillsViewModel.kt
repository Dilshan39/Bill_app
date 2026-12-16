package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.entities.CategoryEntity
import com.example.data.entities.PaymentEntity
import com.example.data.repository.BillUpsertRequest
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.PaymentEditRequest
import com.example.data.repository.SettingsRepository
import com.example.domain.BillFrequency
import com.example.domain.CelebrationStickerCatalog
import com.example.domain.ObligationCalculations
import com.example.domain.ObligationFilter
import com.example.domain.ObligationMetrics
import com.example.domain.ObligationSort
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTargetType
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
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

data class BillCardUiModel(
  val billId: String,
  val cycleId: String?,
  val title: String,
  val categoryId: String?,
  val categoryName: String,
  val categoryColorHex: Long,
  val dueDateEpochMillis: Long,
  val cycleNumber: Int,
  val frequency: BillFrequency,
  val customIntervalDays: Int?,
  val contactName: String,
  val contactPhone: String,
  val notes: String,
  val createdAtMillis: Long,
  val metrics: ObligationMetrics,
  val payments: List<PaymentEntity> = emptyList(),
)

data class BillsScreenUiData(
  val totalBillsCount: Int = 0,
  val totalPendingMinor: Long = 0L,
  val totalPaidMinor: Long = 0L,
  val items: List<BillCardUiModel> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val searchQuery: String = "",
  val selectedFilter: ObligationFilter = ObligationFilter.ALL,
  val selectedSort: ObligationSort = ObligationSort.DUE_DATE,
)

data class BillFormState(
  val isVisible: Boolean = false,
  val editingBillId: String? = null,
  val editingCycleId: String? = null,
  val title: String = "",
  val categoryId: String? = null,
  val targetAmountText: String = "",
  val paidSoFarText: String = "0",
  val dueDateEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
  val contactName: String = "",
  val contactPhone: String = "",
  val notes: String = "",
  val frequency: BillFrequency = BillFrequency.MONTHLY,
  val customIntervalDaysText: String = "30",
  val titleError: String? = null,
  val targetAmountError: String? = null,
  val paidSoFarError: String? = null,
  val customIntervalError: String? = null,
  val submitError: String? = null,
  val isSaving: Boolean = false,
)

private data class BillQueryParams(
  val searchQuery: String = "",
  val filter: ObligationFilter = ObligationFilter.ALL,
  val sort: ObligationSort = ObligationSort.DUE_DATE,
)

class BillsViewModel(
  private val ledgerRepository: CalmLedgerRepository,
  private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {

  private val queryParams = MutableStateFlow(BillQueryParams())

  private val _formState = MutableStateFlow(BillFormState())
  val formState: StateFlow<BillFormState> = _formState.asStateFlow()

  private val _selectedBillForDetail = MutableStateFlow<BillCardUiModel?>(null)
  val selectedBillForDetail: StateFlow<BillCardUiModel?> = _selectedBillForDetail.asStateFlow()

  private val _pendingDeleteBill = MutableStateFlow<BillCardUiModel?>(null)
  val pendingDeleteBill: StateFlow<BillCardUiModel?> = _pendingDeleteBill.asStateFlow()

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

  val uiState: StateFlow<UiState<BillsScreenUiData>> =
    combine(ledgerRepository.observeBillsOverview(), queryParams) { overview, params ->
        val categoryById = overview.billCategories.associateBy { it.id }
        val paymentsByCycleId =
          overview.payments
            .filter { !it.isDeleted && it.billCycleId != null }
            .groupBy { it.billCycleId!! }
        val now = DateTimeUtils.nowEpochMillis()

        val allModels =
          overview.billsWithCycles
            .filter { !it.bill.isDeleted }
            .map { group ->
              val activeCycle =
                group.cycles.filter { !it.isDeleted }.maxByOrNull { it.cycleNumber }
              val targetMinor = activeCycle?.expectedAmountMinor ?: group.bill.amountMinor
              val paidMinor = activeCycle?.paidAmountMinor ?: 0L
              val dueMillis = activeCycle?.dueDateEpochMillis ?: now
              val category = group.bill.categoryId?.let { categoryById[it] }
              val cyclePayments =
                activeCycle?.let { paymentsByCycleId[it.id].orEmpty() }
                  ?.sortedByDescending { it.paidAtEpochMillis }
                  .orEmpty()
              val metrics =
                ObligationCalculations.evaluateObligation(
                  targetMinor = targetMinor,
                  paidMinor = paidMinor,
                  dueDateEpochMillis = dueMillis,
                  nowEpochMillis = now,
                )
              BillCardUiModel(
                billId = group.bill.id,
                cycleId = activeCycle?.id,
                title = group.bill.title,
                categoryId = group.bill.categoryId,
                categoryName = category?.name ?: "Other",
                categoryColorHex = category?.colorHex ?: 0xFF52796F,
                dueDateEpochMillis = dueMillis,
                cycleNumber = activeCycle?.cycleNumber ?: 1,
                frequency = group.bill.frequency,
                customIntervalDays = group.bill.customIntervalDays,
                contactName = group.bill.contactName,
                contactPhone = group.bill.contactPhone,
                notes = group.bill.notes,
                createdAtMillis = group.bill.createdAtMillis,
                metrics = metrics,
                payments = cyclePayments,
              )
            }

        val query = params.searchQuery.trim().lowercase()
        val filtered =
          allModels.filter { item ->
            val matchesQuery =
              query.isEmpty() ||
                item.title.lowercase().contains(query) ||
                item.categoryName.lowercase().contains(query) ||
                item.contactName.lowercase().contains(query) ||
                item.contactPhone.lowercase().contains(query) ||
                item.notes.lowercase().contains(query)
            matchesQuery && ObligationCalculations.matchesFilter(item.metrics, params.filter)
          }

        val sorted =
          ObligationCalculations.sortItems(
            items = filtered,
            sort = params.sort,
            dueDateSelector = { it.dueDateEpochMillis },
            remainingSelector = { it.metrics.remainingMinor },
            createdAtSelector = { it.createdAtMillis },
          )

        val totalRemaining = allModels.sumOf { it.metrics.remainingMinor }
        val totalPaid = allModels.sumOf { it.metrics.paidMinor }

        UiState.Success(
          BillsScreenUiData(
            totalBillsCount = allModels.size,
            totalPendingMinor = totalRemaining,
            totalPaidMinor = totalPaid,
            items = sorted,
            categories = overview.billCategories,
            searchQuery = params.searchQuery,
            selectedFilter = params.filter,
            selectedSort = params.sort,
          )
        ) as UiState<BillsScreenUiData>
      }
      .catch { throwable ->
        emit(UiState.Error(throwable.message ?: "Unable to load bills."))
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

  fun openAddBillSheet() {
    val categories = (uiState.value as? UiState.Success)?.data?.categories.orEmpty()
    val defaultCategoryId = categories.firstOrNull()?.id
    _formState.value =
      BillFormState(
        isVisible = true,
        categoryId = defaultCategoryId,
        dueDateEpochMillis = DateTimeUtils.nowEpochMillis(),
      )
  }

  fun openEditBillSheet(item: BillCardUiModel) {
    _selectedBillForDetail.value = null
    _formState.value =
      BillFormState(
        isVisible = true,
        editingBillId = item.billId,
        editingCycleId = item.cycleId,
        title = item.title,
        categoryId = item.categoryId,
        targetAmountText = CurrencyFormatter.minorUnitsToEditableString(item.metrics.targetMinor),
        paidSoFarText = CurrencyFormatter.minorUnitsToEditableString(item.metrics.paidMinor),
        dueDateEpochMillis = item.dueDateEpochMillis,
        contactName = item.contactName,
        contactPhone = item.contactPhone,
        notes = item.notes,
        frequency = item.frequency,
        customIntervalDaysText = (item.customIntervalDays ?: 30).toString(),
      )
  }

  fun dismissBillSheet() {
    _formState.update { it.copy(isVisible = false, isSaving = false, submitError = null) }
  }

  fun onTitleChanged(value: String) {
    _formState.update { it.copy(title = value, titleError = null, submitError = null) }
  }

  fun onCategorySelected(categoryId: String) {
    _formState.update { it.copy(categoryId = categoryId, submitError = null) }
  }

  fun onTargetAmountChanged(value: String) {
    _formState.update {
      it.copy(targetAmountText = value, targetAmountError = null, submitError = null)
    }
  }

  fun onPaidSoFarChanged(value: String) {
    _formState.update {
      it.copy(paidSoFarText = value, paidSoFarError = null, submitError = null)
    }
  }

  fun onDueDateSelected(localEpochMillis: Long) {
    _formState.update { it.copy(dueDateEpochMillis = localEpochMillis, submitError = null) }
  }

  fun onContactNameChanged(value: String) {
    _formState.update { it.copy(contactName = value, submitError = null) }
  }

  fun onContactPhoneChanged(value: String) {
    _formState.update { it.copy(contactPhone = value, submitError = null) }
  }

  fun onNotesChanged(value: String) {
    _formState.update { it.copy(notes = value, submitError = null) }
  }

  fun onFrequencySelected(frequency: BillFrequency) {
    _formState.update {
      it.copy(frequency = frequency, customIntervalError = null, submitError = null)
    }
  }

  fun onCustomIntervalChanged(value: String) {
    _formState.update {
      it.copy(customIntervalDaysText = value, customIntervalError = null, submitError = null)
    }
  }

  fun submitBillForm() {
    val current = _formState.value
    if (current.isSaving) return

    val titleTrimmed = current.title.trim()
    val titleError = if (titleTrimmed.isEmpty()) "Enter a bill name." else null

    val targetMinor = CurrencyFormatter.parseLkrInputToMinor(current.targetAmountText)
    val targetError =
      when {
        current.targetAmountText.trim().isEmpty() -> "Enter a target amount."
        targetMinor == null -> "Enter a valid non-negative amount."
        targetMinor <= 0L -> "Target amount must be greater than zero."
        else -> null
      }

    val paidRaw = current.paidSoFarText.trim()
    val paidMinor = if (paidRaw.isEmpty()) 0L else CurrencyFormatter.parseLkrInputToMinor(paidRaw)
    val paidError =
      if (paidMinor == null || paidMinor < 0L) {
        "Paid amount must be 0 or greater."
      } else {
        null
      }

    val customDays: Int?
    val customError: String?
    if (current.frequency == BillFrequency.CUSTOM) {
      val parsed = current.customIntervalDaysText.trim().toIntOrNull()
      if (parsed == null || parsed <= 0) {
        customDays = null
        customError = "Enter custom days (at least 1)."
      } else {
        customDays = parsed
        customError = null
      }
    } else {
      customDays = null
      customError = null
    }

    if (titleError != null || targetError != null || paidError != null || customError != null) {
      _formState.update {
        it.copy(
          titleError = titleError,
          targetAmountError = targetError,
          paidSoFarError = paidError,
          customIntervalError = customError,
        )
      }
      return
    }

    val validTarget = targetMinor!!
    val validPaid = paidMinor!!

    viewModelScope.launch {
      _formState.update { it.copy(isSaving = true, submitError = null) }
      runCatching {
          ledgerRepository.saveOrUpdateBill(
            BillUpsertRequest(
              billId = current.editingBillId,
              cycleId = current.editingCycleId,
              title = titleTrimmed,
              categoryId = current.categoryId,
              targetAmountMinor = validTarget,
              paidSoFarMinor = validPaid,
              dueDateEpochMillis = current.dueDateEpochMillis,
              contactName = current.contactName,
              contactPhone = current.contactPhone,
              notes = current.notes,
              frequency = current.frequency,
              customIntervalDays = customDays,
            )
          )
        }
        .onSuccess {
          _formState.value = BillFormState(isVisible = false)
        }
        .onFailure { throwable ->
          _formState.update {
            it.copy(
              isSaving = false,
              submitError = throwable.message ?: "Unable to save bill.",
            )
          }
        }
    }
  }

  fun openBillDetails(item: BillCardUiModel) {
    _selectedBillForDetail.value = item
  }

  fun dismissBillDetails() {
    _selectedBillForDetail.value = null
  }

  fun requestDeleteBill(item: BillCardUiModel) {
    _pendingDeleteBill.value = item
  }

  fun dismissDeleteDialog() {
    _pendingDeleteBill.value = null
  }

  fun confirmDeleteBill() {
    val target = _pendingDeleteBill.value ?: return
    viewModelScope.launch {
      runCatching { ledgerRepository.softDeleteBill(target.billId) }
        .onSuccess {
          _pendingDeleteBill.value = null
          if (_selectedBillForDetail.value?.billId == target.billId) {
            _selectedBillForDetail.value = null
          }
        }
    }
  }

  fun openRecordPaymentSheet(item: BillCardUiModel) {
    val cycleId = item.cycleId ?: return
    _selectedBillForDetail.value = null
    _paymentSheetState.value =
      RecordPaymentSheetState(
        isVisible = true,
        targetType = PaymentTargetType.BILL,
        targetId = cycleId,
        targetName = item.title,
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
          ledgerRepository.recordBillPaymentTransaction(
            cycleId = current.targetId,
            amountMinor = validAmount,
            paymentMethod = current.paymentMethod,
            paidAtEpochMillis = current.paidAtEpochMillis,
            note = current.note.ifBlank { "Payment • ${current.targetName}" },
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
              submitError = throwable.message ?: "Unable to record payment.",
            )
          }
        }
    }
  }

  fun dismissCelebration() {
    _celebrationState.value = null
  }

  fun recordQuickBillPayment(item: BillCardUiModel, amountInput: String, note: String = "") {
    val cycleId = item.cycleId ?: return
    val amountMinor = CurrencyFormatter.parseLkrInputToMinor(amountInput) ?: return
    if (amountMinor <= 0L) return

    viewModelScope.launch {
      val now = DateTimeUtils.nowEpochMillis()
      runCatching {
          ledgerRepository.recordBillPaymentTransaction(
            cycleId = cycleId,
            amountMinor = amountMinor,
            paymentMethod = PaymentMethod.CASH,
            paidAtEpochMillis = now,
            note = note.trim().ifEmpty { "Bill payment • ${item.title}" },
            clientRequestKey = UUID.randomUUID().toString(),
          )
        }
        .onSuccess { summary ->
          _selectedBillForDetail.value = null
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

  fun openEditPaymentSheet(payment: PaymentEntity, billTitle: String) {
    _paymentEditSheetState.value =
      PaymentEditSheetState(
        isVisible = true,
        paymentId = payment.id,
        targetName = billTitle,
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

  fun openReceiptForBill(item: BillCardUiModel) {
    val latest = item.payments.firstOrNull()
    _receiptSheetState.value = ReceiptShareSheetState.fromBill(item, latest)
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
