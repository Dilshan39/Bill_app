package com.example.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.SyncStatus
import com.example.utils.CurrencyFormatter
import java.util.UUID

/**
 * Dedicated daily saving record stored separately from bill/debt payments.
 * Recording a daily saving never reduces a bill or debt balance.
 */
@Entity(
  tableName = "daily_saving_records",
  indices =
    [
      Index(value = ["date_key", "is_deleted"]),
      Index(value = ["recorded_at_epoch_millis"]),
    ],
)
data class DailySavingRecordEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  @ColumnInfo(name = "date_key") val dateKey: String,
  @ColumnInfo(name = "amount_minor") val amountMinor: Long,
  @ColumnInfo(name = "currency_code") val currencyCode: String = CurrencyFormatter.DEFAULT_CURRENCY_CODE,
  @ColumnInfo(name = "recorded_at_epoch_millis") val recordedAtEpochMillis: Long,
  val note: String = "",
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
)
