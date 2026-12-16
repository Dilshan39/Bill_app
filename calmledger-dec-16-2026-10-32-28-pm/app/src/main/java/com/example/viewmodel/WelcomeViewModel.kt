package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SettingsRepository
import com.example.domain.CloudAuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WelcomeUiState(
  val isSubmitting: Boolean = false,
  val showGoogleNotConfiguredDialog: Boolean = false,
  val errorMessage: String? = null,
)

class WelcomeViewModel(
  private val settingsRepository: SettingsRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(WelcomeUiState())
  val uiState: StateFlow<WelcomeUiState> = _uiState.asStateFlow()

  fun continueWithoutAccount(onEnteredLocalMode: () -> Unit = {}) {
    if (_uiState.value.isSubmitting) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
      runCatching { settingsRepository.activateLocalMode() }
        .onSuccess {
          _uiState.update { it.copy(isSubmitting = false) }
          onEnteredLocalMode()
        }
        .onFailure { throwable ->
          _uiState.update {
            it.copy(
              isSubmitting = false,
              errorMessage = throwable.message ?: "Failed to save Local Mode preference.",
            )
          }
        }
    }
  }

  fun onSignInWithGoogleClicked() {
    if (_uiState.value.isSubmitting) return
    viewModelScope.launch {
      when (val result = settingsRepository.requestGoogleSignIn()) {
        CloudAuthResult.NotConfigured -> {
          _uiState.update { it.copy(showGoogleNotConfiguredDialog = true) }
        }
        is CloudAuthResult.Authenticated -> {
          // Reserved for Phase 06 Firebase Auth integration.
        }
        is CloudAuthResult.Error -> {
          _uiState.update { it.copy(errorMessage = result.message) }
        }
      }
    }
  }

  fun dismissGoogleDialog() {
    _uiState.update { it.copy(showGoogleNotConfiguredDialog = false) }
  }

  fun clearError() {
    _uiState.update { it.copy(errorMessage = null) }
  }
}
