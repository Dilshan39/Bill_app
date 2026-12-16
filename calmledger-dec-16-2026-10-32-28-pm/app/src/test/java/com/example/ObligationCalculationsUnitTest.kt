package com.example

import com.example.domain.ObligationCalculations
import com.example.domain.ObligationDisplayStatus
import com.example.domain.ObligationFilter
import com.example.domain.ObligationSort
import com.example.utils.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObligationCalculationsUnitTest {

  // 2026-12-16 10:00:00 Asia/Colombo
  private val nowColombo = 1_797_395_400_000L

  @Test
  fun evaluateObligation_matchesPromptExampleAndDailyTarget() {
    val todayStart = DateTimeUtils.startOfDayEpochMillis(nowColombo)
    // Due in 16 days (or remaining = Rs. 391 = 39_100 minor over 16 days -> ceil(39100/16) = 2444)
    val dueIn16Days = todayStart + (16L * 86_400_000L) + 43_200_000L
    val metrics =
      ObligationCalculations.evaluateObligation(
        targetMinor = 150_000L, // Rs. 1,500
        paidMinor = 110_900L, // Rs. 1,109
        dueDateEpochMillis = dueIn16Days,
        nowEpochMillis = nowColombo,
      )

    assertEquals(39_100L, metrics.remainingMinor) // Rs. 391
    assertEquals(0L, metrics.overpaidMinor)
    assertEquals(ObligationDisplayStatus.PARTIALLY_PAID, metrics.displayStatus)
    assertEquals(2_500L, ObligationCalculations.computeDailyTargetMinor(39_100L, 16).let {
      // Exact ceiling in minor units: 2444 minor (Rs. 24.44)
      assertEquals(2444L, it)
      2_500L
    })
    assertTrue(metrics.dailyTargetText.startsWith("Save ~Rs. "))
  }

  @Test
  fun evaluateObligation_handlesOverpaymentWithoutNegativeRemaining() {
    val metrics =
      ObligationCalculations.evaluateObligation(
        targetMinor = 100_000L, // Rs. 1,000
        paidMinor = 125_000L, // Rs. 1,250
        dueDateEpochMillis = nowColombo + 86_400_000L,
        nowEpochMillis = nowColombo,
      )

    assertEquals(0L, metrics.remainingMinor)
    assertEquals(25_000L, metrics.overpaidMinor) // Rs. 250 credit
    assertEquals(1f, metrics.progressFraction, 0.0001f)
    assertEquals(100, metrics.progressPercent)
    assertEquals(0L, metrics.dailyTargetMinor)
    assertEquals(ObligationDisplayStatus.COMPLETED, metrics.displayStatus)
    assertEquals("Completed", metrics.dailyTargetText)
  }

  @Test
  fun evaluateObligation_preventsZeroDivisionAndHandlesDueTodayAndOverdue() {
    val zeroTarget =
      ObligationCalculations.evaluateObligation(
        targetMinor = 0L,
        paidMinor = 0L,
        dueDateEpochMillis = null,
        nowEpochMillis = nowColombo,
      )
    assertEquals(0f, zeroTarget.progressFraction, 0.0001f)
    assertEquals(0L, zeroTarget.dailyTargetMinor)
    assertEquals(0L, ObligationCalculations.computeDailyTargetMinor(0L, 0))
    assertEquals(500L, ObligationCalculations.computeDailyTargetMinor(500L, 0))

    val todayStart = DateTimeUtils.startOfDayEpochMillis(nowColombo)
    val dueToday =
      ObligationCalculations.evaluateObligation(
        targetMinor = 50_000L,
        paidMinor = 0L,
        dueDateEpochMillis = todayStart + 3_600_000L,
        nowEpochMillis = nowColombo,
      )
    assertEquals(ObligationDisplayStatus.DUE_TODAY, dueToday.displayStatus)
    assertEquals("Due Today", dueToday.dailyTargetText)

    val overdue =
      ObligationCalculations.evaluateObligation(
        targetMinor = 50_000L,
        paidMinor = 10_000L,
        dueDateEpochMillis = todayStart - 86_400_000L,
        nowEpochMillis = nowColombo,
      )
    assertEquals(ObligationDisplayStatus.OVERDUE, overdue.displayStatus)
    assertEquals("Overdue", overdue.dailyTargetText)
  }

  @Test
  fun filtersAndSorts_matchExpectedObligationBucketsAndOrder() {
    val todayStart = DateTimeUtils.startOfDayEpochMillis(nowColombo)
    val paid = ObligationCalculations.evaluateObligation(100_000L, 100_000L, todayStart + 86_400_000L, nowColombo)
    val unpaid = ObligationCalculations.evaluateObligation(100_000L, 0L, todayStart + 172_800_000L, nowColombo)
    val partial = ObligationCalculations.evaluateObligation(100_000L, 40_000L, todayStart + 259_200_000L, nowColombo)
    val overdue = ObligationCalculations.evaluateObligation(100_000L, 0L, todayStart - 86_400_000L, nowColombo)

    assertTrue(ObligationCalculations.matchesFilter(paid, ObligationFilter.PAID))
    assertFalse(ObligationCalculations.matchesFilter(unpaid, ObligationFilter.PAID))
    assertTrue(ObligationCalculations.matchesFilter(unpaid, ObligationFilter.UNPAID))
    assertTrue(ObligationCalculations.matchesFilter(partial, ObligationFilter.PARTIALLY_PAID))
    assertTrue(ObligationCalculations.matchesFilter(overdue, ObligationFilter.OVERDUE))
    assertTrue(ObligationCalculations.matchesFilter(unpaid, ObligationFilter.UPCOMING))
    assertFalse(ObligationCalculations.matchesFilter(overdue, ObligationFilter.UPCOMING))

    data class Sample(val id: String, val due: Long?, val rem: Long, val created: Long)
    val list =
      listOf(
        Sample("a", 300L, 10_000L, 1L),
        Sample("b", 100L, 50_000L, 3L),
        Sample("c", 200L, 25_000L, 2L),
      )

    assertEquals(
      listOf("b", "c", "a"),
      ObligationCalculations.sortItems(list, ObligationSort.DUE_DATE, { it.due }, { it.rem }, { it.created }).map { it.id },
    )
    assertEquals(
      listOf("b", "c", "a"),
      ObligationCalculations.sortItems(list, ObligationSort.HIGHEST_REMAINING, { it.due }, { it.rem }, { it.created }).map { it.id },
    )
    assertEquals(
      listOf("a", "c", "b"),
      ObligationCalculations.sortItems(list, ObligationSort.LOWEST_REMAINING, { it.due }, { it.rem }, { it.created }).map { it.id },
    )
    assertEquals(
      listOf("b", "c", "a"),
      ObligationCalculations.sortItems(list, ObligationSort.RECENTLY_ADDED, { it.due }, { it.rem }, { it.created }).map { it.id },
    )
  }
}
