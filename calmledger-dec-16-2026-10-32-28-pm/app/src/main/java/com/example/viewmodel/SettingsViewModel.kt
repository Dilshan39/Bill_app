package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.LedgerOverviewSummary
import com.example.data.repository.SettingsRepository
import com.example.domain.CloudAccountState
import com.example.domain.CloudAuthResult
import com.example.settings.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiData(
  val preferences: UserPreferences,
  val cloudAccountState: CloudAccountState,
  val summary: LedgerOverviewSummary,
  val scheduledNotificationsCount: Int,
  val showGoogleNotConfiguredDialog: Boolean = false,
  val actionError: String? = null,
)

class SettingsViewModel(
  private val settingsRepository: SettingsRepository,
  ledgerRepository: CalmLedgerRepository,
) : ViewModel() {

  private val dialogState = MutableStateFlow(false)
  private val errorState = MutableStateFlow<String?>(null)

  val uiState: StateFlow<UiState<SettingsUiData>> =
    combine(
        settingsRepository.combinedPreferences,
        settingsRepository.cloudAccountState,
        ledgerRepository.observeOverviewSummary(),
        ledgerRepository.observeNotificationCount(),
        combine(dialogState, errorState) { showDialog, err -> showDialog to err },
      ) { prefs, cloudState, summary, notificationCount, uiFlags ->
        UiState.Success(
          SettingsUiData(
            preferences = prefs,
            cloudAccountState = cloudState,
            summary = summary,
            scheduledNotificationsCount = notificationCount,
            showGoogleNotConfiguredDialog = uiFlags.first,
            actionError = uiFlags.second,
          )
        ) as UiState<SettingsUiData>
      }
      .catch { throwable ->
        emit(UiState.Error(throwable.message ?: "Unable to load settings."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading,
      )

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      runCatching { settingsRepository.setNotificationsEnabled(enabled) }
        .onFailure { throwable ->
          errorState.value = throwable.message ?: "Could not update reminder setting."
        }
    }
  }

  fun switchToAccountModeSelection() {
    viewModelScope.launch {
      runCatching { settingsRepository.reopenWelcomeForAccountModeSwitch() }
        .onFailure { throwable ->
          errorState.value = throwable.message ?: "Could not reopen account mode selector."
        }
    }
  }

  fun setThemeMode(themeMode: com.example.settings.AppThemeMode) {
    viewModelScope.launch {
      runCatching { settingsRepository.setThemeMode(themeMode) }
        .onFailure { throwable ->
          errorState.value = throwable.message ?: "Could not update theme preference."
        }
    }
  }

  fun onConnectGoogleAccountClicked() {
    viewModelScope.launch {
      when (val result = settingsRepository.requestGoogleSignIn()) {
        CloudAuthResult.NotConfigured -> dialogState.value = true
        is CloudAuthResult.Authenticated -> Unit
        is CloudAuthResult.Error -> errorState.value = result.message
      }
    }
  }

  fun dismissGoogleDialog() {
    dialogState.value = false
  }

  fun clearError() {
    errorState.value = null
  }
}
