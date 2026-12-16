package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.dao.BillCycleDao
import com.example.data.dao.BillDao
import com.example.data.dao.BillWithCycles
import com.example.data.dao.CategoryDao
import com.example.data.dao.DailySavingRecordDao
import com.example.data.dao.DebtDao
import com.example.data.dao.DebtWithPayments
import com.example.data.dao.ExpenseDao
import com.example.data.dao.IncomeDao
import com.example.data.dao.NotificationRecordDao
import com.example.data.dao.PaymentDao
import com.example.data.dao.SavingDao
import com.example.data.database.CalmLedgerDatabase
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
import com.example.domain.BillCycleStatus
import com.example.domain.CategoryKind
import com.example.domain.CloudSyncGateway
import com.example.domain.DashboardMetricsCalculator
import com.example.domain.DebtDirection
import com.example.domain.DebtStatus
import com.example.domain.ObligationCalculations
import com.example.domain.ObligationDisplayStatus
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTargetType
import com.example.domain.SyncStatus
import com.example.utils.DateTimeUtils
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Offline-first repository boundary.
 * All UI/ViewModel layers consume reactive Room Flows from this repository.
 * Phase 06 cloud synchronization can attach via [CloudSyncGateway] without replacing Room.
 */
interface CalmLedgerRepository {
  fun observeOverviewSummary(): Flow<LedgerOverviewSummary>

  fun observeBillsOverview(): Flow<BillsOverviewState>

  fun observeDebtsOverview(): Flow<DebtsOverviewState>

  fun observeInsightsOverview(): Flow<InsightsOverviewState>

  fun observeCategories(): Flow<List<CategoryEntity>>

  fun observeNotificationCount(): Flow<Int>

  fun observeAllTransactions(): Flow<List<PaymentTransactionItem>>

  fun observeDailySavingRecords(): Flow<List<DailySavingRecordEntity>>

  suspend fun ensureDatabaseSeeded()

  suspend fun createBillWithInitialCycle(bill: BillEntity, initialCycle: BillCycleEntity)

  suspend fun saveOrUpdateBill(request: BillUpsertRequest): String

  suspend fun softDeleteBill(billId: String)

  suspend fun recordBillCyclePayment(payment: PaymentEntity, cycleId: String)

  suspend fun recordBillPaymentTransaction(
    cycleId: String,
    amountMinor: Long,
    paymentMethod: PaymentMethod,
    paidAtEpochMillis: Long,
    note: String,
    clientRequestKey: String? = null,
  ): PaymentCelebrationSummary?

  suspend fun saveDebt(debt: DebtEntity)

  suspend fun saveOrUpdateDebt(request: DebtUpsertRequest): String

  suspend fun archiveOrDeleteDebt(debtId: String, archiveOnly: Boolean = false)

  suspend fun recordDebtPayment(payment: PaymentEntity, debtId: String)

  suspend fun recordDebtPaymentTransaction(
    debtId: String,
    amountMinor: Long,
    paymentMethod: PaymentMethod,
    paidAtEpochMillis: Long,
    note: String,
    clientRequestKey: String? = null,
  ): PaymentCelebrationSummary?

  suspend fun updatePaymentTransaction(request: PaymentEditRequest)

  suspend fun softDeletePaymentTransaction(paymentId: String)

  suspend fun saveOrUpdateDailySaving(request: DailySavingUpsertRequest): String

  suspend fun softDeleteDailySaving(recordId: String)

  suspend fun saveIncome(income: IncomeEntity)

  suspend fun saveExpense(expense: ExpenseEntity)

  suspend fun saveSavingGoal(saving: SavingEntity)

  suspend fun saveNotificationRecord(record: NotificationRecordEntity)
}

