package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.entities.DailySavingRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailySavingRecordDao {
  @Query(
    "SELECT * FROM daily_saving_records WHERE is_deleted = 0 ORDER BY recorded_at_epoch_millis DESC"
  )
  fun observeAllActive(): Flow<List<DailySavingRecordEntity>>

  @Query("SELECT COALESCE(SUM(amount_minor), 0) FROM daily_saving_records WHERE is_deleted = 0")
  fun observeTotalSavedMinor(): Flow<Long>

  @Query("SELECT COUNT(*) FROM daily_saving_records WHERE is_deleted = 0")
  fun observeCount(): Flow<Int>

  @Query("SELECT * FROM daily_saving_records WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): DailySavingRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(record: DailySavingRecordEntity)

  @Query(
    "UPDATE daily_saving_records SET is_deleted = 1, updated_at_millis = :updatedAtMillis WHERE id = :recordId"
  )
  suspend fun softDelete(recordId: String, updatedAtMillis: Long)
}
