package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.entities.DailySavingRecordEntity
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.DailySavingUpsertRequest
import com.example.data.repository.SettingsRepository
import com.example.domain.DailySavingPlannerCalculator
import com.example.domain.DailySavingPlannerSummary
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DailySavingPlannerUiData(
  val summary: DailySavingPlannerSummary,
  val records: List<DailySavingRecordEntity>,
)

data class DailySavingFormState(
  val isVisible: Boolean = false,
  val editingRecordId: String? = null,
  val amountText: String = "",
  val recordedAtEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
  val note: String = "",
  val amountError: String? = null,
  val submitError: String? = null,
  val isSaving: Boolean = false,
)

data class DailyGoalConfigState(
  val isVisible: Boolean = false,
  val customGoalText: String = "",
  val goalError: String? = null,
)

class DailySavingPlannerViewModel(
  private val ledgerRepository: CalmLedgerRepository,
  private val settingsRepository: SettingsRepository,
) : ViewModel() {

  private val _formState = MutableStateFlow(DailySavingFormState())
  val formState: StateFlow<DailySavingFormState> = _formState.asStateFlow()

  private val _goalConfigState = MutableStateFlow(DailyGoalConfigState())
  val goalConfigState: StateFlow<DailyGoalConfigState> = _goalConfigState.asStateFlow()

  private val _pendingDeleteRecord = MutableStateFlow<DailySavingRecordEntity?>(null)
  val pendingDeleteRecord: StateFlow<DailySavingRecordEntity?> = _pendingDeleteRecord.asStateFlow()

  val uiState: StateFlow<UiState<DailySavingPlannerUiData>> =
    combine(
        ledgerRepository.observeDailySavingRecords(),
        ledgerRepository.observeOverviewSummary(),
        settingsRepository.combinedPreferences,
      ) { records, overview, prefs ->
        val summary =
          DailySavingPlannerCalculator.calculate(
            records = records,
            obligationDailyTargetMinor = overview.dailySavingTargetMinor,
            customDailyTargetMinor = prefs.customDailySavingTargetMinor,
            timeZoneId = prefs.timezoneId,
          )
        UiState.Success(
          DailySavingPlannerUiData(
            summary = summary,
            records = records,
          )
        ) as UiState<DailySavingPlannerUiData>
      }
      .catch { throwable ->
        emit(UiState.Error(throwable.message ?: "Unable to load daily saving planner."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading,
      )

  fun openAddSavingSheet(prefillAmountMinor: Long? = null) {
    _formState.value =
      DailySavingFormState(
        isVisible = true,
        amountText =
          prefillAmountMinor?.takeIf { it > 0L }?.let { CurrencyFormatter.minorUnitsToEditableString(it) }
            .orEmpty(),
        recordedAtEpochMillis = DateTimeUtils.nowEpochMillis(),
      )
  }

  fun openEditSavingSheet(record: DailySavingRecordEntity) {
    _formState.value =
      DailySavingFormState(
        isVisible = true,
        editingRecordId = record.id,
        amountText = CurrencyFormatter.minorUnitsToEditableString(record.amountMinor),
        recordedAtEpochMillis = record.recordedAtEpochMillis,
        note = record.note,
      )
  }

  fun dismissSavingSheet() {
    _formState.update { it.copy(isVisible = false, isSaving = false, submitError = null) }
  }

  fun onAmountChanged(value: String) {
    _formState.update { it.copy(amountText = value, amountError = null, submitError = null) }
  }

  fun applyQuickAddMinor(addMinor: Long) {
    _formState.update {
      it.copy(
        amountText = QuickAmountHelper.addAmountToInput(it.amountText, addMinor),
        amountError = null,
        submitError = null,
      )
    }
  }

  fun applyExactAmountMinor(exactMinor: Long) {
    _formState.update {
      it.copy(
        amountText = QuickAmountHelper.setExactAmount(exactMinor),
        amountError = null,
        submitError = null,
      )
    }
  }

  fun onDateSelected(epochMillis: Long) {
    _formState.update { it.copy(recordedAtEpochMillis = epochMillis, submitError = null) }
  }

  fun onNoteChanged(value: String) {
    _formState.update { it.copy(note = value, submitError = null) }
  }

  fun submitSavingForm() {
    val current = _formState.value
    if (current.isSaving) return

    val parsed = CurrencyFormatter.parseLkrInputToMinor(current.amountText)
    val error =
      when {
        current.amountText.trim().isEmpty() -> "Enter saving amount."
        parsed == null || parsed <= 0L -> "Amount must be greater than zero."
        parsed > PaymentValidationLimits.MAX_SINGLE_PAYMENT_MINOR ->
          "Amount exceeds maximum limit."
        else -> null
      }
    if (error != null) {
      _formState.update { it.copy(amountError = error) }
      return
    }

    viewModelScope.launch {
      _formState.update { it.copy(isSaving = true, submitError = null) }
      runCatching {
          ledgerRepository.saveOrUpdateDailySaving(
            DailySavingUpsertRequest(
              recordId = current.editingRecordId,
              amountMinor = parsed!!,
              recordedAtEpochMillis = current.recordedAtEpochMillis,
              note = current.note,
            )
          )
        }
        .onSuccess { _formState.value = DailySavingFormState(isVisible = false) }
        .onFailure { throwable ->
          _formState.update {
            it.copy(isSaving = false, submitError = throwable.message ?: "Unable to save entry.")
          }
        }
    }
  }

  fun requestDeleteRecord(record: DailySavingRecordEntity) {
    _pendingDeleteRecord.value = record
  }

  fun dismissDeleteDialog() {
    _pendingDeleteRecord.value = null
  }

  fun confirmDeleteRecord() {
    val target = _pendingDeleteRecord.value ?: return
    viewModelScope.launch {
      runCatching { ledgerRepository.softDeleteDailySaving(target.id) }
        .onSuccess { _pendingDeleteRecord.value = null }
    }
  }

  fun openGoalConfigDialog() {
    val currentSummary = (uiState.value as? UiState.Success)?.data?.summary
    val initial =
      if (currentSummary?.isUsingCustomTarget == true) {
        CurrencyFormatter.minorUnitsToEditableString(currentSummary.todayTargetMinor)
      } else {
        ""
      }
    _goalConfigState.value = DailyGoalConfigState(isVisible = true, customGoalText = initial)
  }

  fun dismissGoalConfigDialog() {
    _goalConfigState.value = DailyGoalConfigState(isVisible = false)
  }

  fun onGoalTextChanged(value: String) {
    _goalConfigState.update { it.copy(customGoalText = value, goalError = null) }
  }

  fun saveCustomDailyGoal() {
    val raw = _goalConfigState.value.customGoalText.trim()
    if (raw.isEmpty()) {
      viewModelScope.launch {
        settingsRepository.setCustomDailySavingTargetMinor(0L)
        _goalConfigState.value = DailyGoalConfigState(isVisible = false)
      }
      return
    }
    val parsed = CurrencyFormatter.parseLkrInputToMinor(raw)
    if (parsed == null || parsed < 0L) {
      _goalConfigState.update { it.copy(goalError = "Enter a valid non-negative amount.") }
      return
    }
    viewModelScope.launch {
      settingsRepository.setCustomDailySavingTargetMinor(parsed)
      _goalConfigState.value = DailyGoalConfigState(isVisible = false)
    }
  }

  fun resetToAutoObligationGoal() {
    viewModelScope.launch {
      settingsRepository.setCustomDailySavingTargetMinor(0L)
      _goalConfigState.value = DailyGoalConfigState(isVisible = false)
    }
  }
}
