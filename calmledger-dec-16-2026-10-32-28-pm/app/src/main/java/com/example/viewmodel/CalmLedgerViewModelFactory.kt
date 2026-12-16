package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.AppContainer

class CalmLedgerViewModelFactory(
  private val appContainer: AppContainer,
) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    return when {
      modelClass.isAssignableFrom(AppEntryViewModel::class.java) ->
        AppEntryViewModel(appContainer.settingsRepository, appContainer.ledgerRepository) as T
      modelClass.isAssignableFrom(WelcomeViewModel::class.java) ->
        WelcomeViewModel(appContainer.settingsRepository) as T
      modelClass.isAssignableFrom(HomeViewModel::class.java) ->
        HomeViewModel(appContainer.ledgerRepository, appContainer.settingsRepository) as T
      modelClass.isAssignableFrom(BillsViewModel::class.java) ->
        BillsViewModel(appContainer.ledgerRepository, appContainer.settingsRepository) as T
      modelClass.isAssignableFrom(DebtsViewModel::class.java) ->
        DebtsViewModel(appContainer.ledgerRepository, appContainer.settingsRepository) as T
      modelClass.isAssignableFrom(TransactionsViewModel::class.java) ->
        TransactionsViewModel(appContainer.ledgerRepository) as T
      modelClass.isAssignableFrom(DailySavingPlannerViewModel::class.java) ->
        DailySavingPlannerViewModel(appContainer.ledgerRepository, appContainer.settingsRepository)
          as T
      modelClass.isAssignableFrom(InsightsViewModel::class.java) ->
        InsightsViewModel(appContainer.ledgerRepository) as T
      modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
        SettingsViewModel(appContainer.settingsRepository, appContainer.ledgerRepository) as T
      else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
