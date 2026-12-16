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
  tableName = "payments",
  foreignKeys =
    [
      ForeignKey(
        entity = BillCycleEntity::class,
        parentColumns = ["id"],
        childColumns = ["bill_cycle_id"],
        onDelete = ForeignKey.SET_NULL,
      ),
      ForeignKey(
        entity = DebtEntity::class,
        parentColumns = ["id"],
        childColumns = ["debt_id"],
        onDelete = ForeignKey.SET_NULL,
      ),
    ],
  indices =
    [
      Index(value = ["bill_cycle_id"]),
      Index(value = ["debt_id"]),
      Index(value = ["paid_at_epoch_millis"]),
    ],
)
data class PaymentEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  @ColumnInfo(name = "bill_cycle_id") val billCycleId: String? = null,
  @ColumnInfo(name = "debt_id") val debtId: String? = null,
  @ColumnInfo(name = "amount_minor") val amountMinor: Long,
  @ColumnInfo(name = "currency_code") val currencyCode: String = CurrencyFormatter.DEFAULT_CURRENCY_CODE,
  @ColumnInfo(name = "payment_method") val paymentMethod: String = "Cash",
  @ColumnInfo(name = "paid_at_epoch_millis") val paidAtEpochMillis: Long,
  val note: String = "",
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
)
