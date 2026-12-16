package com.example.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.DebtCategory
import com.example.domain.DebtDirection
import com.example.domain.DebtStatus
import com.example.domain.SyncStatus
import com.example.utils.CurrencyFormatter
import java.util.UUID

@Entity(
  tableName = "debts",
  indices =
    [
      Index(value = ["direction", "status", "is_deleted"]),
      Index(value = ["due_date_epoch_millis"]),
    ],
)
data class DebtEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val title: String,
  @ColumnInfo(name = "counterparty_name") val counterpartyName: String,
  val direction: DebtDirection,
  @ColumnInfo(name = "debt_category") val debtCategory: DebtCategory = DebtCategory.PERSONAL_LOAN,
  @ColumnInfo(name = "principal_amount_minor") val principalAmountMinor: Long,
  @ColumnInfo(name = "paid_amount_minor") val paidAmountMinor: Long = 0L,
  @ColumnInfo(name = "remaining_amount_minor") val remainingAmountMinor: Long,
  @ColumnInfo(name = "currency_code") val currencyCode: String = CurrencyFormatter.DEFAULT_CURRENCY_CODE,
  @ColumnInfo(name = "contact_number") val contactNumber: String = "",
  @ColumnInfo(name = "interest_rate_bps") val interestRateBps: Int = 0,
  @ColumnInfo(name = "installment_amount_minor") val installmentAmountMinor: Long? = null,
  @ColumnInfo(name = "start_date_epoch_millis") val startDateEpochMillis: Long,
  @ColumnInfo(name = "due_date_epoch_millis") val dueDateEpochMillis: Long? = null,
  val status: DebtStatus = DebtStatus.ACTIVE,
  val notes: String = "",
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
) {
  fun effectivePaidMinor(): Long =
    if (paidAmountMinor > 0L) {
      paidAmountMinor
    } else {
      (principalAmountMinor - remainingAmountMinor).coerceAtLeast(0L)
    }
}
