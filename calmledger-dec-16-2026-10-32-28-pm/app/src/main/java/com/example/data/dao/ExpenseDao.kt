package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entities.ExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
  @Query("SELECT * FROM expenses WHERE is_deleted = 0 ORDER BY spent_at_epoch_millis DESC")
  fun observeAllActive(): Flow<List<ExpenseEntity>>

  @Query("SELECT COALESCE(SUM(amount_minor), 0) FROM expenses WHERE is_deleted = 0")
  fun observeTotalExpenseMinor(): Flow<Long>

  @Query("SELECT COUNT(*) FROM expenses WHERE is_deleted = 0")
  fun observeCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(expense: ExpenseEntity)

  @Update suspend fun update(expense: ExpenseEntity)
}
