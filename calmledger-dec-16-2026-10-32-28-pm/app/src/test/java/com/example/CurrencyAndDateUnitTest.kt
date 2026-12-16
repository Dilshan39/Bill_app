package com.example

import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyAndDateUnitTest {
  @Test
  fun formatLkr_wholeRupees_formatsWithRsPrefixAndGrouping() {
    assertEquals("Rs. 0", CurrencyFormatter.formatLkr(0L))
    assertEquals("Rs. 1,500", CurrencyFormatter.formatLkr(150_000L))
    assertEquals("Rs. 125,000", CurrencyFormatter.formatLkr(12_500_000L))
  }

  @Test
  fun formatLkr_fractionalCentsAndNegatives_formatsAccurately() {
    assertEquals("Rs. 1,500.50", CurrencyFormatter.formatLkr(150_050L))
    assertEquals("-Rs. 2,500", CurrencyFormatter.formatLkr(-250_000L))
    assertEquals("Rs. 1,500.00", CurrencyFormatter.formatLkr(150_000L, showZeroDecimals = true))
  }

  @Test
  fun bigDecimalConversion_preservesMinorUnitsExactly() {
    val minor = CurrencyFormatter.bigDecimalToMinorUnits(BigDecimal("4250.75"))
    assertEquals(425_075L, minor)
    assertEquals(BigDecimal("4250.75"), CurrencyFormatter.minorUnitsToBigDecimal(minor))
  }

  @Test
  fun dateTimeUtils_usesAsiaColomboByDefault() {
    assertEquals("Asia/Colombo", DateTimeUtils.DEFAULT_TIMEZONE_ID)
    // 2026-12-16T00:00:00Z -> 2026-12-16 05:30 IST in Asia/Colombo
    val epochUtc = 1797379200000L
    assertEquals("2026-12", DateTimeUtils.currentYearMonth(epochUtc))
    assertEquals("16 Dec 2026", DateTimeUtils.formatShortDate(epochUtc))
  }
}
