package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.entities.PaymentEntity
import com.example.domain.BillCycleStatus
import com.example.domain.DebtStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
  @Query("SELECT * FROM payments WHERE is_deleted = 0 ORDER BY paid_at_epoch_millis DESC")
  fun observeAllActive(): Flow<List<PaymentEntity>>

  @Query(
    "SELECT * FROM payments WHERE bill_cycle_id = :billCycleId AND is_deleted = 0 ORDER BY paid_at_epoch_millis DESC"
  )
  fun observeByBillCycle(billCycleId: String): Flow<List<PaymentEntity>>

  @Query(
    "SELECT * FROM payments WHERE debt_id = :debtId AND is_deleted = 0 ORDER BY paid_at_epoch_millis DESC"
  )
  fun observeByDebt(debtId: String): Flow<List<PaymentEntity>>

  @Query("SELECT * FROM payments WHERE id = :paymentId LIMIT 1")
  suspend fun getById(paymentId: String): PaymentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(payment: PaymentEntity)

  @Update suspend fun update(payment: PaymentEntity)

  @Query(
    "UPDATE payments SET is_deleted = 1, updated_at_millis = :updatedAtMillis WHERE id = :paymentId"
  )
  suspend fun softDelete(paymentId: String, updatedAtMillis: Long)

  @Query(
    """
    UPDATE bill_cycles
    SET paid_amount_minor = :newPaidMinor,
        status = :newStatus,
        paid_at_millis = :paidAtMillis,
        updated_at_millis = :updatedAtMillis
    WHERE id = :cycleId
    """
  )
  suspend fun applyBillCycleSettlement(
    cycleId: String,
    newPaidMinor: Long,
    newStatus: BillCycleStatus,
    paidAtMillis: Long?,
    updatedAtMillis: Long,
  )

  @Query(
    """
    UPDATE debts
    SET paid_amount_minor = :newPaidMinor,
        remaining_amount_minor = :newRemainingMinor,
        status = :newStatus,
        updated_at_millis = :updatedAtMillis
    WHERE id = :debtId
    """
  )
  suspend fun applyDebtSettlement(
    debtId: String,
    newPaidMinor: Long,
    newRemainingMinor: Long,
    newStatus: DebtStatus,
    updatedAtMillis: Long,
  )

  @Transaction
  suspend fun recordBillCyclePayment(
    payment: PaymentEntity,
    cycleId: String,
    newPaidMinor: Long,
    newStatus: BillCycleStatus,
    updatedAtMillis: Long,
  ) {
    upsert(payment)
    applyBillCycleSettlement(
      cycleId = cycleId,
      newPaidMinor = newPaidMinor,
      newStatus = newStatus,
      paidAtMillis = payment.paidAtEpochMillis,
      updatedAtMillis = updatedAtMillis,
    )
  }

  @Transaction
  suspend fun recordDebtPayment(
    payment: PaymentEntity,
    debtId: String,
    newPaidMinor: Long,
    newRemainingMinor: Long,
    newStatus: DebtStatus,
    updatedAtMillis: Long,
  ) {
    upsert(payment)
    applyDebtSettlement(
      debtId = debtId,
      newPaidMinor = newPaidMinor,
      newRemainingMinor = newRemainingMinor,
      newStatus = newStatus,
      updatedAtMillis = updatedAtMillis,
    )
  }
}
