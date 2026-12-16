package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entities.BillCycleEntity
import com.example.domain.BillCycleStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface BillCycleDao {
  @Query(
    "SELECT * FROM bill_cycles WHERE is_deleted = 0 ORDER BY due_date_epoch_millis ASC"
  )
  fun observeAllActive(): Flow<List<BillCycleEntity>>

  @Query(
    "SELECT * FROM bill_cycles WHERE bill_id = :billId AND is_deleted = 0 ORDER BY due_date_epoch_millis DESC"
  )
  fun observeByBillId(billId: String): Flow<List<BillCycleEntity>>

  @Query(
    """
    SELECT COALESCE(SUM(expected_amount_minor - paid_amount_minor), 0)
    FROM bill_cycles
    WHERE is_deleted = 0
      AND status IN ('UPCOMING', 'DUE_SOON', 'OVERDUE')
      AND expected_amount_minor > paid_amount_minor
    """
  )
  fun observeTotalPendingBillsMinor(): Flow<Long>

  @Query("SELECT * FROM bill_cycles WHERE id = :cycleId LIMIT 1")
  suspend fun getById(cycleId: String): BillCycleEntity?

  @Query(
    "SELECT * FROM bill_cycles WHERE bill_id = :billId AND cycle_year_month = :cycleYearMonth LIMIT 1"
  )
  suspend fun getByBillAndYearMonth(billId: String, cycleYearMonth: String): BillCycleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(cycle: BillCycleEntity)

  @Update suspend fun update(cycle: BillCycleEntity)

  @Query(
    "UPDATE bill_cycles SET is_deleted = 1, updated_at_millis = :updatedAtMillis WHERE bill_id = :billId"
  )
  suspend fun softDeleteByBillId(billId: String, updatedAtMillis: Long)

  @Query(
    """
    UPDATE bill_cycles
    SET paid_amount_minor = :paidAmountMinor,
        status = :status,
        paid_at_millis = :paidAtMillis,
        updated_at_millis = :updatedAtMillis
    WHERE id = :cycleId
    """
  )
  suspend fun updateSettlement(
    cycleId: String,
    paidAmountMinor: Long,
    status: BillCycleStatus,
    paidAtMillis: Long?,
    updatedAtMillis: Long,
  )
}
