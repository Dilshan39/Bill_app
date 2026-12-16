package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.calmLedgerDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "calm_ledger_preferences")

class UserPreferencesManager(private val dataStore: DataStore<Preferences>) {
  constructor(context: Context) : this(context.applicationContext.calmLedgerDataStore)

  val userPreferencesFlow: Flow<UserPreferences> =
    dataStore.data
      .catch { exception ->
        if (exception is IOException) {
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs ->
        val rawMode = prefs[KEY_ACCOUNT_MODE]
        val mode =
          rawMode?.let { runCatching { AccountMode.valueOf(it) }.getOrNull() }
            ?: AccountMode.UNDECIDED
        val rawTheme = prefs[KEY_THEME_MODE]
        val themeMode =
          rawTheme?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
            ?: AppThemeMode.SYSTEM_DEFAULT
        UserPreferences(
          accountMode = mode,
          onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
          defaultCurrencyCode =
            prefs[KEY_DEFAULT_CURRENCY_CODE] ?: CurrencyFormatter.DEFAULT_CURRENCY_CODE,
          timezoneId = prefs[KEY_TIMEZONE_ID] ?: DateTimeUtils.DEFAULT_TIMEZONE_ID,
          notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: true,
          themeMode = themeMode,
          customDailySavingTargetMinor =
            (prefs[KEY_CUSTOM_DAILY_SAVING_TARGET_MINOR] ?: 0L).coerceAtLeast(0L),
          lastCelebrationStickerIndex = prefs[KEY_LAST_STICKER_INDEX] ?: -1,
        )
      }

  suspend fun selectLocalMode() {
    dataStore.edit { prefs ->
      prefs[KEY_ACCOUNT_MODE] = AccountMode.LOCAL_ONLY.name
      prefs[KEY_ONBOARDING_COMPLETED] = true
      prefs.putIfAbsent(KEY_DEFAULT_CURRENCY_CODE, CurrencyFormatter.DEFAULT_CURRENCY_CODE)
      prefs.putIfAbsent(KEY_TIMEZONE_ID, DateTimeUtils.DEFAULT_TIMEZONE_ID)
    }
  }

  suspend fun resetAccountModeSelection() {
    dataStore.edit { prefs ->
      prefs[KEY_ACCOUNT_MODE] = AccountMode.UNDECIDED.name
      prefs[KEY_ONBOARDING_COMPLETED] = false
    }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    dataStore.edit { prefs -> prefs[KEY_NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setThemeMode(themeMode: AppThemeMode) {
    dataStore.edit { prefs -> prefs[KEY_THEME_MODE] = themeMode.name }
  }

  suspend fun setCustomDailySavingTargetMinor(targetMinor: Long) {
    dataStore.edit { prefs ->
      prefs[KEY_CUSTOM_DAILY_SAVING_TARGET_MINOR] = targetMinor.coerceAtLeast(0L)
    }
  }

  suspend fun setLastCelebrationStickerIndex(index: Int) {
    dataStore.edit { prefs -> prefs[KEY_LAST_STICKER_INDEX] = index }
  }

  private fun MutablePreferences.putIfAbsent(
    key: Preferences.Key<String>,
    value: String,
  ) {
    if (!contains(key)) {
      this[key] = value
    }
  }

  companion object {
    private val KEY_ACCOUNT_MODE = stringPreferencesKey("account_mode")
    private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    private val KEY_DEFAULT_CURRENCY_CODE = stringPreferencesKey("default_currency_code")
    private val KEY_TIMEZONE_ID = stringPreferencesKey("timezone_id")
    private val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    private val KEY_THEME_MODE = stringPreferencesKey("app_theme_mode")
    private val KEY_CUSTOM_DAILY_SAVING_TARGET_MINOR =
      longPreferencesKey("custom_daily_saving_target_minor")
    private val KEY_LAST_STICKER_INDEX = intPreferencesKey("last_celebration_sticker_index")
  }
}
