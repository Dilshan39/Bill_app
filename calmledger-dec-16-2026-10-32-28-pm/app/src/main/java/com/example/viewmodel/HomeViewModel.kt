package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.LedgerOverviewSummary
import com.example.data.repository.SettingsRepository
import com.example.domain.DailySavingPlannerCalculator
import com.example.domain.DailySavingPlannerSummary
import com.example.settings.UserPreferences
import com.example.utils.DateTimeUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiData(
  val summary: LedgerOverviewSummary,
  val preferences: UserPreferences,
  val currentMonthLabel: String,
  val dailySavingSummary: DailySavingPlannerSummary,
)

class HomeViewModel(
  ledgerRepository: CalmLedgerRepository,
  settingsRepository: SettingsRepository,
) : ViewModel() {

  val uiState: StateFlow<UiState<HomeUiData>> =
    combine(
        ledgerRepository.observeOverviewSummary(),
        settingsRepository.combinedPreferences,
        ledgerRepository.observeDailySavingRecords(),
      ) { summary, prefs, savingRecords ->
        val dailySavingSummary =
          DailySavingPlannerCalculator.calculate(
            records = savingRecords,
            obligationDailyTargetMinor = summary.dailySavingTargetMinor,
            customDailyTargetMinor = prefs.customDailySavingTargetMinor,
            timeZoneId = prefs.timezoneId,
          )
        UiState.Success(
          HomeUiData(
            summary = summary,
            preferences = prefs,
            currentMonthLabel = DateTimeUtils.formatMonthTitle(timeZoneId = prefs.timezoneId),
            dailySavingSummary = dailySavingSummary,
          )
        ) as UiState<HomeUiData>
      }
      .catch { throwable ->
        emit(UiState.Error(throwable.message ?: "Unable to load CalmLedger overview."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading,
      )
}
