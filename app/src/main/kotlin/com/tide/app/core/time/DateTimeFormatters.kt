package com.tide.app.core.time

import android.content.Context
import android.text.format.DateFormat
import com.tide.app.core.model.TimeFormatPref
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

object DateTimeFormatters {

    fun use24Hour(context: Context, pref: TimeFormatPref): Boolean = when (pref) {
        TimeFormatPref.H24 -> true
        TimeFormatPref.H12 -> false
        TimeFormatPref.SYSTEM -> DateFormat.is24HourFormat(context)
    }

    fun formatHeaderDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale))

    fun formatDayName(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)

    fun formatDayShortName(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)

    fun formatDayDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("d MMM", locale))

    fun formatDayRowCompact(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("EEE d MMM", locale))

    fun formatCompactDueDate(date: LocalDate, locale: Locale = Locale.getDefault()): String {
        val country = locale.country.uppercase(Locale.ROOT)
        val pattern = if (country == "US") "M/d/yy" else "d/M/yy"
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    fun formatMonthYear(yearMonth: YearMonth, locale: Locale = Locale.getDefault()): String =
        yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

    fun formatShortDate(
        date: LocalDate,
        today: LocalDate,
        locale: Locale = Locale.getDefault(),
    ): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> {
            val pattern = if (date.year == today.year) "EEE, d MMM" else "d MMM yyyy"
            date.format(DateTimeFormatter.ofPattern(pattern, locale))
        }
    }

    fun formatTime(time: LocalTime, use24Hour: Boolean, locale: Locale = Locale.getDefault()): String {
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        return time.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    fun formatCompactTime(time: LocalTime, use24Hour: Boolean, locale: Locale = Locale.getDefault()): String {
        val pattern = when {
            use24Hour -> "HH:mm"
            time.minute == 0 -> "h a"
            else -> "h:mm a"
        }
        return time.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    fun formatRelativeEdited(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((nowMillis - epochMillis) / 60_000L).coerceAtLeast(0)
        return when {
            diffMin < 1 -> "Now"
            diffMin < 60 -> "${diffMin}m"
            diffMin < 60 * 24 -> "${diffMin / 60}h"
            diffMin < 60 * 24 * 7 -> "${diffMin / (60 * 24)}d"
            else -> {
                val date = java.time.Instant.ofEpochMilli(epochMillis)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
            }
        }
    }

    fun effectiveWeekStart(override: DayOfWeek?, locale: Locale = Locale.getDefault()): DayOfWeek =
        override ?: WeekFields.of(locale).firstDayOfWeek

    fun orderedDaysOfWeek(weekStart: DayOfWeek): List<DayOfWeek> =
        (0..6).map { weekStart.plus(it.toLong()) }

    fun shortWeekday(day: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        day.getDisplayName(TextStyle.NARROW, locale)

    fun startOfWeek(date: LocalDate, weekStart: DayOfWeek): LocalDate {
        val diff = (7 + date.dayOfWeek.value - weekStart.value) % 7
        return date.minusDays(diff.toLong())
    }

    fun weekNumber(date: LocalDate, weekStart: DayOfWeek): Int {
        val weekFields = WeekFields.of(weekStart, 4)
        return date.get(weekFields.weekOfWeekBasedYear())
    }

    fun formatWeekRange(weekStartDate: LocalDate, locale: Locale = Locale.getDefault()): String {
        val end = weekStartDate.plusDays(6)
        return if (weekStartDate.month == end.month) {
            "${weekStartDate.dayOfMonth}–${end.dayOfMonth} ${end.format(DateTimeFormatter.ofPattern("MMM", locale))}"
        } else {
            "${formatDayDate(weekStartDate, locale)} – ${formatDayDate(end, locale)}"
        }
    }
}
