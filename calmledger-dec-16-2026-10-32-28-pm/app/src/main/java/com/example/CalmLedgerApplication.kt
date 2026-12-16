package com.example

import android.app.Application
import android.content.Context
import com.example.data.database.CalmLedgerDatabase
import com.example.data.repository.CalmLedgerRepository
import com.example.data.repository.NoOpCloudSyncGateway
import com.example.data.repository.OfflineFirstCalmLedgerRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.CloudAuthGateway
import com.example.domain.LocalOnlyCloudAuthGateway
import com.example.notifications.NotificationScheduleCoordinator
import com.example.settings.UserPreferencesManager

class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  val database: CalmLedgerDatabase by lazy { CalmLedgerDatabase.getInstance(appContext) }

  val preferencesManager: UserPreferencesManager by lazy { UserPreferencesManager(appContext) }

  val cloudAuthGateway: CloudAuthGateway by lazy { LocalOnlyCloudAuthGateway() }

  val ledgerRepository: CalmLedgerRepository by lazy {
    OfflineFirstCalmLedgerRepository(
      database = database,
      cloudSyncGateway = NoOpCloudSyncGateway(),
    )
  }

  val settingsRepository: SettingsRepository by lazy {
    SettingsRepository(
      preferencesManager = preferencesManager,
      userSettingsDao = database.userSettingsDao(),
      cloudAuthGateway = cloudAuthGateway,
    )
  }

  val notificationCoordinator: NotificationScheduleCoordinator by lazy {
    NotificationScheduleCoordinator(database.notificationRecordDao())
  }
}

class CalmLedgerApplication : Application() {
  lateinit var appContainer: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    appContainer = AppContainer(this)
  }
}
