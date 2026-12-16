package com.example.domain

import com.example.data.entities.DailySavingRecordEntity
import com.example.utils.DateTimeUtils

enum class DailyCompletionState {
  COMPLETED,
  IN_PROGRESS,
  NOT_STARTED,
  NO_TARGET_SAVED,
}

data class DailySavingPlannerSummary(
  val todayDateKey: String,
  val todayTargetMinor: Long,
  val derivedObligationDailyTargetMinor: Long,
  val isUsingCustomTarget: Boolean,
  val savedTodayMinor: Long,
  val remainingDailyTargetMinor: Long,
  val weeklyTargetMinor: Long,
  val savedThisWeekMinor: Long,
  val monthlyTargetMinor: Long,
  val savedThisMonthMinor: Long,
  val totalSavedRecordsMinor: Long,
  val currentStreakDays: Int,
  val dailyProgressFraction: Float,
  val completionState: DailyCompletionState,
)

object DailySavingPlannerCalculator {

  fun calculate(
    records: List<DailySavingRecordEntity>,
    obligationDailyTargetMinor: Long,
    customDailyTargetMinor: Long,
    nowEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
    timeZoneId: String = DateTimeUtils.DEFAULT_TIMEZONE_ID,
  ): DailySavingPlannerSummary {
    val activeRecords = records.filter { !it.isDeleted && it.amountMinor > 0L }
    val todayKey = DateTimeUtils.dateKeyFromEpochMillis(nowEpochMillis, timeZoneId)
    val weekStart = DateTimeUtils.startOfWeekEpochMillis(nowEpochMillis, timeZoneId)
    val monthStart = DateTimeUtils.startOfMonthEpochMillis(nowEpochMillis, timeZoneId)
    val monthEnd = DateTimeUtils.endOfMonthEpochMillis(nowEpochMillis, timeZoneId)
    val daysInMonth = DateTimeUtils.daysInMonth(nowEpochMillis, timeZoneId)

    val safeObligationDaily = obligationDailyTargetMinor.coerceAtLeast(0L)
    val safeCustomDaily = customDailyTargetMinor.coerceAtLeast(0L)
    val isCustom = safeCustomDaily > 0L
    val todayTarget = if (isCustom) safeCustomDaily else safeObligationDaily

    val savedToday =
      activeRecords.filter { it.dateKey == todayKey }.sumOf { it.amountMinor.coerceAtLeast(0L) }
    val remainingToday = (todayTarget - savedToday).coerceAtLeast(0L)

    val weeklyTarget = todayTarget * 7L
    val savedThisWeek =
      activeRecords
        .filter { it.recordedAtEpochMillis in weekStart..(DateTimeUtils.endOfDayEpochMillis(nowEpochMillis, timeZoneId)) }
        .sumOf { it.amountMinor.coerceAtLeast(0L) }

    val monthlyTarget = todayTarget * daysInMonth.toLong()
    val savedThisMonth =
      activeRecords
        .filter { it.recordedAtEpochMillis in monthStart until monthEnd }
        .sumOf { it.amountMinor.coerceAtLeast(0L) }

    val totalSaved = activeRecords.sumOf { it.amountMinor.coerceAtLeast(0L) }

    val streak = computeCurrentStreak(activeRecords, todayKey, timeZoneId)

    val progressFraction =
      when {
        todayTarget > 0L -> (savedToday.toDouble() / todayTarget.toDouble()).toFloat().coerceIn(0f, 1f)
        savedToday > 0L -> 1f
        else -> 0f
      }

    val completionState =
      when {
        todayTarget > 0L && savedToday >= todayTarget -> DailyCompletionState.COMPLETED
        todayTarget > 0L && savedToday > 0L -> DailyCompletionState.IN_PROGRESS
        todayTarget > 0L -> DailyCompletionState.NOT_STARTED
        savedToday > 0L -> DailyCompletionState.NO_TARGET_SAVED
        else -> DailyCompletionState.NOT_STARTED
      }

    return DailySavingPlannerSummary(
      todayDateKey = todayKey,
      todayTargetMinor = todayTarget,
      derivedObligationDailyTargetMinor = safeObligationDaily,
      isUsingCustomTarget = isCustom,
      savedTodayMinor = savedToday,
      remainingDailyTargetMinor = remainingToday,
      weeklyTargetMinor = weeklyTarget,
      savedThisWeekMinor = savedThisWeek,
      monthlyTargetMinor = monthlyTarget,
      savedThisMonthMinor = savedThisMonth,
      totalSavedRecordsMinor = totalSaved,
      currentStreakDays = streak,
      dailyProgressFraction = progressFraction,
      completionState = completionState,
    )
  }

  /**
   * Computes consecutive saved days ending today (or ending yesterday if today has not yet been logged).
   */
  fun computeCurrentStreak(
    activeRecords: List<DailySavingRecordEntity>,
    todayKey: String,
    timeZoneId: String = DateTimeUtils.DEFAULT_TIMEZONE_ID,
  ): Int {
    val activeDateKeys =
      activeRecords.filter { !it.isDeleted && it.amountMinor > 0L }.map { it.dateKey }.toSet()
    if (activeDateKeys.isEmpty()) return 0

    var cursor =
      if (activeDateKeys.contains(todayKey)) {
        todayKey
      } else {
        val yesterday = DateTimeUtils.previousDateKey(todayKey, timeZoneId)
        if (activeDateKeys.contains(yesterday)) yesterday else return 0
      }

    var streak = 0
    while (activeDateKeys.contains(cursor) && streak < 3650) {
      streak++
      cursor = DateTimeUtils.previousDateKey(cursor, timeZoneId)
    }
    return streak
  }
}
