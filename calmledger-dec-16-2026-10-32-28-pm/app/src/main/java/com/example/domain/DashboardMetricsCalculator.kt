package com.example.domain

import com.example.data.dao.BillWithCycles
import com.example.data.dao.DebtWithPayments
import com.example.data.entities.BillCycleEntity
import com.example.data.entities.BillEntity
import com.example.data.entities.DebtEntity
import com.example.data.entities.PaymentEntity
import com.example.data.repository.DailyTargetStatus
import com.example.data.repository.LedgerOverviewSummary
import com.example.data.repository.RecentPaymentItem
import com.example.data.repository.UpcomingBillItem
import com.example.data.repository.UpcomingDebtItem
import com.example.utils.DateTimeUtils
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

/**
 * Pure, deterministic calculator for all Home Dashboard metrics.
 * Uses integer minor units & BigDecimal with strict zero-division and negative-value guards.
 */
object DashboardMetricsCalculator {

  private data class BillCyclePair(
    val bill: BillEntity,
    val cycle: BillCycleEntity,
  )

  fun calculate(
    billsWithCycles: List<BillWithCycles>,
    debtsWithPayments: List<DebtWithPayments>,
    payments: List<PaymentEntity>,
    totalIncomeMinor: Long,
    totalExpenseMinor: Long,
    totalSavingsMinor: Long,
    categoryCount: Int,
    hasIncomeExpenseOrSaving: Boolean,
    nowEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
    timeZoneId: String = DateTimeUtils.DEFAULT_TIMEZONE_ID,
  ): LedgerOverviewSummary {
    val currentYearMonth = DateTimeUtils.currentYearMonth(nowEpochMillis, timeZoneId)
    val todayStart = DateTimeUtils.startOfDayEpochMillis(nowEpochMillis, timeZoneId)
    val todayEnd = DateTimeUtils.endOfDayEpochMillis(nowEpochMillis, timeZoneId)
    val monthStart = DateTimeUtils.startOfMonthEpochMillis(nowEpochMillis, timeZoneId)
    val monthEnd = DateTimeUtils.endOfMonthEpochMillis(nowEpochMillis, timeZoneId)
    val daysRemaining = DateTimeUtils.daysRemainingInMonth(nowEpochMillis, timeZoneId)

    val activeBills = billsWithCycles.filter { !it.bill.isDeleted }
    val allActiveCycles =
      activeBills.flatMap { group ->
        group.cycles.filter { !it.isDeleted }.map { cycle -> BillCyclePair(group.bill, cycle) }
      }

    val cycleTitleById = allActiveCycles.associate { it.cycle.id to it.bill.title }
    val debtTitleById =
      debtsWithPayments.filter { !it.debt.isDeleted }.associate { it.debt.id to it.debt.title }

    val currentMonthCycles = allActiveCycles.filter { it.cycle.cycleYearMonth == currentYearMonth }
    val totalMonthlyBillsMinor =
      currentMonthCycles.sumOf { it.cycle.expectedAmountMinor.coerceAtLeast(0L) }

    val openCycles =
      allActiveCycles.filter {
        it.cycle.status != BillCycleStatus.PAID && it.cycle.status != BillCycleStatus.SKIPPED
      }
    val remainingBillsMinor =
      openCycles.sumOf {
        ObligationCalculations.computeRemainingMinor(
          it.cycle.expectedAmountMinor,
          it.cycle.paidAmountMinor,
        )
      }

    val allActiveDebts =
      debtsWithPayments.map { it.debt }.filter { !it.isDeleted && it.status == DebtStatus.ACTIVE }
    val myActiveDebts = allActiveDebts.filter { it.direction == DebtDirection.OWED_BY_ME }
    val owedToMeActiveDebts = allActiveDebts.filter { it.direction == DebtDirection.OWED_TO_ME }

    val remainingDebtMinor =
      myActiveDebts.sumOf {
        ObligationCalculations.computeRemainingMinor(it.principalAmountMinor, it.effectivePaidMinor())
      }
    val owedToMeMinor =
      owedToMeActiveDebts.sumOf {
        ObligationCalculations.computeRemainingMinor(it.principalAmountMinor, it.effectivePaidMinor())
      }
    val totalRemainingObligationsMinor =
      (remainingBillsMinor + remainingDebtMinor).coerceAtLeast(0L)

    val activePayments = payments.filter { !it.isDeleted }
    val totalPaidThisMonthMinor =
      activePayments
        .filter { it.paidAtEpochMillis in monthStart until monthEnd }
        .sumOf { it.amountMinor.coerceAtLeast(0L) }

    val billsDueToday =
      openCycles.filter {
        val metrics =
          ObligationCalculations.evaluateObligation(
            targetMinor = it.cycle.expectedAmountMinor,
            paidMinor = it.cycle.paidAmountMinor,
            dueDateEpochMillis = it.cycle.dueDateEpochMillis,
            nowEpochMillis = nowEpochMillis,
            timeZoneId = timeZoneId,
          )
        metrics.displayStatus == ObligationDisplayStatus.DUE_TODAY
      }
    val billsDueTodayCount = billsDueToday.size
    val billsDueTodayMinor =
      billsDueToday.sumOf {
        ObligationCalculations.computeRemainingMinor(
          it.cycle.expectedAmountMinor,
          it.cycle.paidAmountMinor,
        )
      }

    val overdueBills =
      openCycles.filter {
        val metrics =
          ObligationCalculations.evaluateObligation(
            targetMinor = it.cycle.expectedAmountMinor,
            paidMinor = it.cycle.paidAmountMinor,
            dueDateEpochMillis = it.cycle.dueDateEpochMillis,
            nowEpochMillis = nowEpochMillis,
            timeZoneId = timeZoneId,
          )
        it.cycle.status == BillCycleStatus.OVERDUE ||
          metrics.displayStatus == ObligationDisplayStatus.OVERDUE
      }
    val overdueDebts =
      myActiveDebts.filter { debt ->
        val metrics =
          ObligationCalculations.evaluateObligation(
            targetMinor = debt.principalAmountMinor,
            paidMinor = debt.effectivePaidMinor(),
            dueDateEpochMillis = debt.dueDateEpochMillis,
            nowEpochMillis = nowEpochMillis,
            timeZoneId = timeZoneId,
          )
        metrics.displayStatus == ObligationDisplayStatus.OVERDUE
      }
    val overduePaymentsCount = overdueBills.size + overdueDebts.size
    val overduePaymentsMinor =
      overdueBills.sumOf {
        ObligationCalculations.computeRemainingMinor(
          it.cycle.expectedAmountMinor,
          it.cycle.paidAmountMinor,
        )
      } +
        overdueDebts.sumOf {
          ObligationCalculations.computeRemainingMinor(
            it.principalAmountMinor,
            it.effectivePaidMinor(),
          )
        }

    // Overall progress across current-month / open bill cycles and non-archived OWED_BY_ME debts
    val progressCycles = (currentMonthCycles + openCycles).distinctBy { it.cycle.id }
    val progressDebts =
      debtsWithPayments
        .map { it.debt }
        .filter {
          !it.isDeleted &&
            it.direction == DebtDirection.OWED_BY_ME &&
            it.status != DebtStatus.ARCHIVED
        }

    val progressBasisMinor =
      progressCycles.sumOf { it.cycle.expectedAmountMinor.coerceAtLeast(0L) } +
        progressDebts.sumOf { it.principalAmountMinor.coerceAtLeast(0L) }
    val progressSettledMinor =
      progressCycles.sumOf {
        it.cycle.paidAmountMinor.coerceIn(0L, it.cycle.expectedAmountMinor.coerceAtLeast(0L))
      } +
        progressDebts.sumOf {
          it.effectivePaidMinor().coerceIn(0L, it.principalAmountMinor.coerceAtLeast(0L))
        }

    val progressFraction =
      ObligationCalculations.computeProgressFraction(progressBasisMinor, progressSettledMinor)
    val progressPercent = (progressFraction * 100f).roundToInt().coerceIn(0, 100)

    val dailySavingTargetMinor =
      ObligationCalculations.computeDailyTargetMinor(
        remainingMinor = totalRemainingObligationsMinor,
        remainingDays = daysRemaining,
      )

    val dailyTargetStatus =
      when {
        overduePaymentsCount > 0 -> DailyTargetStatus.OVERDUE_ACTION_REQUIRED
        billsDueTodayCount > 0 -> DailyTargetStatus.DUE_TODAY
        else -> DailyTargetStatus.ON_TRACK
      }

    val upcomingBills =
      openCycles
        .sortedBy { it.cycle.dueDateEpochMillis }
        .take(4)
        .map { pair ->
          val metrics =
            ObligationCalculations.evaluateObligation(
              targetMinor = pair.cycle.expectedAmountMinor,
              paidMinor = pair.cycle.paidAmountMinor,
              dueDateEpochMillis = pair.cycle.dueDateEpochMillis,
              nowEpochMillis = nowEpochMillis,
              timeZoneId = timeZoneId,
            )
          UpcomingBillItem(
            cycleId = pair.cycle.id,
            billId = pair.bill.id,
            title = pair.bill.title,
            dueDateEpochMillis = pair.cycle.dueDateEpochMillis,
            remainingMinor = metrics.remainingMinor,
            expectedMinor = metrics.targetMinor,
            status = pair.cycle.status,
            isDueToday = metrics.displayStatus == ObligationDisplayStatus.DUE_TODAY,
            isOverdue =
              pair.cycle.status == BillCycleStatus.OVERDUE ||
                metrics.displayStatus == ObligationDisplayStatus.OVERDUE,
          )
        }

    val upcomingDebts =
      allActiveDebts
        .sortedWith(
          compareBy<DebtEntity> { it.dueDateEpochMillis ?: Long.MAX_VALUE }
            .thenByDescending {
              ObligationCalculations.computeRemainingMinor(it.principalAmountMinor, it.paidAmountMinor)
            }
        )
        .take(4)
        .map { debt ->
          val metrics =
            ObligationCalculations.evaluateObligation(
              targetMinor = debt.principalAmountMinor,
              paidMinor = debt.paidAmountMinor,
              dueDateEpochMillis = debt.dueDateEpochMillis,
              nowEpochMillis = nowEpochMillis,
              timeZoneId = timeZoneId,
            )
          UpcomingDebtItem(
            debtId = debt.id,
            title = debt.title,
            counterpartyName = debt.counterpartyName,
            direction = debt.direction,
            remainingMinor = metrics.remainingMinor,
            principalMinor = metrics.targetMinor,
            dueDateEpochMillis = debt.dueDateEpochMillis,
            isDueToday = metrics.displayStatus == ObligationDisplayStatus.DUE_TODAY,
            isOverdue = metrics.displayStatus == ObligationDisplayStatus.OVERDUE,
          )
        }

    val recentPayments =
      activePayments
        .sortedByDescending { it.paidAtEpochMillis }
        .take(4)
        .map { payment ->
          val label =
            when {
              payment.billCycleId != null -> cycleTitleById[payment.billCycleId] ?: "Bill Payment"
              payment.debtId != null -> debtTitleById[payment.debtId] ?: "Debt Repayment"
              payment.note.isNotBlank() -> payment.note
              else -> "Ledger Payment"
            }
          RecentPaymentItem(
            paymentId = payment.id,
            title = label,
            paymentMethod = payment.paymentMethod,
            paidAtEpochMillis = payment.paidAtEpochMillis,
            amountMinor = payment.amountMinor.coerceAtLeast(0L),
          )
        }

    val activeBillCount = activeBills.count { it.bill.isActive }
    val activeDebtCount = allActiveDebts.size
    val hasAnyRecord =
      hasIncomeExpenseOrSaving || activeBillCount > 0 || activeDebtCount > 0 || activePayments.isNotEmpty()

    return LedgerOverviewSummary(
      totalIncomeMinor = totalIncomeMinor,
      totalExpenseMinor = totalExpenseMinor,
      totalSavingsMinor = totalSavingsMinor,
      pendingBillsMinor = remainingBillsMinor,
      activeOwedByMeMinor = remainingDebtMinor,
      activeOwedToMeMinor = owedToMeMinor,
      totalMonthlyBillsMinor = totalMonthlyBillsMinor,
      totalPaidThisMonthMinor = totalPaidThisMonthMinor,
      totalRemainingObligationsMinor = totalRemainingObligationsMinor,
      overallProgressFraction = progressFraction,
      overallProgressPercent = progressPercent,
      dailySavingTargetMinor = dailySavingTargetMinor,
      dailyTargetStatus = dailyTargetStatus,
      billsDueTodayCount = billsDueTodayCount,
      billsDueTodayMinor = billsDueTodayMinor,
      overduePaymentsCount = overduePaymentsCount,
      overduePaymentsMinor = overduePaymentsMinor,
      daysRemainingInMonth = daysRemaining,
      upcomingBills = upcomingBills,
      upcomingDebts = upcomingDebts,
      recentPayments = recentPayments,
      activeBillCount = activeBillCount,
      activeDebtCount = activeDebtCount,
      categoryCount = categoryCount,
      hasAnyFinancialRecords = hasAnyRecord,
    )
  }
}
