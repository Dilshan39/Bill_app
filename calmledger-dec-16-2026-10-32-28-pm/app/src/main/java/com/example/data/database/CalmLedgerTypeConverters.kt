package com.example.data.database

import androidx.room.TypeConverter
import com.example.domain.BillCycleStatus
import com.example.domain.BillFrequency
import com.example.domain.CategoryKind
import com.example.domain.DebtCategory
import com.example.domain.DebtDirection
import com.example.domain.DebtStatus
import com.example.domain.NotificationStatus
import com.example.domain.NotificationType
import com.example.domain.SyncStatus
import com.example.settings.AccountMode

class CalmLedgerTypeConverters {
  @TypeConverter fun fromSyncStatus(value: SyncStatus): String = value.name

  @TypeConverter
  fun toSyncStatus(value: String): SyncStatus =
    enumValueOfOrDefault(value, SyncStatus.LOCAL_ONLY)

  @TypeConverter fun fromCategoryKind(value: CategoryKind): String = value.name

  @TypeConverter
  fun toCategoryKind(value: String): CategoryKind =
    enumValueOfOrDefault(value, CategoryKind.EXPENSE)

  @TypeConverter fun fromBillFrequency(value: BillFrequency): String = value.name

  @TypeConverter
  fun toBillFrequency(value: String): BillFrequency =
    enumValueOfOrDefault(value, BillFrequency.MONTHLY)

  @TypeConverter fun fromBillCycleStatus(value: BillCycleStatus): String = value.name

  @TypeConverter
  fun toBillCycleStatus(value: String): BillCycleStatus =
    enumValueOfOrDefault(value, BillCycleStatus.UPCOMING)

  @TypeConverter fun fromDebtDirection(value: DebtDirection): String = value.name

  @TypeConverter
  fun toDebtDirection(value: String): DebtDirection =
    enumValueOfOrDefault(value, DebtDirection.OWED_BY_ME)

  @TypeConverter fun fromDebtCategory(value: DebtCategory): String = value.name

  @TypeConverter
  fun toDebtCategory(value: String): DebtCategory =
    enumValueOfOrDefault(value, DebtCategory.PERSONAL_LOAN)

  @TypeConverter fun fromDebtStatus(value: DebtStatus): String = value.name

  @TypeConverter
  fun toDebtStatus(value: String): DebtStatus = enumValueOfOrDefault(value, DebtStatus.ACTIVE)

  @TypeConverter fun fromNotificationType(value: NotificationType): String = value.name

  @TypeConverter
  fun toNotificationType(value: String): NotificationType =
    enumValueOfOrDefault(value, NotificationType.BILL_REMINDER)

  @TypeConverter fun fromNotificationStatus(value: NotificationStatus): String = value.name

  @TypeConverter
  fun toNotificationStatus(value: String): NotificationStatus =
    enumValueOfOrDefault(value, NotificationStatus.SCHEDULED)

  @TypeConverter fun fromAccountMode(value: AccountMode): String = value.name

  @TypeConverter
  fun toAccountMode(value: String): AccountMode =
    enumValueOfOrDefault(value, AccountMode.UNDECIDED)

  private inline fun <reified T : Enum<T>> enumValueOfOrDefault(value: String, default: T): T =
    runCatching { enumValueOf<T>(value) }.getOrDefault(default)
}
