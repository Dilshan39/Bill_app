package com.example.domain

import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

data class ObligationMetrics(
  val targetMinor: Long,
  val paidMinor: Long,
  val remainingMinor: Long,
  val overpaidMinor: Long,
  val progressFraction: Float,
  val progressPercent: Int,
  val dailyTargetMinor: Long,
  val daysRemaining: Int,
  val displayStatus: ObligationDisplayStatus,
  val dailyTargetText: String,
)

/**
 * Single source of truth for obligation math across Dashboard, Bills, Debts, and future screens.
 * - Never returns negative remaining balances or negative daily targets.
 * - Preserves overpayment amounts separately.
 * - Guards strictly against division by zero.
 */
object ObligationCalculations {

  fun computeRemainingMinor(targetMinor: Long, paidMinor: Long): Long {
    val safeTarget = targetMinor.coerceAtLeast(0L)
    val safePaid = paidMinor.coerceAtLeast(0L)
    return (safeTarget - safePaid).coerceAtLeast(0L)
  }

  fun computeOverpaidMinor(targetMinor: Long, paidMinor: Long): Long {
    val safeTarget = targetMinor.coerceAtLeast(0L)
    val safePaid = paidMinor.coerceAtLeast(0L)
    return (safePaid - safeTarget).coerceAtLeast(0L)
  }

  fun computeProgressFraction(targetMinor: Long, paidMinor: Long): Float {
    val safeTarget = targetMinor.coerceAtLeast(0L)
    if (safeTarget <= 0L) return 0f
    val clampedPaid = paidMinor.coerceIn(0L, safeTarget)
    return (clampedPaid.toDouble() / safeTarget.toDouble()).toFloat().coerceIn(0f, 1f)
  }

  fun computeDailyTargetMinor(remainingMinor: Long, remainingDays: Int): Long {
    val safeRemaining = remainingMinor.coerceAtLeast(0L)
    if (safeRemaining <= 0L) return 0L
    val safeDays = remainingDays.coerceAtLeast(1)
    return BigDecimal(safeRemaining)
      .divide(BigDecimal(safeDays), 0, RoundingMode.CEILING)
      .longValueExact()
      .coerceAtLeast(0L)
  }

  fun evaluateObligation(
    targetMinor: Long,
    paidMinor: Long,
    dueDateEpochMillis: Long?,
    nowEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
    timeZoneId: String = DateTimeUtils.DEFAULT_TIMEZONE_ID,
  ): ObligationMetrics {
    val safeTarget = targetMinor.coerceAtLeast(0L)
    val safePaid = paidMinor.coerceAtLeast(0L)
    val remaining = computeRemainingMinor(safeTarget, safePaid)
    val overpaid = computeOverpaidMinor(safeTarget, safePaid)
    val progressFraction = computeProgressFraction(safeTarget, safePaid)
    val progressPercent = (progressFraction * 100f).roundToInt().coerceIn(0, 100)

    val todayStart = DateTimeUtils.startOfDayEpochMillis(nowEpochMillis, timeZoneId)
    val todayEnd = DateTimeUtils.endOfDayEpochMillis(nowEpochMillis, timeZoneId)

    val isCompleted = safeTarget > 0L && remaining == 0L
    val isOverdue = !isCompleted && dueDateEpochMillis != null && dueDateEpochMillis < todayStart
    val isDueToday =
      !isCompleted && dueDateEpochMillis != null && dueDateEpochMillis in todayStart until todayEnd

    val displayStatus =
      when {
        isCompleted -> ObligationDisplayStatus.COMPLETED
        isOverdue -> ObligationDisplayStatus.OVERDUE
        isDueToday -> ObligationDisplayStatus.DUE_TODAY
        safePaid > 0L -> ObligationDisplayStatus.PARTIALLY_PAID
        else -> ObligationDisplayStatus.UPCOMING
      }

    val remainingDays =
      when {
        isCompleted -> 1
        isOverdue || isDueToday -> 1
        dueDateEpochMillis != null ->
          DateTimeUtils.daysUntilDue(dueDateEpochMillis, nowEpochMillis, timeZoneId)
        else -> DateTimeUtils.daysRemainingInMonth(nowEpochMillis, timeZoneId)
      }

    val dailyTargetMinor = computeDailyTargetMinor(remaining, remainingDays)

    val dailyTargetText =
      when (displayStatus) {
        ObligationDisplayStatus.COMPLETED -> "Completed"
        ObligationDisplayStatus.OVERDUE -> "Overdue"
        ObligationDisplayStatus.DUE_TODAY -> "Due Today"
        ObligationDisplayStatus.PARTIALLY_PAID,
        ObligationDisplayStatus.UPCOMING ->
          "Save ~${CurrencyFormatter.formatLkr(dailyTargetMinor)} / day"
      }

    return ObligationMetrics(
      targetMinor = safeTarget,
      paidMinor = safePaid,
      remainingMinor = remaining,
      overpaidMinor = overpaid,
      progressFraction = progressFraction,
      progressPercent = progressPercent,
      dailyTargetMinor = dailyTargetMinor,
      daysRemaining = remainingDays,
      displayStatus = displayStatus,
      dailyTargetText = dailyTargetText,
    )
  }

  fun matchesFilter(
    metrics: ObligationMetrics,
    filter: ObligationFilter,
  ): Boolean =
    when (filter) {
      ObligationFilter.ALL -> true
      ObligationFilter.PAID -> metrics.displayStatus == ObligationDisplayStatus.COMPLETED
      ObligationFilter.UNPAID ->
        metrics.paidMinor == 0L && metrics.remainingMinor > 0L
      ObligationFilter.PARTIALLY_PAID ->
        metrics.paidMinor > 0L && metrics.remainingMinor > 0L
      ObligationFilter.OVERDUE -> metrics.displayStatus == ObligationDisplayStatus.OVERDUE
      ObligationFilter.UPCOMING ->
        metrics.remainingMinor > 0L && metrics.displayStatus != ObligationDisplayStatus.OVERDUE
    }

  fun <T> sortItems(
    items: List<T>,
    sort: ObligationSort,
    dueDateSelector: (T) -> Long?,
    remainingSelector: (T) -> Long,
    createdAtSelector: (T) -> Long,
  ): List<T> =
    when (sort) {
      ObligationSort.DUE_DATE ->
        items.sortedWith(
          compareBy<T> { dueDateSelector(it) ?: Long.MAX_VALUE }
            .thenByDescending { remainingSelector(it) }
        )
      ObligationSort.HIGHEST_REMAINING ->
        items.sortedWith(
          compareByDescending<T> { remainingSelector(it) }
            .thenBy { dueDateSelector(it) ?: Long.MAX_VALUE }
        )
      ObligationSort.LOWEST_REMAINING ->
        items.sortedWith(
          compareBy<T> { remainingSelector(it) }
            .thenBy { dueDateSelector(it) ?: Long.MAX_VALUE }
        )
      ObligationSort.RECENTLY_ADDED ->
        items.sortedByDescending { createdAtSelector(it) }
    }
}
