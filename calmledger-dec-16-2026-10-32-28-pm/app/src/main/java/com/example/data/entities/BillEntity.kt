package com.example.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.BillFrequency
import com.example.domain.SyncStatus
import com.example.utils.CurrencyFormatter
import java.util.UUID

@Entity(
  tableName = "bills",
  foreignKeys =
    [
      ForeignKey(
        entity = CategoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["category_id"],
        onDelete = ForeignKey.SET_NULL,
      )
    ],
  indices =
    [
      Index(value = ["category_id"]),
      Index(value = ["is_active", "is_deleted"]),
    ],
)
data class BillEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val title: String,
  @ColumnInfo(name = "category_id") val categoryId: String? = null,
  @ColumnInfo(name = "amount_minor") val amountMinor: Long,
  @ColumnInfo(name = "currency_code") val currencyCode: String = CurrencyFormatter.DEFAULT_CURRENCY_CODE,
  val frequency: BillFrequency = BillFrequency.MONTHLY,
  @ColumnInfo(name = "due_day_of_month") val dueDayOfMonth: Int,
  @ColumnInfo(name = "reminder_days_before") val reminderDaysBefore: Int = 3,
  @ColumnInfo(name = "is_auto_pay") val isAutoPay: Boolean = false,
  @ColumnInfo(name = "is_active") val isActive: Boolean = true,
  @ColumnInfo(name = "contact_name") val contactName: String = "",
  @ColumnInfo(name = "contact_phone") val contactPhone: String = "",
  @ColumnInfo(name = "custom_interval_days") val customIntervalDays: Int? = null,
  val notes: String = "",
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
)
