package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.InsightsOverviewState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class InsightsViewModel(
  ledgerRepository: CalmLedgerRepository,
) : ViewModel() {
  val uiState: StateFlow<UiState<InsightsOverviewState>> =
    ledgerRepository
      .observeInsightsOverview()
      .map<InsightsOverviewState, UiState<InsightsOverviewState>> { UiState.Success(it) }
      .catch { throwable ->
        emit(UiState.Error(throwable.message ?: "Unable to load insights."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading,
      )
}
