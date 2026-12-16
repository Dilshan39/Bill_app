package com.example.settings

enum class AccountMode {
  UNDECIDED,
  LOCAL_ONLY,
  GOOGLE_CLOUD,
}

enum class AppThemeMode {
  SYSTEM_DEFAULT,
  MINT_IVORY,
  SLATE_MIDNIGHT,
  OCEAN_MIST,
}

data class UserPreferences(
  val accountMode: AccountMode = AccountMode.UNDECIDED,
  val onboardingCompleted: Boolean = false,
  val defaultCurrencyCode: String = DEFAULT_CURRENCY_CODE,
  val timezoneId: String = DEFAULT_TIMEZONE_ID,
  val notificationsEnabled: Boolean = true,
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM_DEFAULT,
  val customDailySavingTargetMinor: Long = 0L,
  val lastCelebrationStickerIndex: Int = -1,
) {
  val isLocalMode: Boolean
    get() = accountMode == AccountMode.LOCAL_ONLY

  companion object {
    const val DEFAULT_CURRENCY_CODE = "LKR"
    const val DEFAULT_TIMEZONE_ID = "Asia/Colombo"
  }
}
