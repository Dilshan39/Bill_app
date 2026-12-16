package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entities.SavingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingDao {
  @Query("SELECT * FROM savings WHERE is_deleted = 0 ORDER BY is_completed ASC, created_at_millis DESC")
  fun observeAllActive(): Flow<List<SavingEntity>>

  @Query("SELECT COALESCE(SUM(current_amount_minor), 0) FROM savings WHERE is_deleted = 0")
  fun observeTotalSavedMinor(): Flow<Long>

  @Query("SELECT COUNT(*) FROM savings WHERE is_deleted = 0")
  fun observeCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(saving: SavingEntity)

  @Update suspend fun update(saving: SavingEntity)
}
