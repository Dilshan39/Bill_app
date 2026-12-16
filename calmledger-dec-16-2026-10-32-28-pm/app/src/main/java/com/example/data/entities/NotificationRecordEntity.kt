package com.example.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.NotificationStatus
import com.example.domain.NotificationType
import java.util.UUID

@Entity(
  tableName = "notification_records",
  foreignKeys =
    [
      ForeignKey(
        entity = BillCycleEntity::class,
        parentColumns = ["id"],
        childColumns = ["bill_cycle_id"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = DebtEntity::class,
        parentColumns = ["id"],
        childColumns = ["debt_id"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["bill_cycle_id"]),
      Index(value = ["debt_id"]),
      Index(value = ["status", "scheduled_at_epoch_millis"]),
    ],
)
data class NotificationRecordEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  @ColumnInfo(name = "bill_cycle_id") val billCycleId: String? = null,
  @ColumnInfo(name = "debt_id") val debtId: String? = null,
  val type: NotificationType,
  val title: String,
  val message: String,
  @ColumnInfo(name = "scheduled_at_epoch_millis") val scheduledAtEpochMillis: Long,
  @ColumnInfo(name = "delivered_at_epoch_millis") val deliveredAtEpochMillis: Long? = null,
  val status: NotificationStatus = NotificationStatus.SCHEDULED,
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
)
