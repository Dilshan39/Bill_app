package com.example.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.entities.BillCycleEntity
import com.example.data.entities.BillEntity
import kotlinx.coroutines.flow.Flow

data class BillWithCycles(
  @Embedded val bill: BillEntity,
  @Relation(parentColumn = "id", entityColumn = "bill_id") val cycles: List<BillCycleEntity>,
)

@Dao
interface BillDao {
  @Query("SELECT * FROM bills WHERE is_deleted = 0 ORDER BY due_day_of_month ASC, title ASC")
  fun observeAllActive(): Flow<List<BillEntity>>

  @Transaction
  @Query("SELECT * FROM bills WHERE is_deleted = 0 ORDER BY due_day_of_month ASC, title ASC")
  fun observeBillsWithCycles(): Flow<List<BillWithCycles>>

  @Transaction
  @Query("SELECT * FROM bills ORDER BY created_at_millis DESC")
  fun observeAllBillsWithCyclesIncludingDeleted(): Flow<List<BillWithCycles>>

  @Query("SELECT COUNT(*) FROM bills WHERE is_active = 1 AND is_deleted = 0")
  fun observeActiveBillCount(): Flow<Int>

  @Transaction
  @Query("SELECT * FROM bills WHERE id = :id LIMIT 1")
  suspend fun getBillWithCyclesById(id: String): BillWithCycles?

  @Query("SELECT * FROM bills WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): BillEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(bill: BillEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCycle(cycle: BillCycleEntity)

  @Update suspend fun update(bill: BillEntity)

  @Transaction
  suspend fun createBillWithInitialCycle(bill: BillEntity, initialCycle: BillCycleEntity) {
    upsert(bill)
    insertCycle(initialCycle)
  }

  @Query(
    "UPDATE bills SET is_deleted = 1, updated_at_millis = :updatedAtMillis WHERE id = :billId"
  )
  suspend fun softDelete(billId: String, updatedAtMillis: Long)
}
