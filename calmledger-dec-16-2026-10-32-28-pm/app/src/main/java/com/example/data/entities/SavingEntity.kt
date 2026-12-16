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
  tableName = "savings",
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
      Index(value = ["is_completed", "is_deleted"]),
    ],
)
data class SavingEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  @ColumnInfo(name = "goal_name") val goalName: String,
  @ColumnInfo(name = "category_id") val categoryId: String? = null,
  @ColumnInfo(name = "target_amount_minor") val targetAmountMinor: Long,
  @ColumnInfo(name = "current_amount_minor") val currentAmountMinor: Long = 0L,
  @ColumnInfo(name = "currency_code") val currencyCode: String = CurrencyFormatter.DEFAULT_CURRENCY_CODE,
  @ColumnInfo(name = "target_date_epoch_millis") val targetDateEpochMillis: Long? = null,
  @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
  val notes: String = "",
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
)
