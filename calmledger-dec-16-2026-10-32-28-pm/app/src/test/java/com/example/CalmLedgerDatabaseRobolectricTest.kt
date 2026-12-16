package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.CalmLedgerDatabase
import com.example.data.entities.BillCycleEntity
import com.example.data.entities.BillEntity
import com.example.data.entities.DebtEntity
import com.example.data.entities.ExpenseEntity
import com.example.data.entities.IncomeEntity
import com.example.data.entities.PaymentEntity
import com.example.data.entities.SavingEntity
import com.example.data.repository.OfflineFirstCalmLedgerRepository
import com.example.domain.BillCycleStatus
import com.example.domain.BillFrequency
import com.example.domain.DebtDirection
import com.example.domain.DebtStatus
import com.example.settings.AccountMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalmLedgerDatabaseRobolectricTest {

  private lateinit var database: CalmLedgerDatabase
  private lateinit var repository: OfflineFirstCalmLedgerRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database =
      Room.inMemoryDatabaseBuilder(context, CalmLedgerDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = OfflineFirstCalmLedgerRepository(database = database)
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun ensureDatabaseSeeded_createsNeutralCategoriesAndLkrSettings() = runTest {
    repository.ensureDatabaseSeeded()

    val categories = repository.observeCategories().first()
    val settings = database.userSettingsDao().getSettings()

    assertEquals(14, categories.size)
    val billCategoryNames =
      categories.filter { it.kind == com.example.domain.CategoryKind.BILL }.map { it.name }.toSet()
    assertEquals(
      setOf(
        "Shop Rent",
        "Electricity",
        "Water",
        "Internet",
        "Telephone",
        "Finance",
        "Leasing",
        "Insurance",
        "Other",
      ),
      billCategoryNames,
    )
    assertNotNull(settings)
    assertEquals("LKR", settings?.defaultCurrencyCode)
    assertEquals("Asia/Colombo", settings?.timezoneId)
    assertEquals(AccountMode.UNDECIDED, settings?.accountMode)
  }

  @Test
  fun transactionalBillAndDebtPayments_updateBalancesAndOverviewAccurately() = runTest {
    repository.ensureDatabaseSeeded()
    val now = 1_797_400_000_000L

    val bill =
      BillEntity(
        id = "bill_1",
        title = "CEB Electricity",
        categoryId = "cat_bill_utilities",
        amountMinor = 450_000L, // Rs. 4,500
        frequency = BillFrequency.MONTHLY,
        dueDayOfMonth = 20,
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    val cycle =
      BillCycleEntity(
        id = "cycle_1",
        billId = "bill_1",
        cycleYearMonth = "2026-12",
        dueDateEpochMillis = now + 86_400_000L,
        expectedAmountMinor = 450_000L,
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    repository.createBillWithInitialCycle(bill, cycle)

    val debt =
      DebtEntity(
        id = "debt_1",
        title = "Laptop Installment",
        counterpartyName = "Kusal",
        direction = DebtDirection.OWED_BY_ME,
        principalAmountMinor = 1_000_000L, // Rs. 10,000
        remainingAmountMinor = 1_000_000L,
        startDateEpochMillis = now,
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    repository.saveDebt(debt)

    repository.saveIncome(
      IncomeEntity(
        id = "inc_1",
        title = "Monthly Salary",
        amountMinor = 5_000_000L, // Rs. 50,000
        receivedAtEpochMillis = now,
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    )
    repository.saveExpense(
      ExpenseEntity(
        id = "exp_1",
        title = "Groceries",
        amountMinor = 1_200_000L, // Rs. 12,000
        spentAtEpochMillis = now,
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    )
    repository.saveSavingGoal(
      SavingEntity(
        id = "sav_1",
        goalName = "Emergency Fund",
        targetAmountMinor = 10_000_000L,
        currentAmountMinor = 2_000_000L, // Rs. 20,000
        createdAtMillis = now,
        updatedAtMillis = now,
      )
    )

    val prePayOverview = repository.observeOverviewSummary().first()
    assertEquals(5_000_000L, prePayOverview.totalIncomeMinor)
    assertEquals(1_200_000L, prePayOverview.totalExpenseMinor)
    assertEquals(2_000_000L, prePayOverview.totalSavingsMinor)
    assertEquals(450_000L, prePayOverview.pendingBillsMinor)
    assertEquals(1_000_000L, prePayOverview.activeOwedByMeMinor)
    assertTrue(prePayOverview.hasAnyFinancialRecords)

    // Pay the bill cycle in full
    repository.recordBillCyclePayment(
      payment =
        PaymentEntity(
          id = "pay_bill_1",
          amountMinor = 450_000L,
          paidAtEpochMillis = now + 1000L,
          createdAtMillis = now + 1000L,
          updatedAtMillis = now + 1000L,
        ),
      cycleId = "cycle_1",
    )

    // Pay the debt in full
    repository.recordDebtPayment(
      payment =
        PaymentEntity(
          id = "pay_debt_1",
          amountMinor = 1_000_000L,
          paidAtEpochMillis = now + 2000L,
          createdAtMillis = now + 2000L,
          updatedAtMillis = now + 2000L,
        ),
      debtId = "debt_1",
    )

    val paidCycle = database.billCycleDao().getById("cycle_1")
    val settledDebt = database.debtDao().getById("debt_1")
    val postPayOverview = repository.observeOverviewSummary().first()

    assertEquals(BillCycleStatus.PAID, paidCycle?.status)
    assertEquals(DebtStatus.SETTLED, settledDebt?.status)
    assertEquals(0L, settledDebt?.remainingAmountMinor)
    assertEquals(1_000_000L, settledDebt?.paidAmountMinor)
    assertEquals(0L, postPayOverview.pendingBillsMinor)
    assertEquals(0L, postPayOverview.activeOwedByMeMinor)
  }

  @Test
  fun softDeleteBillAndDebt_preservesPaymentHistory() = runTest {
    repository.ensureDatabaseSeeded()
    val now = 1_797_400_000_000L

    val billId =
      repository.saveOrUpdateBill(
        com.example.data.repository.BillUpsertRequest(
          title = "Fiber Internet",
          categoryId = "cat_bill_connectivity",
          targetAmountMinor = 150_000L,
          paidSoFarMinor = 50_000L,
          dueDateEpochMillis = now + 86_400_000L,
          contactName = "SLT",
          contactPhone = "0112021212",
          notes = "Monthly plan",
          frequency = BillFrequency.MONTHLY,
        )
      )

    val debtId =
      repository.saveOrUpdateDebt(
        com.example.data.repository.DebtUpsertRequest(
          lenderName = "Ruwan",
          debtCategory = com.example.domain.DebtCategory.BORROWED_FROM_PERSON,
          originalAmountMinor = 500_000L,
          paidAmountMinor = 100_000L,
          dueDateEpochMillis = now + 172_800_000L,
          contactNumber = "0771234567",
          interestRateBps = 0,
          installmentAmountMinor = null,
          notes = "Short term",
        )
      )

    // Verify 2 payment history rows created
    val paymentsBefore = database.paymentDao().observeAllActive().first()
    assertEquals(2, paymentsBefore.size)

    repository.softDeleteBill(billId)
    repository.archiveOrDeleteDebt(debtId, archiveOnly = false)

    val activeBills = repository.observeBillsOverview().first().billsWithCycles
    val activeDebts = repository.observeDebtsOverview().first().debtsWithPayments
    val paymentsAfter = database.paymentDao().observeAllActive().first()

    assertTrue(activeBills.isEmpty())
    assertTrue(activeDebts.isEmpty())
    assertEquals(2, paymentsAfter.size)
  }

  @Test
  fun migration1To2_preservesExistingV1BillsDebtsAndUpgradesCategories() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "migration_test_v1_v2.db"
    context.deleteDatabase(dbName)

    // Create a raw v1 SQLite database matching schema 1.json
    val sqliteDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `icon_key` TEXT NOT NULL, `color_hex` INTEGER NOT NULL, `is_system` INTEGER NOT NULL, `sort_order` INTEGER NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_kind_is_deleted` ON `categories` (`kind`, `is_deleted`)")
    sqliteDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name_kind` ON `categories` (`name`, `kind`)")
    sqliteDb.execSQL(
      "INSERT INTO categories VALUES ('cat_bill_utilities', 'Utilities', 'BILL', 'bolt', 123, 1, 1, 100, 100, 'LOCAL_ONLY', 0)"
    )

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `bills` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `category_id` TEXT, `amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `frequency` TEXT NOT NULL, `due_day_of_month` INTEGER NOT NULL, `reminder_days_before` INTEGER NOT NULL, `is_auto_pay` INTEGER NOT NULL, `is_active` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_category_id` ON `bills` (`category_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_is_active_is_deleted` ON `bills` (`is_active`, `is_deleted`)")
    sqliteDb.execSQL(
      "INSERT INTO bills VALUES ('b_v1', 'Legacy Electric', 'cat_bill_utilities', 200000, 'LKR', 'MONTHLY', 15, 3, 0, 1, 'old note', 100, 100, 'LOCAL_ONLY', 0)"
    )

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `bill_cycles` (`id` TEXT NOT NULL, `bill_id` TEXT NOT NULL, `cycle_year_month` TEXT NOT NULL, `due_date_epoch_millis` INTEGER NOT NULL, `expected_amount_minor` INTEGER NOT NULL, `paid_amount_minor` INTEGER NOT NULL, `status` TEXT NOT NULL, `paid_at_millis` INTEGER, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`bill_id`) REFERENCES `bills`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_cycles_bill_id` ON `bill_cycles` (`bill_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_cycles_status_due_date_epoch_millis` ON `bill_cycles` (`status`, `due_date_epoch_millis`)")
    sqliteDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_cycles_bill_id_cycle_year_month` ON `bill_cycles` (`bill_id`, `cycle_year_month`)")
    sqliteDb.execSQL(
      "INSERT INTO bill_cycles VALUES ('c_v1', 'b_v1', '2026-12', 1797400000000, 200000, 50000, 'UPCOMING', NULL, 100, 100, 'LOCAL_ONLY', 0)"
    )

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `debts` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `counterparty_name` TEXT NOT NULL, `direction` TEXT NOT NULL, `principal_amount_minor` INTEGER NOT NULL, `remaining_amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `interest_rate_bps` INTEGER NOT NULL, `start_date_epoch_millis` INTEGER NOT NULL, `due_date_epoch_millis` INTEGER, `status` TEXT NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_direction_status_is_deleted` ON `debts` (`direction`, `status`, `is_deleted`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_due_date_epoch_millis` ON `debts` (`due_date_epoch_millis`)")
    sqliteDb.execSQL(
      "INSERT INTO debts VALUES ('d_v1', 'Legacy Loan', 'Nimal', 'OWED_BY_ME', 500000, 300000, 'LKR', 0, 100, 1797500000000, 'ACTIVE', '', 100, 100, 'LOCAL_ONLY', 0)"
    )

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `payments` (`id` TEXT NOT NULL, `bill_cycle_id` TEXT, `debt_id` TEXT, `amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `payment_method` TEXT NOT NULL, `paid_at_epoch_millis` INTEGER NOT NULL, `note` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`bill_cycle_id`) REFERENCES `bill_cycles`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_bill_cycle_id` ON `payments` (`bill_cycle_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_debt_id` ON `payments` (`debt_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_paid_at_epoch_millis` ON `payments` (`paid_at_epoch_millis`)")

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `incomes` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `source` TEXT NOT NULL, `category_id` TEXT, `amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `received_at_epoch_millis` INTEGER NOT NULL, `is_recurring` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_incomes_category_id` ON `incomes` (`category_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_incomes_received_at_epoch_millis` ON `incomes` (`received_at_epoch_millis`)")

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `expenses` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `merchant` TEXT NOT NULL, `category_id` TEXT, `linked_payment_id` TEXT, `amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `spent_at_epoch_millis` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`linked_payment_id`) REFERENCES `payments`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_category_id` ON `expenses` (`category_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_linked_payment_id` ON `expenses` (`linked_payment_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_spent_at_epoch_millis` ON `expenses` (`spent_at_epoch_millis`)")

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `savings` (`id` TEXT NOT NULL, `goal_name` TEXT NOT NULL, `category_id` TEXT, `target_amount_minor` INTEGER NOT NULL, `current_amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `target_date_epoch_millis` INTEGER, `is_completed` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_category_id` ON `savings` (`category_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_is_completed_is_deleted` ON `savings` (`is_completed`, `is_deleted`)")

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `user_settings` (`id` TEXT NOT NULL, `account_mode` TEXT NOT NULL, `default_currency_code` TEXT NOT NULL, `timezone_id` TEXT NOT NULL, `bill_reminder_hour` INTEGER NOT NULL, `bill_reminder_minute` INTEGER NOT NULL, `notifications_enabled` INTEGER NOT NULL, `linked_account_uid` TEXT, `last_synced_at_millis` INTEGER, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))"
    )

    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `notification_records` (`id` TEXT NOT NULL, `bill_cycle_id` TEXT, `debt_id` TEXT, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `message` TEXT NOT NULL, `scheduled_at_epoch_millis` INTEGER NOT NULL, `delivered_at_epoch_millis` INTEGER, `status` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`bill_cycle_id`) REFERENCES `bill_cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_bill_cycle_id` ON `notification_records` (`bill_cycle_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_debt_id` ON `notification_records` (`debt_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_status_scheduled_at_epoch_millis` ON `notification_records` (`status`, `scheduled_at_epoch_millis`)")

    sqliteDb.version = 1
    sqliteDb.close()

    val migratedDb =
      Room.databaseBuilder(context, CalmLedgerDatabase::class.java, dbName)
        .addMigrations(*com.example.data.database.DatabaseMigrations.ALL_MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    try {
      val migratedBill = migratedDb.billDao().getBillWithCyclesById("b_v1")
      val migratedDebt = migratedDb.debtDao().getById("d_v1")
      val migratedCategories = migratedDb.categoryDao().observeAllActive().first()

      assertNotNull(migratedBill)
      assertEquals("Legacy Electric", migratedBill?.bill?.title)
      assertEquals(1, migratedBill?.cycles?.firstOrNull()?.cycleNumber)

      assertNotNull(migratedDebt)
      assertEquals(200_000L, migratedDebt?.paidAmountMinor) // 500,000 - 300,000 backfilled
      assertEquals(300_000L, migratedDebt?.remainingAmountMinor)

      assertTrue(migratedCategories.any { it.name == "Electricity" })
      assertTrue(migratedCategories.any { it.name == "Leasing" })
    } finally {
      migratedDb.close()
      context.deleteDatabase(dbName)
    }
  }

  @Test
  fun migration2To3_preservesExistingDataAndCreatesDailySavingRecordsTable() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbName = "migration_test_v2_v3.db"
    context.deleteDatabase(dbName)

    val sqliteDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
    // Minimal v2 schema matching Schema 2
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `icon_key` TEXT NOT NULL, `color_hex` INTEGER NOT NULL, `is_system` INTEGER NOT NULL, `sort_order` INTEGER NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_kind_is_deleted` ON `categories` (`kind`, `is_deleted`)")
    sqliteDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name_kind` ON `categories` (`name`, `kind`)")
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `bills` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `category_id` TEXT, `amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `frequency` TEXT NOT NULL, `custom_interval_days` INTEGER, `due_day_of_month` INTEGER NOT NULL, `reminder_days_before` INTEGER NOT NULL, `is_auto_pay` INTEGER NOT NULL, `is_active` INTEGER NOT NULL, `contact_name` TEXT NOT NULL DEFAULT '', `contact_phone` TEXT NOT NULL DEFAULT '', `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_category_id` ON `bills` (`category_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_bills_is_active_is_deleted` ON `bills` (`is_active`, `is_deleted`)")
    sqliteDb.execSQL(
      "INSERT INTO bills VALUES ('b_v2', 'Shop Rent', NULL, 1500000, 'LKR', 'MONTHLY', NULL, 1, 3, 0, 1, 'Owner', '0771234567', '', 100, 100, 'LOCAL_ONLY', 0)"
    )
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `bill_cycles` (`id` TEXT NOT NULL, `bill_id` TEXT NOT NULL, `cycle_year_month` TEXT NOT NULL, `cycle_number` INTEGER NOT NULL DEFAULT 1, `due_date_epoch_millis` INTEGER NOT NULL, `expected_amount_minor` INTEGER NOT NULL, `paid_amount_minor` INTEGER NOT NULL, `status` TEXT NOT NULL, `paid_at_millis` INTEGER, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`bill_id`) REFERENCES `bills`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_cycles_bill_id` ON `bill_cycles` (`bill_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_cycles_status_due_date_epoch_millis` ON `bill_cycles` (`status`, `due_date_epoch_millis`)")
    sqliteDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bill_cycles_bill_id_cycle_year_month` ON `bill_cycles` (`bill_id`, `cycle_year_month`)")
    sqliteDb.execSQL(
      "INSERT INTO bill_cycles VALUES ('c_v2', 'b_v2', '2026-12', 1, 1797400000000, 1500000, 500000, 'UPCOMING', NULL, 100, 100, 'LOCAL_ONLY', 0)"
    )
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `debts` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `counterparty_name` TEXT NOT NULL, `debt_category` TEXT NOT NULL DEFAULT 'PERSONAL_LOAN', `direction` TEXT NOT NULL, `principal_amount_minor` INTEGER NOT NULL, `paid_amount_minor` INTEGER NOT NULL DEFAULT 0, `remaining_amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `interest_rate_bps` INTEGER NOT NULL, `installment_amount_minor` INTEGER, `contact_number` TEXT NOT NULL DEFAULT '', `start_date_epoch_millis` INTEGER NOT NULL, `due_date_epoch_millis` INTEGER, `status` TEXT NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_direction_status_is_deleted` ON `debts` (`direction`, `status`, `is_deleted`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_due_date_epoch_millis` ON `debts` (`due_date_epoch_millis`)")
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `payments` (`id` TEXT NOT NULL, `bill_cycle_id` TEXT, `debt_id` TEXT, `amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `payment_method` TEXT NOT NULL, `paid_at_epoch_millis` INTEGER NOT NULL, `note` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`bill_cycle_id`) REFERENCES `bill_cycles`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_bill_cycle_id` ON `payments` (`bill_cycle_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_debt_id` ON `payments` (`debt_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_payments_paid_at_epoch_millis` ON `payments` (`paid_at_epoch_millis`)")
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `incomes` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `source` TEXT NOT NULL, `category_id` TEXT, `amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `received_at_epoch_millis` INTEGER NOT NULL, `is_recurring` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_incomes_category_id` ON `incomes` (`category_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_incomes_received_at_epoch_millis` ON `incomes` (`received_at_epoch_millis`)")
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `expenses` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `merchant` TEXT NOT NULL, `category_id` TEXT, `linked_payment_id` TEXT, `amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `spent_at_epoch_millis` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`linked_payment_id`) REFERENCES `payments`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_category_id` ON `expenses` (`category_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_linked_payment_id` ON `expenses` (`linked_payment_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_expenses_spent_at_epoch_millis` ON `expenses` (`spent_at_epoch_millis`)")
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `savings` (`id` TEXT NOT NULL, `goal_name` TEXT NOT NULL, `category_id` TEXT, `target_amount_minor` INTEGER NOT NULL, `current_amount_minor` INTEGER NOT NULL, `currency_code` TEXT NOT NULL, `target_date_epoch_millis` INTEGER, `is_completed` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, `sync_status` TEXT NOT NULL, `is_deleted` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_category_id` ON `savings` (`category_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_is_completed_is_deleted` ON `savings` (`is_completed`, `is_deleted`)")
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `user_settings` (`id` TEXT NOT NULL, `account_mode` TEXT NOT NULL, `default_currency_code` TEXT NOT NULL, `timezone_id` TEXT NOT NULL, `bill_reminder_hour` INTEGER NOT NULL, `bill_reminder_minute` INTEGER NOT NULL, `notifications_enabled` INTEGER NOT NULL, `linked_account_uid` TEXT, `last_synced_at_millis` INTEGER, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`))"
    )
    sqliteDb.execSQL(
      "CREATE TABLE IF NOT EXISTS `notification_records` (`id` TEXT NOT NULL, `bill_cycle_id` TEXT, `debt_id` TEXT, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `message` TEXT NOT NULL, `scheduled_at_epoch_millis` INTEGER NOT NULL, `delivered_at_epoch_millis` INTEGER, `status` TEXT NOT NULL, `created_at_millis` INTEGER NOT NULL, `updated_at_millis` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`bill_cycle_id`) REFERENCES `bill_cycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
    )
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_bill_cycle_id` ON `notification_records` (`bill_cycle_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_debt_id` ON `notification_records` (`debt_id`)")
    sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_status_scheduled_at_epoch_millis` ON `notification_records` (`status`, `scheduled_at_epoch_millis`)")
    sqliteDb.version = 2
    sqliteDb.close()

    val migratedDb =
      Room.databaseBuilder(context, CalmLedgerDatabase::class.java, dbName)
        .addMigrations(*com.example.data.database.DatabaseMigrations.ALL_MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    try {
      val preservedBill = migratedDb.billDao().getBillWithCyclesById("b_v2")
      assertNotNull(preservedBill)
      assertEquals("Shop Rent", preservedBill?.bill?.title)
      assertEquals(500_000L, preservedBill?.cycles?.firstOrNull()?.paidAmountMinor)

      val migratedRepo = OfflineFirstCalmLedgerRepository(migratedDb)
      migratedRepo.saveOrUpdateDailySaving(
        com.example.data.repository.DailySavingUpsertRequest(
          amountMinor = 75_000L,
          recordedAtEpochMillis = 1_797_400_000_000L,
          note = "Saved after v2->v3 upgrade",
        )
      )
      val savedRecords = migratedRepo.observeDailySavingRecords().first()
      assertEquals(1, savedRecords.size)
      assertEquals(75_000L, savedRecords.first().amountMinor)
    } finally {
      migratedDb.close()
      context.deleteDatabase(dbName)
    }
  }

  @Test
  fun paymentTransactionEditAndDelete_recalculatesBalancesAndPreservesConsistency() = runTest {
    repository.ensureDatabaseSeeded()
    val now = com.example.utils.DateTimeUtils.nowEpochMillis()

    val billId =
      repository.saveOrUpdateBill(
        com.example.data.repository.BillUpsertRequest(
          title = "Water Utility",
          categoryId = "cat_bill_water",
          targetAmountMinor = 200_000L, // Rs. 2,000
          paidSoFarMinor = 0L,
          dueDateEpochMillis = now + 86_400_000L,
          contactName = "NWSDB",
          contactPhone = "0112223334",
          notes = "",
          frequency = BillFrequency.MONTHLY,
        )
      )
    val cycleId = database.billDao().getBillWithCyclesById(billId)!!.cycles.first().id

    val summary1 =
      repository.recordBillPaymentTransaction(
        cycleId = cycleId,
        amountMinor = 50_000L,
        paymentMethod = com.example.domain.PaymentMethod.CASH,
        paidAtEpochMillis = now,
        note = "Initial part",
        clientRequestKey = "req-1",
      )
    assertNotNull(summary1)
    assertEquals(150_000L, summary1?.remainingBalanceMinor)

    // Duplicate clientRequestKey is rejected safely
    val duplicate =
      repository.recordBillPaymentTransaction(
        cycleId = cycleId,
        amountMinor = 50_000L,
        paymentMethod = com.example.domain.PaymentMethod.CASH,
        paidAtEpochMillis = now,
        note = "Duplicate",
        clientRequestKey = "req-1",
      )
    assertEquals(null, duplicate)

    val tx = repository.observeAllTransactions().first().single()
    repository.updatePaymentTransaction(
      com.example.data.repository.PaymentEditRequest(
        paymentId = tx.paymentId,
        amountMinor = 200_000L,
        paymentMethod = com.example.domain.PaymentMethod.BANK_TRANSFER,
        paidAtEpochMillis = now,
        note = "Full settlement",
      )
    )
    val cycleAfterEdit = database.billCycleDao().getById(cycleId)!!
    assertEquals(200_000L, cycleAfterEdit.paidAmountMinor)
    assertEquals(BillCycleStatus.PAID, cycleAfterEdit.status)

    repository.softDeletePaymentTransaction(tx.paymentId)
    val cycleAfterDelete = database.billCycleDao().getById(cycleId)!!
    assertEquals(0L, cycleAfterDelete.paidAmountMinor)
    assertEquals(BillCycleStatus.UPCOMING, cycleAfterDelete.status)
  }

  @Test
  fun dailySavingRecords_neverReduceBillOrDebtBalances() = runTest {
    repository.ensureDatabaseSeeded()
    val now = com.example.utils.DateTimeUtils.nowEpochMillis()

    val billId =
      repository.saveOrUpdateBill(
        com.example.data.repository.BillUpsertRequest(
          title = "Leasing",
          categoryId = "cat_bill_leasing",
          targetAmountMinor = 400_000L,
          paidSoFarMinor = 0L,
          dueDateEpochMillis = now + 86_400_000L,
          contactName = "",
          contactPhone = "",
          notes = "",
          frequency = BillFrequency.MONTHLY,
        )
      )
    val debtId =
      repository.saveOrUpdateDebt(
        com.example.data.repository.DebtUpsertRequest(
          lenderName = "Commercial Bank",
          debtCategory = com.example.domain.DebtCategory.PERSONAL_LOAN,
          originalAmountMinor = 600_000L,
          paidAmountMinor = 100_000L,
          dueDateEpochMillis = now + 172_800_000L,
          contactNumber = "0771112223",
          interestRateBps = 0,
          installmentAmountMinor = null,
          notes = "",
        )
      )

    repository.saveOrUpdateDailySaving(
      com.example.data.repository.DailySavingUpsertRequest(
        amountMinor = 150_000L,
        recordedAtEpochMillis = now,
        note = "Morning saving",
      )
    )

    val overview = repository.observeOverviewSummary().first()
    val billCycle = database.billDao().getBillWithCyclesById(billId)!!.cycles.first()
    val debt = database.debtDao().getById(debtId)!!

    assertEquals(400_000L, billCycle.expectedAmountMinor - billCycle.paidAmountMinor)
    assertEquals(500_000L, debt.remainingAmountMinor)
    assertEquals(400_000L, overview.pendingBillsMinor)
    assertEquals(500_000L, overview.activeOwedByMeMinor)
    assertEquals(150_000L, overview.totalSavingsMinor)
  }
}
