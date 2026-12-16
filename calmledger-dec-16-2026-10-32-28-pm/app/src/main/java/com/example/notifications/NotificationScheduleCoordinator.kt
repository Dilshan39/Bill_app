package com.example.notifications

import com.example.data.dao.NotificationRecordDao
import com.example.data.entities.NotificationRecordEntity
import com.example.domain.NotificationStatus
import com.example.utils.DateTimeUtils
import kotlinx.coroutines.flow.Flow

/**
 * Coordinates local reminder record persistence in Room.
 * System-level WorkManager / AlarmManager scheduling for bills & debts will attach here in later phases.
 */
class NotificationScheduleCoordinator(
  private val notificationRecordDao: NotificationRecordDao,
) {
  fun observeAllRecords(): Flow<List<NotificationRecordEntity>> =
    notificationRecordDao.observeAll()

  fun observeScheduledCount(): Flow<Int> =
    notificationRecordDao.observeCountByStatus(NotificationStatus.SCHEDULED)

  suspend fun recordScheduledNotification(record: NotificationRecordEntity) {
    notificationRecordDao.upsert(record)
  }

  suspend fun cancelNotification(recordId: String) {
    notificationRecordDao.updateStatus(
      id = recordId,
      status = NotificationStatus.CANCELLED,
      updatedAtMillis = DateTimeUtils.nowEpochMillis(),
    )
  }
}
