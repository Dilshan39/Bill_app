package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.BillCycleDao
import com.example.data.dao.BillDao
import com.example.data.dao.CategoryDao
import com.example.data.dao.DailySavingRecordDao
import com.example.data.dao.DebtDao
import com.example.data.dao.ExpenseDao
import com.example.data.dao.IncomeDao
import com.example.data.dao.NotificationRecordDao
import com.example.data.dao.PaymentDao
import com.example.data.dao.SavingDao
import com.example.data.dao.UserSettingsDao
import com.example.data.entities.BillCycleEntity
import com.example.data.entities.BillEntity
import com.example.data.entities.CategoryEntity
import com.example.data.entities.DailySavingRecordEntity
import com.example.data.entities.DebtEntity
import com.example.data.entities.ExpenseEntity
import com.example.data.entities.IncomeEntity
import com.example.data.entities.NotificationRecordEntity
import com.example.data.entities.PaymentEntity
import com.example.data.entities.SavingEntity
import com.example.data.entities.UserSettingsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
  entities =
    [
      BillEntity::class,
      BillCycleEntity::class,
      DebtEntity::class,
      PaymentEntity::class,
      IncomeEntity::class,
      ExpenseEntity::class,
      SavingEntity::class,
      DailySavingRecordEntity::class,
      CategoryEntity::class,
      UserSettingsEntity::class,
      NotificationRecordEntity::class,
    ],
  version = 3,
  exportSchema = true,
)
@TypeConverters(CalmLedgerTypeConverters::class)
abstract class CalmLedgerDatabase : RoomDatabase() {
  abstract fun billDao(): BillDao

  abstract fun billCycleDao(): BillCycleDao

  abstract fun debtDao(): DebtDao

  abstract fun paymentDao(): PaymentDao

  abstract fun incomeDao(): IncomeDao

  abstract fun expenseDao(): ExpenseDao

  abstract fun savingDao(): SavingDao

  abstract fun dailySavingRecordDao(): DailySavingRecordDao

  abstract fun categoryDao(): CategoryDao

  abstract fun userSettingsDao(): UserSettingsDao

  abstract fun notificationRecordDao(): NotificationRecordDao

  companion object {
    const val DATABASE_NAME = "calm_ledger.db"

    @Volatile private var instance: CalmLedgerDatabase? = null

    fun getInstance(context: Context): CalmLedgerDatabase {
      return instance
        ?: synchronized(this) {
          instance ?: buildDatabase(context.applicationContext).also { instance = it }
        }
    }

    private fun buildDatabase(appContext: Context): CalmLedgerDatabase {
      val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
      lateinit var db: CalmLedgerDatabase
      db =
        Room.databaseBuilder(appContext, CalmLedgerDatabase::class.java, DATABASE_NAME)
          .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
          .addCallback(
            object : Callback() {
              override fun onCreate(dbHandle: SupportSQLiteDatabase) {
                super.onCreate(dbHandle)
                seedScope.launch { seedDefaults(db) }
              }
            }
          )
          .build()
      return db
    }

    suspend fun seedDefaults(db: CalmLedgerDatabase) {
      db.categoryDao().insertAllIgnore(DatabaseDefaults.defaultCategories())
      if (db.userSettingsDao().getSettings() == null) {
        db.userSettingsDao().upsert(DatabaseDefaults.defaultUserSettings())
      }
    }
  }
}
