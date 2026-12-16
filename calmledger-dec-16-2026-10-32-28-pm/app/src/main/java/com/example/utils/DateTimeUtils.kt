package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Consistent UTC-epoch storage paired with explicit timezone presentation
 * (defaulting to Asia/Colombo, UTC+05:30). Compatible with API 24+ without desugaring.
 */
object DateTimeUtils {
  const val DEFAULT_TIMEZONE_ID = "Asia/Colombo"

  fun defaultTimeZone(): TimeZone = TimeZone.getTimeZone(DEFAULT_TIMEZONE_ID)

  fun nowEpochMillis(): Long = System.currentTimeMillis()

  fun currentYearMonth(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): String {
    val formatter =
      SimpleDateFormat("yyyy-MM", Locale.US).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
      }
    return formatter.format(Date(epochMillis))
  }

  fun formatShortDate(
    epochMillis: Long,
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): String {
    val formatter =
      SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
      }
    return formatter.format(Date(epochMillis))
  }

  fun formatMonthTitle(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): String {
    val formatter =
      SimpleDateFormat("MMMM yyyy", Locale.US).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
      }
    return formatter.format(Date(epochMillis))
  }

  fun startOfDayEpochMillis(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Long {
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = epochMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return calendar.timeInMillis
  }

  fun endOfDayEpochMillis(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Long {
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = startOfDayEpochMillis(epochMillis, timeZoneId)
        add(Calendar.DAY_OF_MONTH, 1)
      }
    return calendar.timeInMillis
  }

  fun startOfMonthEpochMillis(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Long {
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = epochMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return calendar.timeInMillis
  }

  fun endOfMonthEpochMillis(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Long {
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = startOfMonthEpochMillis(epochMillis, timeZoneId)
        add(Calendar.MONTH, 1)
      }
    return calendar.timeInMillis
  }

  fun daysRemainingInMonth(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Int {
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = epochMillis
      }
    val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
    val totalDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    return (totalDays - currentDay + 1).coerceAtLeast(1)
  }

  fun daysUntilDue(
    dueDateEpochMillis: Long,
    nowEpochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Int {
    val todayStart = startOfDayEpochMillis(nowEpochMillis, timeZoneId)
    val dueStart = startOfDayEpochMillis(dueDateEpochMillis, timeZoneId)
    val diffDays = ((dueStart - todayStart) / DAY_MILLIS).toInt()
    return diffDays.coerceAtLeast(1)
  }

  fun dayOfMonth(
    epochMillis: Long,
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Int {
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = epochMillis
      }
    return calendar.get(Calendar.DAY_OF_MONTH)
  }

  /**
   * Material 3 DatePicker operates in UTC midnight. Convert selected UTC calendar date
   * into the equivalent calendar date at 12:00 PM in [timeZoneId] so day/month never drifts.
   */
  fun utcDatePickerMillisToLocalMiddayMillis(
    utcPickerMillis: Long,
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Long {
    val utcCalendar =
      Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcPickerMillis
      }
    val localCalendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        set(Calendar.YEAR, utcCalendar.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCalendar.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCalendar.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return localCalendar.timeInMillis
  }

  fun localMillisToUtcDatePickerMillis(
    localEpochMillis: Long,
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Long {
    val localCalendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = localEpochMillis
      }
    val utcCalendar =
      Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(Calendar.YEAR, localCalendar.get(Calendar.YEAR))
        set(Calendar.MONTH, localCalendar.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, localCalendar.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    return utcCalendar.timeInMillis
  }

  fun dateKeyFromEpochMillis(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): String {
    val formatter =
      SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
      }
    return formatter.format(Date(epochMillis))
  }

  fun previousDateKey(
    dateKey: String,
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): String {
    val formatter =
      SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
      }
    val parsed = formatter.parse(dateKey) ?: return dateKey
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        time = parsed
        add(Calendar.DAY_OF_MONTH, -1)
      }
    return formatter.format(calendar.time)
  }

  fun startOfWeekEpochMillis(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Long {
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = startOfDayEpochMillis(epochMillis, timeZoneId)
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
      }
    return calendar.timeInMillis
  }

  fun daysInMonth(
    epochMillis: Long = nowEpochMillis(),
    timeZoneId: String = DEFAULT_TIMEZONE_ID,
  ): Int {
    val calendar =
      Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
        timeInMillis = epochMillis
      }
    return calendar.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
  }

  private const val DAY_MILLIS = 86_400_000L
}
