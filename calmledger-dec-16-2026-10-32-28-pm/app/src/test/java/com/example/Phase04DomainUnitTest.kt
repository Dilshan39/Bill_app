package com.example

import com.example.data.entities.DailySavingRecordEntity
import com.example.domain.CelebrationStickerCatalog
import com.example.domain.DailyCompletionState
import com.example.domain.DailySavingPlannerCalculator
import com.example.utils.DateTimeUtils
import com.example.utils.ReceiptGenerator
import com.example.utils.ReceiptPayload
import com.example.viewmodel.QuickAmountHelper
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase04DomainUnitTest {

  private fun colomboMiddayMillis(year: Int, month: Int, day: Int): Long =
    Calendar.getInstance(TimeZone.getTimeZone(DateTimeUtils.DEFAULT_TIMEZONE_ID))
      .apply {
        set(year, month - 1, day, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
      .timeInMillis

  @Test
  fun celebrationStickerCatalog_has1000UniqueCombinationsAndAvoidsImmediateRepeats() {
    val distinctKeys =
      (0 until CelebrationStickerCatalog.CATALOG_SIZE)
        .map { idx ->
          val sticker = CelebrationStickerCatalog.stickerAt(idx)
          Triple(sticker.shape, sticker.iconName, sticker.emoji)
        }
        .toSet()

    assertEquals(1000, distinctKeys.size)

    var previous = CelebrationStickerCatalog.stickerAt(42)
    repeat(50) {
      val next = CelebrationStickerCatalog.nextNonRepeatingSticker(previous.index)
      assertNotEquals(previous.index, next.index)
      assertNotEquals(previous.emoji, next.emoji)
      assertNotEquals(previous.iconName, next.iconName)
      previous = next
    }
  }

  @Test
  fun dailySavingPlannerCalculator_computesTargetsStreaksAndCompletionStateAccurately() {
    val now = colomboMiddayMillis(2026, 12, 16)
    val yesterday = now - 86_400_000L
    val twoDaysAgo = now - 2 * 86_400_000L

    val records =
      listOf(
        DailySavingRecordEntity(
          id = "s1",
          amountMinor = 50_000L, // Rs. 500
          recordedAtEpochMillis = twoDaysAgo,
          dateKey = DateTimeUtils.dateKeyFromEpochMillis(twoDaysAgo),
          createdAtMillis = twoDaysAgo,
          updatedAtMillis = twoDaysAgo,
        ),
        DailySavingRecordEntity(
          id = "s2",
          amountMinor = 50_000L,
          recordedAtEpochMillis = yesterday,
          dateKey = DateTimeUtils.dateKeyFromEpochMillis(yesterday),
          createdAtMillis = yesterday,
          updatedAtMillis = yesterday,
        ),
        DailySavingRecordEntity(
          id = "s3",
          amountMinor = 100_000L, // Rs. 1,000 today
          recordedAtEpochMillis = now,
          dateKey = DateTimeUtils.dateKeyFromEpochMillis(now),
          createdAtMillis = now,
          updatedAtMillis = now,
        ),
      )

    val summary =
      DailySavingPlannerCalculator.calculate(
        records = records,
        obligationDailyTargetMinor = 100_000L,
        customDailyTargetMinor = 0L,
        nowEpochMillis = now,
      )

    assertEquals(100_000L, summary.todayTargetMinor)
    assertEquals(100_000L, summary.savedTodayMinor)
    assertEquals(0L, summary.remainingDailyTargetMinor)
    assertEquals(700_000L, summary.weeklyTargetMinor)
    assertEquals(3_100_000L, summary.monthlyTargetMinor)
    assertEquals(3, summary.currentStreakDays)
    assertEquals(DailyCompletionState.COMPLETED, summary.completionState)
    assertEquals(1f, summary.dailyProgressFraction, 0.001f)
  }

  @Test
  fun receiptGenerator_formatsLkrDetailsAndNormalizesSriLankanPhones() {
    assertEquals("94771234567", ReceiptGenerator.normalizePhoneForWhatsApp("077 123 4567"))
    assertEquals("94771234567", ReceiptGenerator.normalizePhoneForWhatsApp("+94 77 123 4567"))

    val message =
      ReceiptGenerator.buildReceiptMessage(
        ReceiptPayload(
          itemName = "Shop Rent",
          itemTypeLabel = "Monthly Bill",
          paymentAmountMinor = 250_000L,
          totalPaidMinor = 750_000L,
          originalTargetMinor = 1_500_000L,
          remainingBalanceMinor = 750_000L,
          paymentDateEpochMillis = colomboMiddayMillis(2026, 12, 16),
          contactPhone = "0771234567",
          paymentMethod = "Bank Transfer",
        )
      )

    assertTrue(message.contains("Monthly Bill: Shop Rent"))
    assertTrue(message.contains("Payment Amount: Rs. 2,500"))
    assertTrue(message.contains("Total Paid: Rs. 7,500"))
    assertTrue(message.contains("Original Target: Rs. 15,000"))
    assertTrue(message.contains("Remaining Balance: Rs. 7,500"))
    assertTrue(message.contains("Method: Bank Transfer"))
    assertTrue(message.contains("16 Dec 2026"))
  }

  @Test
  fun quickAmountHelper_accumulatesChipsAndExactTargetsCleanly() {
    assertEquals("500", QuickAmountHelper.addAmountToInput("", 50_000L))
    assertEquals("1500", QuickAmountHelper.addAmountToInput("500", 100_000L))
    assertEquals("6500", QuickAmountHelper.addAmountToInput("1500", 500_000L))
    assertEquals("391", QuickAmountHelper.setExactAmount(39_100L))
  }
}
