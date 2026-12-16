package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entities.IncomeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IncomeDao {
  @Query("SELECT * FROM incomes WHERE is_deleted = 0 ORDER BY received_at_epoch_millis DESC")
  fun observeAllActive(): Flow<List<IncomeEntity>>

  @Query("SELECT COALESCE(SUM(amount_minor), 0) FROM incomes WHERE is_deleted = 0")
  fun observeTotalIncomeMinor(): Flow<Long>

  @Query("SELECT COUNT(*) FROM incomes WHERE is_deleted = 0")
  fun observeCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(income: IncomeEntity)

  @Update suspend fun update(income: IncomeEntity)
}