class OfflineFirstCalmLedgerRepository(
  private val database: CalmLedgerDatabase,
  private val billDao: BillDao = database.billDao(),
  private val billCycleDao: BillCycleDao = database.billCycleDao(),
  private val debtDao: DebtDao = database.debtDao(),
  private val paymentDao: PaymentDao = database.paymentDao(),
  private val incomeDao: IncomeDao = database.incomeDao(),
  private val expenseDao: ExpenseDao = database.expenseDao(),
  private val savingDao: SavingDao = database.savingDao(),
  private val dailySavingRecordDao: DailySavingRecordDao = database.dailySavingRecordDao(),
  private val categoryDao: CategoryDao = database.categoryDao(),
  private val notificationRecordDao: NotificationRecordDao = database.notificationRecordDao(),
  @Suppress("unused") private val cloudSyncGateway: CloudSyncGateway? = null,
) : CalmLedgerRepository {

  private val paymentMutex = Mutex()
  private val processedRequestKeys = LinkedHashSet<String>()

  private data class DashboardRecordSnapshot(
    val billsWithCycles: List<BillWithCycles>,
    val debtsWithPayments: List<DebtWithPayments>,
    val payments: List<PaymentEntity>,
  )

  private data class CashflowSnapshot(
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val totalSavingsMinor: Long,
    val categoryCount: Int,
    val hasIncomeExpenseOrSaving: Boolean,
  )

  override fun observeOverviewSummary(): Flow<LedgerOverviewSummary> {
    val recordsFlow =
      combine(
        billDao.observeBillsWithCycles(),
        debtDao.observeDebtsWithPayments(),
        paymentDao.observeAllActive(),
      ) { bills, debts, payments ->
        DashboardRecordSnapshot(
          billsWithCycles = bills,
          debtsWithPayments = debts,
          payments = payments,
        )
      }

    val savingsTotalFlow =
      combine(savingDao.observeTotalSavedMinor(), dailySavingRecordDao.observeTotalSavedMinor()) {
        goalSavings,
        dailySavings ->
        goalSavings + dailySavings
      }

    val cashflowFlow =
      combine(
        incomeDao.observeTotalIncomeMinor(),
        expenseDao.observeTotalExpenseMinor(),
        savingsTotalFlow,
        categoryDao.observeActiveCount(),
        combine(
          incomeDao.observeCount(),
          expenseDao.observeCount(),
          savingDao.observeCount(),
          dailySavingRecordDao.observeCount(),
        ) { incomes, expenses, savings, dailySavings ->
          incomes + expenses + savings + dailySavings > 0
        },
      ) { income, expense, savings, categories, hasAny ->
        CashflowSnapshot(
          totalIncomeMinor = income,
          totalExpenseMinor = expense,
          totalSavingsMinor = savings,
          categoryCount = categories,
          hasIncomeExpenseOrSaving = hasAny,
        )
      }

    return combine(recordsFlow, cashflowFlow) { records, cashflow ->
      DashboardMetricsCalculator.calculate(
        billsWithCycles = records.billsWithCycles,
        debtsWithPayments = records.debtsWithPayments,
        payments = records.payments,
        totalIncomeMinor = cashflow.totalIncomeMinor,
        totalExpenseMinor = cashflow.totalExpenseMinor,
        totalSavingsMinor = cashflow.totalSavingsMinor,
        categoryCount = cashflow.categoryCount,
        hasIncomeExpenseOrSaving = cashflow.hasIncomeExpenseOrSaving,
      )
    }
  }

  override fun observeBillsOverview(): Flow<BillsOverviewState> =
    combine(
      billDao.observeBillsWithCycles(),
      billCycleDao.observeTotalPendingBillsMinor(),
      categoryDao.observeByKind(CategoryKind.BILL),
      paymentDao.observeAllActive(),
    ) { bills, pendingMinor, billCategories, payments ->
      BillsOverviewState(
        billsWithCycles = bills,
        totalPendingMinor = pendingMinor,
        billCategories = billCategories,
        payments = payments,
      )
    }

  override fun observeDebtsOverview(): Flow<DebtsOverviewState> =
    combine(
      debtDao.observeDebtsWithPayments(),
      debtDao.observeRemainingByDirectionMinor(DebtDirection.OWED_BY_ME),
      debtDao.observeRemainingByDirectionMinor(DebtDirection.OWED_TO_ME),
    ) { debts, owedByMe, owedToMe ->
      DebtsOverviewState(
        debtsWithPayments = debts,
        totalOwedByMeMinor = owedByMe,
        totalOwedToMeMinor = owedToMe,
      )
    }

  override fun observeInsightsOverview(): Flow<InsightsOverviewState> {
    val combinedSavings =
      combine(savingDao.observeTotalSavedMinor(), dailySavingRecordDao.observeTotalSavedMinor()) {
        goalSavings,
        dailySavings ->
        goalSavings + dailySavings
      }
    return combine(
      incomeDao.observeTotalIncomeMinor(),
      expenseDao.observeTotalExpenseMinor(),
      combinedSavings,
      categoryDao.observeAllActive(),
      notificationRecordDao.observeAll(),
    ) { income, expense, savings, categories, notifications ->
      InsightsOverviewState(
        totalIncomeMinor = income,
        totalExpenseMinor = expense,
        totalSavingsMinor = savings,
        categories = categories,
        scheduledNotifications = notifications,
      )
    }
  }

  override fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAllActive()

  override fun observeNotificationCount(): Flow<Int> = notificationRecordDao.observeCountByStatus()

  override fun observeAllTransactions(): Flow<List<PaymentTransactionItem>> =
    combine(
      paymentDao.observeAllActive(),
      billDao.observeAllBillsWithCyclesIncludingDeleted(),
      debtDao.observeAllDebtsIncludingDeleted(),
    ) { payments, billsWithCycles, debts ->
      val cycleLookup =
        billsWithCycles
          .flatMap { group -> group.cycles.map { cycle -> cycle.id to (group.bill to cycle) } }
          .toMap()
      val debtLookup = debts.associateBy { it.id }

      payments.map { payment ->
        val cycleEntry = payment.billCycleId?.let { cycleLookup[it] }
        val debtEntry = payment.debtId?.let { debtLookup[it] }
        when {
          cycleEntry != null -> {
            val (bill, cycle) = cycleEntry
            val targetMinor = cycle.expectedAmountMinor.coerceAtLeast(0L)
            val paidMinor = cycle.paidAmountMinor.coerceAtLeast(0L)
            PaymentTransactionItem(
              paymentId = payment.id,
              targetType = PaymentTargetType.BILL,
              targetId = bill.id,
              targetTitle = bill.title,
              contactPhone = bill.contactPhone,
              amountMinor = payment.amountMinor.coerceAtLeast(0L),
              paymentMethod = PaymentMethod.fromStorageString(payment.paymentMethod),
              paidAtEpochMillis = payment.paidAtEpochMillis,
              note = payment.note,
              targetTotalMinor = targetMinor,
              targetPaidMinor = paidMinor,
              targetRemainingMinor =
                ObligationCalculations.computeRemainingMinor(targetMinor, paidMinor),
            )
          }
          debtEntry != null -> {
            val targetMinor = debtEntry.principalAmountMinor.coerceAtLeast(0L)
            val paidMinor = debtEntry.effectivePaidMinor().coerceAtLeast(0L)
            PaymentTransactionItem(
              paymentId = payment.id,
              targetType = PaymentTargetType.DEBT,
              targetId = debtEntry.id,
              targetTitle = debtEntry.counterpartyName,
              contactPhone = debtEntry.contactNumber,
              amountMinor = payment.amountMinor.coerceAtLeast(0L),
              paymentMethod = PaymentMethod.fromStorageString(payment.paymentMethod),
              paidAtEpochMillis = payment.paidAtEpochMillis,
              note = payment.note,
              targetTotalMinor = targetMinor,
              targetPaidMinor = paidMinor,
              targetRemainingMinor =
                ObligationCalculations.computeRemainingMinor(targetMinor, paidMinor),
            )
          }
          else -> {
            val fallbackType =
              if (payment.debtId != null) PaymentTargetType.DEBT else PaymentTargetType.BILL
            PaymentTransactionItem(
              paymentId = payment.id,
              targetType = fallbackType,
              targetId = payment.debtId ?: payment.billCycleId,
              targetTitle = payment.note.ifBlank { "Ledger Payment" },
              contactPhone = "",
              amountMinor = payment.amountMinor.coerceAtLeast(0L),
              paymentMethod = PaymentMethod.fromStorageString(payment.paymentMethod),
              paidAtEpochMillis = payment.paidAtEpochMillis,
              note = payment.note,
              targetTotalMinor = payment.amountMinor.coerceAtLeast(0L),
              targetPaidMinor = payment.amountMinor.coerceAtLeast(0L),
              targetRemainingMinor = 0L,
            )
          }
        }
      }
    }

  override fun observeDailySavingRecords(): Flow<List<DailySavingRecordEntity>> =
    dailySavingRecordDao.observeAllActive()

  override suspend fun ensureDatabaseSeeded() {
    CalmLedgerDatabase.seedDefaults(database)
  }

  override suspend fun createBillWithInitialCycle(bill: BillEntity, initialCycle: BillCycleEntity) {
    database.withTransaction { billDao.createBillWithInitialCycle(bill, initialCycle) }
  }

  override suspend fun saveOrUpdateBill(request: BillUpsertRequest): String {
    require(request.title.isNotBlank()) { "Bill name cannot be empty." }
    require(request.targetAmountMinor > 0L) { "Target amount must be greater than zero." }
    require(request.paidSoFarMinor >= 0L) { "Paid amount cannot be negative." }

    return database.withTransaction {
      val now = DateTimeUtils.nowEpochMillis()
      val dueDay = DateTimeUtils.dayOfMonth(request.dueDateEpochMillis)
      val cycleYearMonth = DateTimeUtils.currentYearMonth(request.dueDateEpochMillis)
      val metrics =
        ObligationCalculations.evaluateObligation(
          targetMinor = request.targetAmountMinor,
          paidMinor = request.paidSoFarMinor,
          dueDateEpochMillis = request.dueDateEpochMillis,
          nowEpochMillis = now,
        )
      val cycleStatus =
        when (metrics.displayStatus) {
          ObligationDisplayStatus.COMPLETED -> BillCycleStatus.PAID
          ObligationDisplayStatus.OVERDUE -> BillCycleStatus.OVERDUE
          ObligationDisplayStatus.DUE_TODAY -> BillCycleStatus.DUE_SOON
          ObligationDisplayStatus.PARTIALLY_PAID,
          ObligationDisplayStatus.UPCOMING -> BillCycleStatus.UPCOMING
        }

      if (request.billId == null) {
        val newBillId = UUID.randomUUID().toString()
        val newCycleId = UUID.randomUUID().toString()
        val bill =
          BillEntity(
            id = newBillId,
            title = request.title.trim(),
            categoryId = request.categoryId,
            amountMinor = request.targetAmountMinor,
            frequency = request.frequency,
            dueDayOfMonth = dueDay,
            contactName = request.contactName.trim(),
            contactPhone = request.contactPhone.trim(),
            customIntervalDays = request.customIntervalDays,
            notes = request.notes.trim(),
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.LOCAL_ONLY,
          )
        val cycle =
          BillCycleEntity(
            id = newCycleId,
            billId = newBillId,
            cycleYearMonth = cycleYearMonth,
            cycleNumber = 1,
            dueDateEpochMillis = request.dueDateEpochMillis,
            expectedAmountMinor = request.targetAmountMinor,
            paidAmountMinor = request.paidSoFarMinor,
            status = cycleStatus,
            paidAtMillis = if (cycleStatus == BillCycleStatus.PAID) now else null,
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.LOCAL_ONLY,
          )
        billDao.createBillWithInitialCycle(bill, cycle)

        if (request.paidSoFarMinor > 0L) {
          paymentDao.upsert(
            PaymentEntity(
              billCycleId = newCycleId,
              amountMinor = request.paidSoFarMinor,
              paidAtEpochMillis = now,
              note = "Initial payment • ${bill.title}",
              createdAtMillis = now,
              updatedAtMillis = now,
              syncStatus = SyncStatus.LOCAL_ONLY,
            )
          )
        }
        newBillId
      } else {
        val existingBill =
          billDao.getById(request.billId)
            ?: throw IllegalArgumentException("Bill ${request.billId} not found")
        val updatedBill =
          existingBill.copy(
            title = request.title.trim(),
            categoryId = request.categoryId,
            amountMinor = request.targetAmountMinor,
            frequency = request.frequency,
            dueDayOfMonth = dueDay,
            contactName = request.contactName.trim(),
            contactPhone = request.contactPhone.trim(),
            customIntervalDays = request.customIntervalDays,
            notes = request.notes.trim(),
            updatedAtMillis = now,
          )
        billDao.upsert(updatedBill)

        val billWithCycles = billDao.getBillWithCyclesById(request.billId)
        val activeCycles =
          billWithCycles?.cycles?.filter { !it.isDeleted }?.sortedByDescending { it.cycleNumber }
            ?: emptyList()
        val targetCycle =
          request.cycleId?.let { id -> activeCycles.firstOrNull { it.id == id } }
            ?: activeCycles.firstOrNull()

        if (targetCycle != null) {
          val conflictingCycle = billCycleDao.getByBillAndYearMonth(request.billId, cycleYearMonth)
          val resolvedYearMonth =
            if (conflictingCycle != null && conflictingCycle.id != targetCycle.id) {
              if (conflictingCycle.isDeleted) {
                billCycleDao.upsert(
                  conflictingCycle.copy(
                    cycleYearMonth = "${cycleYearMonth}_archived_${conflictingCycle.id.take(6)}",
                    updatedAtMillis = now,
                  )
                )
                cycleYearMonth
              } else {
                "${cycleYearMonth}_${targetCycle.cycleNumber}"
              }
            } else {
              cycleYearMonth
            }

          billCycleDao.upsert(
            targetCycle.copy(
              cycleYearMonth = resolvedYearMonth,
              dueDateEpochMillis = request.dueDateEpochMillis,
              expectedAmountMinor = request.targetAmountMinor,
              paidAmountMinor = request.paidSoFarMinor,
              status = cycleStatus,
              paidAtMillis =
                if (cycleStatus == BillCycleStatus.PAID) (targetCycle.paidAtMillis ?: now) else null,
              updatedAtMillis = now,
            )
          )
        } else {
          val nextCycleNumber = (billWithCycles?.cycles?.maxOfOrNull { it.cycleNumber } ?: 0) + 1
          billCycleDao.upsert(
            BillCycleEntity(
              billId = request.billId,
              cycleYearMonth = "$cycleYearMonth#$nextCycleNumber",
              cycleNumber = nextCycleNumber,
              dueDateEpochMillis = request.dueDateEpochMillis,
              expectedAmountMinor = request.targetAmountMinor,
              paidAmountMinor = request.paidSoFarMinor,
              status = cycleStatus,
              paidAtMillis = if (cycleStatus == BillCycleStatus.PAID) now else null,
              createdAtMillis = now,
              updatedAtMillis = now,
              syncStatus = SyncStatus.LOCAL_ONLY,
            )
          )
        }
        request.billId
      }
    }
  }

  override suspend fun softDeleteBill(billId: String) {
    database.withTransaction {
      val now = DateTimeUtils.nowEpochMillis()
      // Soft-delete bill and cycles only; never delete linked PaymentEntity history.
      billCycleDao.softDeleteByBillId(billId, now)
      billDao.softDelete(billId, now)
    }
  }

  override suspend fun recordBillCyclePayment(payment: PaymentEntity, cycleId: String) {
    require(payment.amountMinor > 0L) { "Payment amount must be greater than zero." }
    database.withTransaction {
      val cycle =
        billCycleDao.getById(cycleId)
          ?: throw IllegalArgumentException("Bill cycle $cycleId not found")
      val updatedPaid = (cycle.paidAmountMinor + payment.amountMinor).coerceAtLeast(0L)
      val now = DateTimeUtils.nowEpochMillis()
      val updatedStatus =
        resolveBillCycleStatus(
          targetMinor = cycle.expectedAmountMinor,
          paidMinor = updatedPaid,
          dueDateEpochMillis = cycle.dueDateEpochMillis,
          nowEpochMillis = now,
        )
      paymentDao.recordBillCyclePayment(
        payment = payment.copy(billCycleId = cycleId, syncStatus = SyncStatus.LOCAL_ONLY),
        cycleId = cycleId,
        newPaidMinor = updatedPaid,
        newStatus = updatedStatus,
        updatedAtMillis = now,
      )
    }
  }

  override suspend fun recordBillPaymentTransaction(
    cycleId: String,
    amountMinor: Long,
    paymentMethod: PaymentMethod,
    paidAtEpochMillis: Long,
    note: String,
    clientRequestKey: String?,
  ): PaymentCelebrationSummary? {
    require(amountMinor > 0L) { "Payment amount must be greater than zero." }
    return paymentMutex.withLock {
      if (clientRequestKey != null && !registerRequestKey(clientRequestKey)) {
        return@withLock null
      }
      database.withTransaction {
        val cycle =
          billCycleDao.getById(cycleId)
            ?: throw IllegalArgumentException("Bill cycle $cycleId not found")
        val bill = billDao.getById(cycle.billId)
        val now = DateTimeUtils.nowEpochMillis()
        val updatedPaid = (cycle.paidAmountMinor + amountMinor).coerceAtLeast(0L)
        val updatedStatus =
          resolveBillCycleStatus(
            targetMinor = cycle.expectedAmountMinor,
            paidMinor = updatedPaid,
            dueDateEpochMillis = cycle.dueDateEpochMillis,
            nowEpochMillis = now,
          )
        val payment =
          PaymentEntity(
            billCycleId = cycleId,
            amountMinor = amountMinor,
            paymentMethod = paymentMethod.label,
            paidAtEpochMillis = paidAtEpochMillis,
            note = note.trim(),
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.LOCAL_ONLY,
          )
        paymentDao.recordBillCyclePayment(
          payment = payment,
          cycleId = cycleId,
          newPaidMinor = updatedPaid,
          newStatus = updatedStatus,
          updatedAtMillis = now,
        )
        val metrics =
          ObligationCalculations.evaluateObligation(
            targetMinor = cycle.expectedAmountMinor,
            paidMinor = updatedPaid,
            dueDateEpochMillis = cycle.dueDateEpochMillis,
            nowEpochMillis = now,
          )
        PaymentCelebrationSummary(
          targetName = bill?.title ?: "Monthly Bill",
          targetType = PaymentTargetType.BILL,
          amountAddedMinor = amountMinor,
          updatedTotalPaidMinor = metrics.paidMinor,
          originalTargetMinor = metrics.targetMinor,
          remainingBalanceMinor = metrics.remainingMinor,
          overpaidMinor = metrics.overpaidMinor,
          progressFraction = metrics.progressFraction,
          progressPercent = metrics.progressPercent,
          paymentDateEpochMillis = paidAtEpochMillis,
          paymentMethod = paymentMethod,
          contactPhone = bill?.contactPhone.orEmpty(),
        )
      }
    }
  }

  override suspend fun saveDebt(debt: DebtEntity) {
    debtDao.upsert(debt)
  }

  override suspend fun saveOrUpdateDebt(request: DebtUpsertRequest): String {
    require(request.lenderName.isNotBlank()) { "Lender name cannot be empty." }
    require(request.originalAmountMinor > 0L) { "Original amount must be greater than zero." }
    require(request.paidAmountMinor >= 0L) { "Paid amount cannot be negative." }

    return database.withTransaction {
      val now = DateTimeUtils.nowEpochMillis()
      val remainingMinor =
        ObligationCalculations.computeRemainingMinor(
          request.originalAmountMinor,
          request.paidAmountMinor,
        )
      val computedStatus = if (remainingMinor == 0L) DebtStatus.SETTLED else DebtStatus.ACTIVE

      if (request.debtId == null) {
        val newDebtId = UUID.randomUUID().toString()
        val debt =
          DebtEntity(
            id = newDebtId,
            title = request.lenderName.trim(),
            counterpartyName = request.lenderName.trim(),
            direction = request.direction,
            debtCategory = request.debtCategory,
            principalAmountMinor = request.originalAmountMinor,
            paidAmountMinor = request.paidAmountMinor,
            remainingAmountMinor = remainingMinor,
            contactNumber = request.contactNumber.trim(),
            interestRateBps = request.interestRateBps.coerceAtLeast(0),
            installmentAmountMinor = request.installmentAmountMinor?.coerceAtLeast(0L),
            startDateEpochMillis = now,
            dueDateEpochMillis = request.dueDateEpochMillis,
            status = computedStatus,
            notes = request.notes.trim(),
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.LOCAL_ONLY,
          )
        debtDao.upsert(debt)

        if (request.paidAmountMinor > 0L) {
          paymentDao.upsert(
            PaymentEntity(
              debtId = newDebtId,
              amountMinor = request.paidAmountMinor,
              paidAtEpochMillis = now,
              note = "Initial repayment • ${debt.counterpartyName}",
              createdAtMillis = now,
              updatedAtMillis = now,
              syncStatus = SyncStatus.LOCAL_ONLY,
            )
          )
        }
        newDebtId
      } else {
        val existing =
          debtDao.getById(request.debtId)
            ?: throw IllegalArgumentException("Debt ${request.debtId} not found")
        val nextStatus =
          if (existing.status == DebtStatus.ARCHIVED) DebtStatus.ARCHIVED else computedStatus
        debtDao.upsert(
          existing.copy(
            title = request.lenderName.trim(),
            counterpartyName = request.lenderName.trim(),
            direction = request.direction,
            debtCategory = request.debtCategory,
            principalAmountMinor = request.originalAmountMinor,
            paidAmountMinor = request.paidAmountMinor,
            remainingAmountMinor = remainingMinor,
            contactNumber = request.contactNumber.trim(),
            interestRateBps = request.interestRateBps.coerceAtLeast(0),
            installmentAmountMinor = request.installmentAmountMinor?.coerceAtLeast(0L),
            dueDateEpochMillis = request.dueDateEpochMillis,
            status = nextStatus,
            notes = request.notes.trim(),
            updatedAtMillis = now,
          )
        )
        request.debtId
      }
    }
  }

  override suspend fun archiveOrDeleteDebt(debtId: String, archiveOnly: Boolean) {
    database.withTransaction {
      val now = DateTimeUtils.nowEpochMillis()
      // Soft-delete or archive only; never delete linked PaymentEntity history.
      if (archiveOnly) {
        debtDao.archiveDebt(debtId, now)
      } else {
        debtDao.softDelete(debtId, now)
      }
    }
  }

  override suspend fun recordDebtPayment(payment: PaymentEntity, debtId: String) {
    require(payment.amountMinor > 0L) { "Payment amount must be greater than zero." }
    database.withTransaction {
      val debt =
        debtDao.getById(debtId) ?: throw IllegalArgumentException("Debt $debtId not found")
      val newPaidMinor = (debt.effectivePaidMinor() + payment.amountMinor).coerceAtLeast(0L)
      val updatedRemaining =
        ObligationCalculations.computeRemainingMinor(debt.principalAmountMinor, newPaidMinor)
      val updatedStatus = if (updatedRemaining == 0L) DebtStatus.SETTLED else DebtStatus.ACTIVE
      val now = DateTimeUtils.nowEpochMillis()
      paymentDao.recordDebtPayment(
        payment = payment.copy(debtId = debtId, syncStatus = SyncStatus.LOCAL_ONLY),
        debtId = debtId,
        newPaidMinor = newPaidMinor,
        newRemainingMinor = updatedRemaining,
        newStatus = updatedStatus,
        updatedAtMillis = now,
      )
    }
  }

  override suspend fun recordDebtPaymentTransaction(
    debtId: String,
    amountMinor: Long,
    paymentMethod: PaymentMethod,
    paidAtEpochMillis: Long,
    note: String,
    clientRequestKey: String?,
  ): PaymentCelebrationSummary? {
    require(amountMinor > 0L) { "Payment amount must be greater than zero." }
    return paymentMutex.withLock {
      if (clientRequestKey != null && !registerRequestKey(clientRequestKey)) {
        return@withLock null
      }
      database.withTransaction {
        val debt =
          debtDao.getById(debtId) ?: throw IllegalArgumentException("Debt $debtId not found")
        val now = DateTimeUtils.nowEpochMillis()
        val newPaidMinor = (debt.effectivePaidMinor() + amountMinor).coerceAtLeast(0L)
        val updatedRemaining =
          ObligationCalculations.computeRemainingMinor(debt.principalAmountMinor, newPaidMinor)
        val updatedStatus = if (updatedRemaining == 0L) DebtStatus.SETTLED else DebtStatus.ACTIVE
        val payment =
          PaymentEntity(
            debtId = debtId,
            amountMinor = amountMinor,
            paymentMethod = paymentMethod.label,
            paidAtEpochMillis = paidAtEpochMillis,
            note = note.trim(),
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.LOCAL_ONLY,
          )
        paymentDao.recordDebtPayment(
          payment = payment,
          debtId = debtId,
          newPaidMinor = newPaidMinor,
          newRemainingMinor = updatedRemaining,
          newStatus = updatedStatus,
          updatedAtMillis = now,
        )
        val metrics =
          ObligationCalculations.evaluateObligation(
            targetMinor = debt.principalAmountMinor,
            paidMinor = newPaidMinor,
            dueDateEpochMillis = debt.dueDateEpochMillis,
            nowEpochMillis = now,
          )
        PaymentCelebrationSummary(
          targetName = debt.counterpartyName,
          targetType = PaymentTargetType.DEBT,
          amountAddedMinor = amountMinor,
          updatedTotalPaidMinor = metrics.paidMinor,
          originalTargetMinor = metrics.targetMinor,
          remainingBalanceMinor = metrics.remainingMinor,
          overpaidMinor = metrics.overpaidMinor,
          progressFraction = metrics.progressFraction,
          progressPercent = metrics.progressPercent,
          paymentDateEpochMillis = paidAtEpochMillis,
          paymentMethod = paymentMethod,
          contactPhone = debt.contactNumber,
        )
      }
    }
  }

  override suspend fun updatePaymentTransaction(request: PaymentEditRequest) {
    require(request.amountMinor > 0L) { "Payment amount must be greater than zero." }
    paymentMutex.withLock {
      database.withTransaction {
        val existing =
          paymentDao.getById(request.paymentId)
            ?: throw IllegalArgumentException("Payment ${request.paymentId} not found")
        if (existing.isDeleted) return@withTransaction

        val now = DateTimeUtils.nowEpochMillis()
        val deltaMinor = request.amountMinor - existing.amountMinor

        paymentDao.upsert(
          existing.copy(
            amountMinor = request.amountMinor,
            paymentMethod = request.paymentMethod.label,
            paidAtEpochMillis = request.paidAtEpochMillis,
            note = request.note.trim(),
            updatedAtMillis = now,
          )
        )

        existing.billCycleId?.let { cycleId ->
          val cycle = billCycleDao.getById(cycleId)
          if (cycle != null) {
            val newPaid = (cycle.paidAmountMinor + deltaMinor).coerceAtLeast(0L)
            val newStatus =
              resolveBillCycleStatus(
                targetMinor = cycle.expectedAmountMinor,
                paidMinor = newPaid,
                dueDateEpochMillis = cycle.dueDateEpochMillis,
                nowEpochMillis = now,
              )
            billCycleDao.updateSettlement(
              cycleId = cycleId,
              paidAmountMinor = newPaid,
              status = newStatus,
              paidAtMillis =
                if (newStatus == BillCycleStatus.PAID) request.paidAtEpochMillis else null,
              updatedAtMillis = now,
            )
          }
        }

        existing.debtId?.let { debtId ->
          val debt = debtDao.getById(debtId)
          if (debt != null) {
            val newPaid = (debt.effectivePaidMinor() + deltaMinor).coerceAtLeast(0L)
            val newRemaining =
              ObligationCalculations.computeRemainingMinor(debt.principalAmountMinor, newPaid)
            val newStatus =
              when {
                debt.status == DebtStatus.ARCHIVED -> DebtStatus.ARCHIVED
                newRemaining == 0L -> DebtStatus.SETTLED
                else -> DebtStatus.ACTIVE
              }
            paymentDao.applyDebtSettlement(
              debtId = debtId,
              newPaidMinor = newPaid,
              newRemainingMinor = newRemaining,
              newStatus = newStatus,
              updatedAtMillis = now,
            )
          }
        }
      }
    }
  }

  override suspend fun softDeletePaymentTransaction(paymentId: String) {
    paymentMutex.withLock {
      database.withTransaction {
        val existing = paymentDao.getById(paymentId) ?: return@withTransaction
        if (existing.isDeleted) return@withTransaction

        val now = DateTimeUtils.nowEpochMillis()
        paymentDao.softDelete(paymentId, now)

        existing.billCycleId?.let { cycleId ->
          val cycle = billCycleDao.getById(cycleId)
          if (cycle != null) {
            val newPaid = (cycle.paidAmountMinor - existing.amountMinor).coerceAtLeast(0L)
            val newStatus =
              resolveBillCycleStatus(
                targetMinor = cycle.expectedAmountMinor,
                paidMinor = newPaid,
                dueDateEpochMillis = cycle.dueDateEpochMillis,
                nowEpochMillis = now,
              )
            billCycleDao.updateSettlement(
              cycleId = cycleId,
              paidAmountMinor = newPaid,
              status = newStatus,
              paidAtMillis = if (newStatus == BillCycleStatus.PAID) cycle.paidAtMillis else null,
              updatedAtMillis = now,
            )
          }
        }

        existing.debtId?.let { debtId ->
          val debt = debtDao.getById(debtId)
          if (debt != null) {
            val newPaid = (debt.effectivePaidMinor() - existing.amountMinor).coerceAtLeast(0L)
            val newRemaining =
              ObligationCalculations.computeRemainingMinor(debt.principalAmountMinor, newPaid)
            val newStatus =
              when {
                debt.status == DebtStatus.ARCHIVED -> DebtStatus.ARCHIVED
                newRemaining == 0L -> DebtStatus.SETTLED
                else -> DebtStatus.ACTIVE
              }
            paymentDao.applyDebtSettlement(
              debtId = debtId,
              newPaidMinor = newPaid,
              newRemainingMinor = newRemaining,
              newStatus = newStatus,
              updatedAtMillis = now,
            )
          }
        }
      }
    }
  }

  override suspend fun saveOrUpdateDailySaving(request: DailySavingUpsertRequest): String {
    require(request.amountMinor > 0L) { "Saving amount must be greater than zero." }
    return database.withTransaction {
      val now = DateTimeUtils.nowEpochMillis()
      val dateKey = DateTimeUtils.dateKeyFromEpochMillis(request.recordedAtEpochMillis)
      if (request.recordId == null) {
        val id = UUID.randomUUID().toString()
        dailySavingRecordDao.upsert(
          DailySavingRecordEntity(
            id = id,
            dateKey = dateKey,
            amountMinor = request.amountMinor,
            recordedAtEpochMillis = request.recordedAtEpochMillis,
            note = request.note.trim(),
            createdAtMillis = now,
            updatedAtMillis = now,
            syncStatus = SyncStatus.LOCAL_ONLY,
          )
        )
        id
      } else {
        val existing =
          dailySavingRecordDao.getById(request.recordId)
            ?: throw IllegalArgumentException("Daily saving ${request.recordId} not found")
        dailySavingRecordDao.upsert(
          existing.copy(
            dateKey = dateKey,
            amountMinor = request.amountMinor,
            recordedAtEpochMillis = request.recordedAtEpochMillis,
            note = request.note.trim(),
            updatedAtMillis = now,
          )
        )
        request.recordId
      }
    }
  }

  override suspend fun softDeleteDailySaving(recordId: String) {
    database.withTransaction {
      dailySavingRecordDao.softDelete(recordId, DateTimeUtils.nowEpochMillis())
    }
  }

  override suspend fun saveIncome(income: IncomeEntity) {
    incomeDao.upsert(income)
  }

  override suspend fun saveExpense(expense: ExpenseEntity) {
    expenseDao.upsert(expense)
  }

  override suspend fun saveSavingGoal(saving: SavingEntity) {
    savingDao.upsert(saving)
  }

  override suspend fun saveNotificationRecord(record: NotificationRecordEntity) {
    notificationRecordDao.upsert(record)
  }

  private fun registerRequestKey(key: String): Boolean {
    if (processedRequestKeys.contains(key)) return false
    processedRequestKeys.add(key)
    if (processedRequestKeys.size > 128) {
      val first = processedRequestKeys.iterator().next()
      processedRequestKeys.remove(first)
    }
    return true
  }

  private fun resolveBillCycleStatus(
    targetMinor: Long,
    paidMinor: Long,
    dueDateEpochMillis: Long,
    nowEpochMillis: Long,
  ): BillCycleStatus {
    val metrics =
      ObligationCalculations.evaluateObligation(
        targetMinor = targetMinor,
        paidMinor = paidMinor,
        dueDateEpochMillis = dueDateEpochMillis,
        nowEpochMillis = nowEpochMillis,
      )
    return when (metrics.displayStatus) {
      ObligationDisplayStatus.COMPLETED -> BillCycleStatus.PAID
      ObligationDisplayStatus.OVERDUE -> BillCycleStatus.OVERDUE
      ObligationDisplayStatus.DUE_TODAY -> BillCycleStatus.DUE_SOON
      ObligationDisplayStatus.PARTIALLY_PAID,
      ObligationDisplayStatus.UPCOMING -> BillCycleStatus.UPCOMING
    }
  }
}

@Suppress("unused")
class NoOpCloudSyncGateway : CloudSyncGateway {
  override val isSyncAvailable: Flow<Boolean> = flowOf(false)

  override suspend fun syncPendingChanges(): Result<Unit> = Result.success(Unit)
}
