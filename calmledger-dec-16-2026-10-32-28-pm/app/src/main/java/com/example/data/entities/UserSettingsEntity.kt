package com.example.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.settings.AccountMode
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
  @PrimaryKey val id: String = DEFAULT_SETTINGS_ID,
  @ColumnInfo(name = "account_mode") val accountMode: AccountMode = AccountMode.UNDECIDED,
  @ColumnInfo(name = "default_currency_code")
  val defaultCurrencyCode: String = CurrencyFormatter.DEFAULT_CURRENCY_CODE,
  @ColumnInfo(name = "timezone_id") val timezoneId: String = DateTimeUtils.DEFAULT_TIMEZONE_ID,
  @ColumnInfo(name = "bill_reminder_hour") val billReminderHour: Int = 9,
  @ColumnInfo(name = "bill_reminder_minute") val billReminderMinute: Int = 0,
  @ColumnInfo(name = "notifications_enabled") val notificationsEnabled: Boolean = true,
  @ColumnInfo(name = "linked_account_uid") val linkedAccountUid: String? = null,
  @ColumnInfo(name = "last_synced_at_millis") val lastSyncedAtMillis: Long? = null,
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
) {
  companion object {
    const val DEFAULT_SETTINGS_ID = "default_user_settings"
  }
}
