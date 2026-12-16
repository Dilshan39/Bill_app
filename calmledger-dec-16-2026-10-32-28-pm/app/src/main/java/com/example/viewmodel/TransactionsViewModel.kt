package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.PaymentEditRequest
import com.example.data.repository.PaymentTransactionItem
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTargetType
import com.example.domain.TransactionFilter
import com.example.utils.CurrencyFormatter
import com.example.utils.ReceiptGenerator
import com.example.utils.ReceiptPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransactionsScreenUiData(
  val totalCount: Int = 0,
  val totalAmountMinor: Long = 0L,
  val items: List<PaymentTransactionItem> = emptyList(),
  val searchQuery: String = "",
  val selectedFilter: TransactionFilter = TransactionFilter.ALL,
)

class TransactionsViewModel(
  private val ledgerRepository: CalmLedgerRepository,
) : ViewModel() {

  private val searchQueryFlow = MutableStateFlow("")
  private val selectedFilterFlow = MutableStateFlow(TransactionFilter.ALL)

  private val _editSheetState = MutableStateFlow(PaymentEditSheetState())
  val editSheetState: StateFlow<PaymentEditSheetState> = _editSheetState.asStateFlow()

  private val _pendingDeleteTransaction = MutableStateFlow<PaymentTransactionItem?>(null)
  val pendingDeleteTransaction: StateFlow<PaymentTransactionItem?> =
    _pendingDeleteTransaction.asStateFlow()

  private val _receiptSheetState = MutableStateFlow(ReceiptShareSheetState())
  val receiptSheetState: StateFlow<ReceiptShareSheetState> = _receiptSheetState.asStateFlow()

  val uiState: StateFlow<UiState<TransactionsScreenUiData>> =
    combine(ledgerRepository.observeAllTransactions(), searchQueryFlow, selectedFilterFlow) {
        allTransactions,
        query,
        filter ->
        val normalizedQuery = query.trim().lowercase()
        val filtered =
          allTransactions.filter { item ->
            val matchesQuery =
              normalizedQuery.isEmpty() ||
                item.targetTitle.lowercase().contains(normalizedQuery) ||
                item.note.lowercase().contains(normalizedQuery) ||
                item.paymentMethod.label.lowercase().contains(normalizedQuery) ||
                CurrencyFormatter.formatLkr(item.amountMinor).lowercase().contains(normalizedQuery)
            val matchesFilter =
              when (filter) {
                TransactionFilter.ALL -> true
                TransactionFilter.BILLS -> item.targetType == PaymentTargetType.BILL
                TransactionFilter.DEBTS -> item.targetType == PaymentTargetType.DEBT
                TransactionFilter.CASH -> item.paymentMethod == PaymentMethod.CASH
                TransactionFilter.BANK_TRANSFER ->
                  item.paymentMethod == PaymentMethod.BANK_TRANSFER
                TransactionFilter.CARD -> item.paymentMethod == PaymentMethod.CARD
                TransactionFilter.OTHER -> item.paymentMethod == PaymentMethod.OTHER
              }
            matchesQuery && matchesFilter
          }
        UiState.Success(
          TransactionsScreenUiData(
            totalCount = allTransactions.size,
            totalAmountMinor = filtered.sumOf { it.amountMinor },
            items = filtered,
            searchQuery = query,
            selectedFilter = filter,
          )
        ) as UiState<TransactionsScreenUiData>
      }
      .catch { throwable ->
        emit(UiState.Error(throwable.message ?: "Unable to load transactions."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading,
      )

  fun onSearchQueryChanged(query: String) {
    searchQueryFlow.value = query
  }

  fun onFilterSelected(filter: TransactionFilter) {
    selectedFilterFlow.value = filter
  }

  fun openEditTransaction(item: PaymentTransactionItem) {
    _editSheetState.value =
      PaymentEditSheetState(
        isVisible = true,
        paymentId = item.paymentId,
        targetName = item.targetTitle,
        amountText = CurrencyFormatter.minorUnitsToEditableString(item.amountMinor),
        paymentMethod = item.paymentMethod,
        paidAtEpochMillis = item.paidAtEpochMillis,
        note = item.note,
      )
  }

  fun dismissEditSheet() {
    _editSheetState.update { it.copy(isVisible = false, isSaving = false, submitError = null) }
  }

  fun onEditAmountChanged(value: String) {
    _editSheetState.update { it.copy(amountText = value, amountError = null, submitError = null) }
  }

  fun onEditMethodSelected(method: PaymentMethod) {
    _editSheetState.update { it.copy(paymentMethod = method, submitError = null) }
  }

  fun onEditDateSelected(epochMillis: Long) {
    _editSheetState.update { it.copy(paidAtEpochMillis = epochMillis, submitError = null) }
  }

  fun onEditNoteChanged(value: String) {
    _editSheetState.update { it.copy(note = value, submitError = null) }
  }

  fun submitEditTransaction() {
    val current = _editSheetState.value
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
      _editSheetState.update { it.copy(amountError = error) }
      return
    }

    viewModelScope.launch {
      _editSheetState.update { it.copy(isSaving = true, submitError = null) }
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
        .onSuccess { _editSheetState.value = PaymentEditSheetState(isVisible = false) }
        .onFailure { throwable ->
          _editSheetState.update {
            it.copy(isSaving = false, submitError = throwable.message ?: "Unable to update payment.")
          }
        }
    }
  }

  fun requestDeleteTransaction(item: PaymentTransactionItem) {
    _pendingDeleteTransaction.value = item
  }

  fun dismissDeleteDialog() {
    _pendingDeleteTransaction.value = null
  }

  fun confirmDeleteTransaction() {
    val target = _pendingDeleteTransaction.value ?: return
    viewModelScope.launch {
      runCatching { ledgerRepository.softDeletePaymentTransaction(target.paymentId) }
        .onSuccess { _pendingDeleteTransaction.value = null }
    }
  }

  fun openReceiptForTransaction(item: PaymentTransactionItem) {
    val payload =
      ReceiptPayload(
        itemName = item.targetTitle,
        itemTypeLabel = item.targetType.label,
        paymentAmountMinor = item.amountMinor,
        totalPaidMinor = item.targetPaidMinor,
        originalTargetMinor = item.targetTotalMinor,
        remainingBalanceMinor = item.targetRemainingMinor,
        paymentDateEpochMillis = item.paidAtEpochMillis,
        contactPhone = item.contactPhone,
        paymentMethod = item.paymentMethod.label,
      )
    _receiptSheetState.value =
      ReceiptShareSheetState(
        isVisible = true,
        targetName = item.targetTitle,
        itemTypeLabel = item.targetType.label,
        contactPhone = item.contactPhone,
        messageText = ReceiptGenerator.buildReceiptMessage(payload),
        paymentAmountMinor = item.amountMinor,
        totalPaidMinor = item.targetPaidMinor,
        originalTargetMinor = item.targetTotalMinor,
        remainingBalanceMinor = item.targetRemainingMinor,
        paymentDateEpochMillis = item.paidAtEpochMillis,
      )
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
