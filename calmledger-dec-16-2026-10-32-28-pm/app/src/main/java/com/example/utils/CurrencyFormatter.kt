package com.example.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Accurate currency formatting and minor-unit conversions for Sri Lankan Rupees (LKR).
 * All persisted monetary values use integer minor units (cents, 1 LKR = 100 minor units)
 * or BigDecimal arithmetic to avoid floating-point rounding drift.
 */
object CurrencyFormatter {
  const val DEFAULT_CURRENCY_CODE = "LKR"
  const val DEFAULT_CURRENCY_PREFIX = "Rs."
  private const val MINOR_UNITS_PER_MAJOR = 100L
  private val MINOR_DIVISOR = BigDecimal(MINOR_UNITS_PER_MAJOR)

  private val lkrSymbols =
    DecimalFormatSymbols(Locale.US).apply {
      groupingSeparator = ','
      decimalSeparator = '.'
    }

  fun minorUnitsToBigDecimal(amountMinor: Long): BigDecimal =
    BigDecimal(amountMinor).divide(MINOR_DIVISOR, 2, RoundingMode.HALF_UP)

  fun bigDecimalToMinorUnits(amount: BigDecimal): Long =
    amount.multiply(MINOR_DIVISOR).setScale(0, RoundingMode.HALF_UP).longValueExact()

  /**
   * Formats minor-unit amounts in consistent Sri Lankan Rupee style:
   * - Exact whole rupees (e.g., 150000 minor): "Rs. 1,500"
   * - Fractional cents (e.g., 150050 minor): "Rs. 1,500.50"
   * - Negative amounts: "-Rs. 1,500"
   */
  fun formatLkr(amountMinor: Long, showZeroDecimals: Boolean = false): String {
    val isNegative = amountMinor < 0L
    val absMinor = kotlin.math.abs(amountMinor)
    val decimal = minorUnitsToBigDecimal(absMinor)
    val hasCents = (absMinor % MINOR_UNITS_PER_MAJOR) != 0L

    val pattern = if (hasCents || showZeroDecimals) "#,##0.00" else "#,##0"
    val formatter = DecimalFormat(pattern, lkrSymbols)
    val formattedNumber = formatter.format(decimal)
    return if (isNegative) {
      "-$DEFAULT_CURRENCY_PREFIX $formattedNumber"
    } else {
      "$DEFAULT_CURRENCY_PREFIX $formattedNumber"
    }
  }

  fun formatBigDecimalLkr(amount: BigDecimal, showZeroDecimals: Boolean = false): String =
    formatLkr(bigDecimalToMinorUnits(amount), showZeroDecimals)

  /**
   * Parses a user-entered LKR decimal string (with optional commas) into minor units.
   * Returns null if malformed or negative. Blank input is NOT parsed here so callers
   * can distinguish empty optional fields from explicit invalid numbers.
   */
  fun parseLkrInputToMinor(rawInput: String): Long? {
    val sanitized = rawInput.trim().replace(",", "").replace(" ", "")
    if (sanitized.isEmpty()) return null
    val decimal = sanitized.toBigDecimalOrNull() ?: return null
    if (decimal < BigDecimal.ZERO) return null
    return runCatching { bigDecimalToMinorUnits(decimal) }.getOrNull()
  }

  fun minorUnitsToEditableString(amountMinor: Long): String {
    val safeMinor = amountMinor.coerceAtLeast(0L)
    if (safeMinor % MINOR_UNITS_PER_MAJOR == 0L) {
      return (safeMinor / MINOR_UNITS_PER_MAJOR).toString()
    }
    return minorUnitsToBigDecimal(safeMinor).stripTrailingZeros().toPlainString()
  }
}
