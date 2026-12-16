package com.example

import com.example.data.dao.BillWithCycles
import com.example.data.dao.DebtWithPayments
import com.example.data.entities.BillCycleEntity
import com.example.data.entities.BillEntity
import com.example.data.entities.DebtEntity
import com.example.data.entities.PaymentEntity
import com.example.data.repository.DailyTargetStatus
import com.example.domain.BillCycleStatus
import com.example.domain.BillFrequency
import com.example.domain.DashboardMetricsCalculator
import com.example.domain.DebtDirection
import com.example.domain.DebtStatus
import com.example.settings.AppThemeMode
import com.example.ui.theme.resolveCalmLedgerPalette
import com.example.utils.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardMetricsCalculatorUnitTest {

  // 2026-12-16 10:00:00 Asia/Colombo (16th of 31 days -> 16 days remaining incl. today)
  private val nowColombo = 1_797_395_400_000L

  @Test
  fun emptyLedger_neverDividesByZero_andProducesZeroTargets() {
    val summary =
      DashboardMetricsCalculator.calculate(
        billsWithCycles = emptyList(),
        debtsWithPayments = emptyList(),
        payments = emptyList(),
        totalIncomeMinor = 0L,
        totalExpenseMinor = 0L,
        totalSavingsMinor = 0L,
        categoryCount = 8,
        hasIncomeExpenseOrSaving = false,
        nowEpochMillis = nowColombo,
        timeZoneId = DateTimeUtils.DEFAULT_TIMEZONE_ID,
      )

    assertEquals(0L, summary.totalMonthlyBillsMinor)
    assertEquals(0L, summary.pendingBillsMinor)
    assertEquals(0L, summary.activeOwedByMeMinor)
    assertEquals(0L, summary.totalPaidThisMonthMinor)
    assertEquals(0L, summary.totalRemainingObligationsMinor)
    assertEquals(0f, summary.overallProgressFraction, 0.0001f)
    assertEquals(0, summary.overallProgressPercent)
    assertEquals(0L, summary.dailySavingTargetMinor)
    assertEquals(DailyTargetStatus.ON_TRACK, summary.dailyTargetStatus)
    assertEquals(0, summary.billsDueTodayCount)
    assertEquals(0, summary.overduePaymentsCount)
  }

  @Test
  fun mixedObligations_computesBillsDebtsProgressDailyTargetAndDueToday() {
    val todayStart = DateTimeUtils.startOfDayEpochMillis(nowColombo)
    val yearMonth = DateTimeUtils.currentYearMonth(nowColombo)

    val rentBill =
      BillEntity(
        id = "b_rent",
        title = "Apartment Rent",
        amountMinor = 4_000_000L, // Rs. 40,000
        frequency = BillFrequency.MONTHLY,
        dueDayOfMonth = 16,
        createdAtMillis = nowColombo,
        updatedAtMillis = nowColombo,
      )
    val rentCycle =
      BillCycleEntity(
        id = "c_rent",
        billId = "b_rent",
        cycleYearMonth = yearMonth,
        dueDateEpochMillis = todayStart + 3_600_000L, // Due today
        expectedAmountMinor = 4_000_000L,
        paidAmountMinor = 2_000_000L, // Half paid
        status = BillCycleStatus.DUE_SOON,
        createdAtMillis = nowColombo,
        updatedAtMillis = nowColombo,
      )

    val debt =
      DebtEntity(
        id = "d_loan",
        title = "Home Appliance Plan",
        counterpartyName = "Nimal",
        direction = DebtDirection.OWED_BY_ME,
        principalAmountMinor = 2_000_000L, // Rs. 20,000
        remainingAmountMinor = 1_000_000L, // Rs. 10,000 remaining
        startDateEpochMillis = nowColombo - 86_400_000L,
        dueDateEpochMillis = todayStart + (5L * 86_400_000L),
        status = DebtStatus.ACTIVE,
        createdAtMillis = nowColombo,
        updatedAtMillis = nowColombo,
      )

    val payment =
      PaymentEntity(
        id = "p_1",
        billCycleId = "c_rent",
        amountMinor = 2_000_000L,
        paidAtEpochMillis = nowColombo - 1_000L,
        createdAtMillis = nowColombo,
        updatedAtMillis = nowColombo,
      )

    val summary =
      DashboardMetricsCalculator.calculate(
        billsWithCycles = listOf(BillWithCycles(rentBill, listOf(rentCycle))),
        debtsWithPayments = listOf(DebtWithPayments(debt, emptyList())),
        payments = listOf(payment),
        totalIncomeMinor = 8_000_000L,
        totalExpenseMinor = 1_500_000L,
        totalSavingsMinor = 1_000_000L,
        categoryCount = 8,
        hasIncomeExpenseOrSaving = true,
        nowEpochMillis = nowColombo,
        timeZoneId = DateTimeUtils.DEFAULT_TIMEZONE_ID,
      )

    assertEquals(4_000_000L, summary.totalMonthlyBillsMinor)
    assertEquals(2_000_000L, summary.pendingBillsMinor)
    assertEquals(1_000_000L, summary.activeOwedByMeMinor)
    assertEquals(2_000_000L, summary.totalPaidThisMonthMinor)
    assertEquals(3_000_000L, summary.totalRemainingObligationsMinor)
    // Paid 3,000,000 out of 6,000,000 total obligations -> 50%
    assertEquals(50, summary.overallProgressPercent)
    assertEquals(1, summary.billsDueTodayCount)
    assertEquals(2_000_000L, summary.billsDueTodayMinor)
    assertEquals(0, summary.overduePaymentsCount)
    assertEquals(DailyTargetStatus.DUE_TODAY, summary.dailyTargetStatus)
    assertTrue(summary.dailySavingTargetMinor > 0L)
    assertEquals(1, summary.upcomingBills.size)
    assertEquals(1, summary.upcomingDebts.size)
    assertEquals(1, summary.recentPayments.size)
    assertEquals("Apartment Rent", summary.recentPayments.first().title)
  }

  @Test
  fun overdueBill_setsOverdueActionRequiredStatus() {
    val todayStart = DateTimeUtils.startOfDayEpochMillis(nowColombo)
    val yearMonth = DateTimeUtils.currentYearMonth(nowColombo)

    val bill =
      BillEntity(
        id = "b_water",
        title = "Water Board",
        amountMinor = 150_000L,
        dueDayOfMonth = 10,
        createdAtMillis = nowColombo,
        updatedAtMillis = nowColombo,
      )
    val overdueCycle =
      BillCycleEntity(
        id = "c_water",
        billId = "b_water",
        cycleYearMonth = yearMonth,
        dueDateEpochMillis = todayStart - 86_400_000L, // Yesterday
        expectedAmountMinor = 150_000L,
        status = BillCycleStatus.OVERDUE,
        createdAtMillis = nowColombo,
        updatedAtMillis = nowColombo,
      )

    val summary =
      DashboardMetricsCalculator.calculate(
        billsWithCycles = listOf(BillWithCycles(bill, listOf(overdueCycle))),
        debtsWithPayments = emptyList(),
        payments = emptyList(),
        totalIncomeMinor = 0L,
        totalExpenseMinor = 0L,
        totalSavingsMinor = 0L,
        categoryCount = 8,
        hasIncomeExpenseOrSaving = false,
        nowEpochMillis = nowColombo,
      )

    assertEquals(1, summary.overduePaymentsCount)
    assertEquals(150_000L, summary.overduePaymentsMinor)
    assertEquals(DailyTargetStatus.OVERDUE_ACTION_REQUIRED, summary.dailyTargetStatus)
  }

  @Test
  fun themes_resolveDistinctPalettesForAllThreeModesAndSystemDefault() {
    val mint = resolveCalmLedgerPalette(AppThemeMode.MINT_IVORY, systemInDarkTheme = false)
    val slate = resolveCalmLedgerPalette(AppThemeMode.SLATE_MIDNIGHT, systemInDarkTheme = false)
    val ocean = resolveCalmLedgerPalette(AppThemeMode.OCEAN_MIST, systemInDarkTheme = false)
    val systemDark = resolveCalmLedgerPalette(AppThemeMode.SYSTEM_DEFAULT, systemInDarkTheme = true)

    assertEquals(false, mint.extended.isDark)
    assertEquals(true, slate.extended.isDark)
    assertEquals(false, ocean.extended.isDark)
    assertEquals(slate.colorScheme.background, systemDark.colorScheme.background)

    assertNotEquals(mint.colorScheme.background, ocean.colorScheme.background)
    assertNotEquals(mint.colorScheme.primary, ocean.colorScheme.primary)
    assertNotEquals(mint.colorScheme.background, slate.colorScheme.background)
  }
}
