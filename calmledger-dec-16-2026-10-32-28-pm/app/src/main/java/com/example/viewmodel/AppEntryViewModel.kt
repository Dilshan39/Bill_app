package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.SettingsRepository
import com.example.settings.AccountMode
import com.example.settings.AppThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppEntryState {
  data object Loading : AppEntryState

  data object ShowWelcome : AppEntryState

  data object ShowMainApp : AppEntryState

  data class Error(val message: String) : AppEntryState
}

class AppEntryViewModel(
  private val settingsRepository: SettingsRepository,
  private val ledgerRepository: CalmLedgerRepository,
) : ViewModel() {

  init {
    viewModelScope.launch {
      runCatching { ledgerRepository.ensureDatabaseSeeded() }
    }
  }

  val themeMode: StateFlow<AppThemeMode> =
    settingsRepository.userPreferences
      .map { it.themeMode }
      .catch { emit(AppThemeMode.SYSTEM_DEFAULT) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppThemeMode.SYSTEM_DEFAULT,
      )

  val entryState: StateFlow<AppEntryState> =
    settingsRepository.userPreferences
      .map { prefs ->
        if (prefs.onboardingCompleted && prefs.accountMode != AccountMode.UNDECIDED) {
          AppEntryState.ShowMainApp
        } else {
          AppEntryState.ShowWelcome
        }
      }
      .catch { throwable ->
        emit(AppEntryState.Error(throwable.message ?: "Unable to read local preferences."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppEntryState.Loading,
      )
}
