package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entities.NotificationRecordEntity
import com.example.domain.NotificationStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationRecordDao {
  @Query(
    "SELECT * FROM notification_records ORDER BY scheduled_at_epoch_millis ASC"
  )
  fun observeAll(): Flow<List<NotificationRecordEntity>>

  @Query("SELECT COUNT(*) FROM notification_records WHERE status = :status")
  fun observeCountByStatus(status: NotificationStatus = NotificationStatus.SCHEDULED): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(record: NotificationRecordEntity)

  @Update suspend fun update(record: NotificationRecordEntity)

  @Query(
    "UPDATE notification_records SET status = :status, updated_at_millis = :updatedAtMillis WHERE id = :id"
  )
  suspend fun updateStatus(id: String, status: NotificationStatus, updatedAtMillis: Long)
}
