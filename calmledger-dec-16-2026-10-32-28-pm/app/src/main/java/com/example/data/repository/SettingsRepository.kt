package com.example.data.repository

import com.example.data.dao.UserSettingsDao
import com.example.data.database.DatabaseDefaults
import com.example.data.entities.UserSettingsEntity
import com.example.domain.CloudAccountState
import com.example.domain.CloudAuthGateway
import com.example.domain.CloudAuthResult
import com.example.settings.AccountMode
import com.example.settings.UserPreferences
import com.example.settings.UserPreferencesManager
import com.example.utils.DateTimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

class SettingsRepository(
  private val preferencesManager: UserPreferencesManager,
  private val userSettingsDao: UserSettingsDao,
  private val cloudAuthGateway: CloudAuthGateway,
) {
  val userPreferences: Flow<UserPreferences> = preferencesManager.userPreferencesFlow

  val userSettingsEntity: Flow<UserSettingsEntity?> = userSettingsDao.observeSettings()

  val cloudAccountState: StateFlow<CloudAccountState> = cloudAuthGateway.accountState

  val combinedPreferences: Flow<UserPreferences> =
    combine(userPreferences, userSettingsEntity) { prefs, entity ->
      if (entity == null) {
        prefs
      } else {
        prefs.copy(
          defaultCurrencyCode = entity.defaultCurrencyCode,
          timezoneId = entity.timezoneId,
          notificationsEnabled = entity.notificationsEnabled,
        )
      }
    }

  suspend fun activateLocalMode() {
    preferencesManager.selectLocalMode()
    val now = DateTimeUtils.nowEpochMillis()
    val existing = userSettingsDao.getSettings() ?: DatabaseDefaults.defaultUserSettings(now)
    userSettingsDao.upsert(
      existing.copy(accountMode = AccountMode.LOCAL_ONLY, updatedAtMillis = now)
    )
  }

  suspend fun reopenWelcomeForAccountModeSwitch() {
    preferencesManager.resetAccountModeSelection()
    val now = DateTimeUtils.nowEpochMillis()
    val existing = userSettingsDao.getSettings() ?: DatabaseDefaults.defaultUserSettings(now)
    userSettingsDao.upsert(
      existing.copy(accountMode = AccountMode.UNDECIDED, updatedAtMillis = now)
    )
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    preferencesManager.setNotificationsEnabled(enabled)
    val now = DateTimeUtils.nowEpochMillis()
    val existing = userSettingsDao.getSettings() ?: DatabaseDefaults.defaultUserSettings(now)
    userSettingsDao.upsert(
      existing.copy(notificationsEnabled = enabled, updatedAtMillis = now)
    )
  }

  suspend fun setThemeMode(themeMode: com.example.settings.AppThemeMode) {
    preferencesManager.setThemeMode(themeMode)
  }

  suspend fun setCustomDailySavingTargetMinor(targetMinor: Long) {
    preferencesManager.setCustomDailySavingTargetMinor(targetMinor)
  }

  suspend fun setLastCelebrationStickerIndex(index: Int) {
    preferencesManager.setLastCelebrationStickerIndex(index)
  }

  suspend fun requestGoogleSignIn(): CloudAuthResult = cloudAuthGateway.requestGoogleSignIn()
}
