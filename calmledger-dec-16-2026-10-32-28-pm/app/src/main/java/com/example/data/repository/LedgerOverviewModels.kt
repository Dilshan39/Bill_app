package com.example.data.repository

import com.example.data.dao.BillWithCycles
import com.example.data.dao.DebtWithPayments
import com.example.data.entities.CategoryEntity
import com.example.data.entities.NotificationRecordEntity
import com.example.data.entities.PaymentEntity
import com.example.domain.BillCycleStatus
import com.example.domain.BillFrequency
import com.example.domain.DebtCategory
import com.example.domain.DebtDirection
import com.example.domain.PaymentMethod
import com.example.domain.PaymentTargetType

enum class DailyTargetStatus {
  ON_TRACK,
  DUE_TODAY,
  OVERDUE_ACTION_REQUIRED,
}

data class UpcomingBillItem(
  val cycleId: String,
  val billId: String,
  val title: String,
  val dueDateEpochMillis: Long,
  val remainingMinor: Long,
  val expectedMinor: Long,
  val status: BillCycleStatus,
  val isDueToday: Boolean,
  val isOverdue: Boolean,
)

data class UpcomingDebtItem(
  val debtId: String,
  val title: String,
  val counterpartyName: String,
  val direction: DebtDirection,
  val remainingMinor: Long,
  val principalMinor: Long,
  val dueDateEpochMillis: Long?,
  val isDueToday: Boolean,
  val isOverdue: Boolean,
)

data class RecentPaymentItem(
  val paymentId: String,
  val title: String,
  val paymentMethod: String,
  val paidAtEpochMillis: Long,
  val amountMinor: Long,
)

data class LedgerOverviewSummary(
  val totalIncomeMinor: Long = 0L,
  val totalExpenseMinor: Long = 0L,
  val totalSavingsMinor: Long = 0L,
  val pendingBillsMinor: Long = 0L,
  val activeOwedByMeMinor: Long = 0L,
  val activeOwedToMeMinor: Long = 0L,
  val totalMonthlyBillsMinor: Long = 0L,
  val totalPaidThisMonthMinor: Long = 0L,
  val totalRemainingObligationsMinor: Long = 0L,
  val overallProgressFraction: Float = 0f,
  val overallProgressPercent: Int = 0,
  val dailySavingTargetMinor: Long = 0L,
  val dailyTargetStatus: DailyTargetStatus = DailyTargetStatus.ON_TRACK,
  val billsDueTodayCount: Int = 0,
  val billsDueTodayMinor: Long = 0L,
  val overduePaymentsCount: Int = 0,
  val overduePaymentsMinor: Long = 0L,
  val daysRemainingInMonth: Int = 1,
  val upcomingBills: List<UpcomingBillItem> = emptyList(),
  val upcomingDebts: List<UpcomingDebtItem> = emptyList(),
  val recentPayments: List<RecentPaymentItem> = emptyList(),
  val activeBillCount: Int = 0,
  val activeDebtCount: Int = 0,
  val categoryCount: Int = 0,
  val hasAnyFinancialRecords: Boolean = false,
) {
  val netCashflowMinor: Long
    get() = totalIncomeMinor - totalExpenseMinor
}

data class BillsOverviewState(
  val billsWithCycles: List<BillWithCycles> = emptyList(),
  val totalPendingMinor: Long = 0L,
  val billCategories: List<CategoryEntity> = emptyList(),
  val payments: List<PaymentEntity> = emptyList(),
)

data class DebtsOverviewState(
  val debtsWithPayments: List<DebtWithPayments> = emptyList(),
  val totalOwedByMeMinor: Long = 0L,
  val totalOwedToMeMinor: Long = 0L,
)

data class InsightsOverviewState(
  val totalIncomeMinor: Long = 0L,
  val totalExpenseMinor: Long = 0L,
  val totalSavingsMinor: Long = 0L,
  val categories: List<CategoryEntity> = emptyList(),
  val scheduledNotifications: List<NotificationRecordEntity> = emptyList(),
)

data class BillUpsertRequest(
  val billId: String? = null,
  val cycleId: String? = null,
  val title: String,
  val categoryId: String?,
  val targetAmountMinor: Long,
  val paidSoFarMinor: Long,
  val dueDateEpochMillis: Long,
  val contactName: String,
  val contactPhone: String,
  val notes: String,
  val frequency: BillFrequency,
  val customIntervalDays: Int? = null,
)

data class DebtUpsertRequest(
  val debtId: String? = null,
  val lenderName: String,
  val debtCategory: DebtCategory,
  val originalAmountMinor: Long,
  val paidAmountMinor: Long,
  val dueDateEpochMillis: Long?,
  val contactNumber: String,
  val interestRateBps: Int,
  val installmentAmountMinor: Long?,
  val notes: String,
  val direction: DebtDirection = DebtDirection.OWED_BY_ME,
)

data class PaymentTransactionItem(
  val paymentId: String,
  val targetType: PaymentTargetType,
  val targetId: String?,
  val targetTitle: String,
  val contactPhone: String,
  val amountMinor: Long,
  val paymentMethod: PaymentMethod,
  val paidAtEpochMillis: Long,
  val note: String,
  val targetTotalMinor: Long,
  val targetPaidMinor: Long,
  val targetRemainingMinor: Long,
)

data class PaymentCelebrationSummary(
  val targetName: String,
  val targetType: PaymentTargetType,
  val amountAddedMinor: Long,
  val updatedTotalPaidMinor: Long,
  val originalTargetMinor: Long,
  val remainingBalanceMinor: Long,
  val overpaidMinor: Long,
  val progressFraction: Float,
  val progressPercent: Int,
  val paymentDateEpochMillis: Long,
  val paymentMethod: PaymentMethod,
  val contactPhone: String,
)

data class PaymentEditRequest(
  val paymentId: String,
  val amountMinor: Long,
  val paymentMethod: PaymentMethod,
  val paidAtEpochMillis: Long,
  val note: String,
)

data class DailySavingUpsertRequest(
  val recordId: String? = null,
  val amountMinor: Long,
  val recordedAtEpochMillis: Long,
  val note: String,
)
