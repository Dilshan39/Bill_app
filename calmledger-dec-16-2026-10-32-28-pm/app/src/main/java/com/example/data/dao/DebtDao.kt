package com.example.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.entities.DebtEntity
import com.example.data.entities.PaymentEntity
import com.example.domain.DebtDirection
import com.example.domain.DebtStatus
import kotlinx.coroutines.flow.Flow

data class DebtWithPayments(
  @Embedded val debt: DebtEntity,
  @Relation(parentColumn = "id", entityColumn = "debt_id") val payments: List<PaymentEntity>,
)

@Dao
interface DebtDao {
  @Query("SELECT * FROM debts WHERE is_deleted = 0 ORDER BY status ASC, due_date_epoch_millis ASC")
  fun observeAllActive(): Flow<List<DebtEntity>>

  @Transaction
  @Query("SELECT * FROM debts WHERE is_deleted = 0 ORDER BY status ASC, created_at_millis DESC")
  fun observeDebtsWithPayments(): Flow<List<DebtWithPayments>>

  @Query("SELECT * FROM debts ORDER BY created_at_millis DESC")
  fun observeAllDebtsIncludingDeleted(): Flow<List<DebtEntity>>

  @Query(
    """
    SELECT COALESCE(SUM(remaining_amount_minor), 0)
    FROM debts
    WHERE is_deleted = 0 AND status = 'ACTIVE' AND direction = :direction
    """
  )
  fun observeRemainingByDirectionMinor(direction: DebtDirection): Flow<Long>

  @Query("SELECT COUNT(*) FROM debts WHERE is_deleted = 0 AND status = 'ACTIVE'")
  fun observeActiveDebtCount(): Flow<Int>

  @Query("SELECT * FROM debts WHERE id = :debtId LIMIT 1")
  suspend fun getById(debtId: String): DebtEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(debt: DebtEntity)

  @Update suspend fun update(debt: DebtEntity)

  @Query(
    """
    UPDATE debts
    SET remaining_amount_minor = :remainingAmountMinor,
        status = :status,
        updated_at_millis = :updatedAtMillis
    WHERE id = :debtId
    """
  )
  suspend fun updateBalanceAndStatus(
    debtId: String,
    remainingAmountMinor: Long,
    status: DebtStatus,
    updatedAtMillis: Long,
  )

  @Query(
    "UPDATE debts SET is_deleted = 1, updated_at_millis = :updatedAtMillis WHERE id = :debtId"
  )
  suspend fun softDelete(debtId: String, updatedAtMillis: Long)

  @Query(
    "UPDATE debts SET status = 'ARCHIVED', updated_at_millis = :updatedAtMillis WHERE id = :debtId"
  )
  suspend fun archiveDebt(debtId: String, updatedAtMillis: Long)
}
