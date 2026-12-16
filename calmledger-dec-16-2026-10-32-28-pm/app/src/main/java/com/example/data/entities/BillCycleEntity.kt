package com.example.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.BillCycleStatus
import com.example.domain.SyncStatus
import java.util.UUID

@Entity(
  tableName = "bill_cycles",
  foreignKeys =
    [
      ForeignKey(
        entity = BillEntity::class,
        parentColumns = ["id"],
        childColumns = ["bill_id"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices =
    [
      Index(value = ["bill_id"]),
      Index(value = ["status", "due_date_epoch_millis"]),
      Index(value = ["bill_id", "cycle_year_month"], unique = true),
    ],
)
data class BillCycleEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  @ColumnInfo(name = "bill_id") val billId: String,
  @ColumnInfo(name = "cycle_year_month") val cycleYearMonth: String,
  @ColumnInfo(name = "cycle_number") val cycleNumber: Int = 1,
  @ColumnInfo(name = "due_date_epoch_millis") val dueDateEpochMillis: Long,
  @ColumnInfo(name = "expected_amount_minor") val expectedAmountMinor: Long,
  @ColumnInfo(name = "paid_amount_minor") val paidAmountMinor: Long = 0L,
  val status: BillCycleStatus = BillCycleStatus.UPCOMING,
  @ColumnInfo(name = "paid_at_millis") val paidAtMillis: Long? = null,
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
)
