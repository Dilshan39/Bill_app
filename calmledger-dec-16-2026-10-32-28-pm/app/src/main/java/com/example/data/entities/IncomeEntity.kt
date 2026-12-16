package com.example.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.SyncStatus
import com.example.utils.CurrencyFormatter
import java.util.UUID

@Entity(
  tableName = "incomes",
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
      Index(value = ["received_at_epoch_millis"]),
    ],
)
data class IncomeEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val title: String,
  val source: String = "",
  @ColumnInfo(name = "category_id") val categoryId: String? = null,
  @ColumnInfo(name = "amount_minor") val amountMinor: Long,
  @ColumnInfo(name = "currency_code") val currencyCode: String = CurrencyFormatter.DEFAULT_CURRENCY_CODE,
  @ColumnInfo(name = "received_at_epoch_millis") val receivedAtEpochMillis: Long,
  @ColumnInfo(name = "is_recurring") val isRecurring: Boolean = false,
  val notes: String = "",
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
)
