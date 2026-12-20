package com.tide.app

import com.google.common.truth.Truth.assertThat
import com.tide.app.core.time.DateTimeFormatters
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class DateTimeFormattersTest {

    private val today = LocalDate.of(2026, 12, 19)

    @Test
    fun shortDate_labelsTodayTomorrowYesterday() {
        assertThat(DateTimeFormatters.formatShortDate(today, today)).isEqualTo("Today")
        assertThat(DateTimeFormatters.formatShortDate(today.plusDays(1), today)).isEqualTo("Tomorrow")
        assertThat(DateTimeFormatters.formatShortDate(today.minusDays(1), today)).isEqualTo("Yesterday")
    }

    @Test
    fun headerDate_matchesExpectedFormat() {
        assertThat(DateTimeFormatters.formatHeaderDate(today, Locale.UK))
            .isEqualTo("Saturday, 19 December")
    }

    @Test
    fun compactTime_respects12And24Hour() {
        assertThat(DateTimeFormatters.formatCompactTime(LocalTime.of(16, 0), use24Hour = true)).isEqualTo("16:00")
        assertThat(DateTimeFormatters.formatCompactTime(LocalTime.of(16, 0), use24Hour = false, Locale.US))
            .isEqualTo("4 PM")
        assertThat(DateTimeFormatters.formatCompactTime(LocalTime.of(16, 30), use24Hour = false, Locale.US))
            .isEqualTo("4:30 PM")
    }

    @Test
    fun startOfWeek_respectsWeekStartSetting() {
        // Saturday Dec 19, 2026
        assertThat(DateTimeFormatters.startOfWeek(today, DayOfWeek.MONDAY))
            .isEqualTo(LocalDate.of(2026, 12, 14))
        assertThat(DateTimeFormatters.startOfWeek(today, DayOfWeek.SUNDAY))
            .isEqualTo(LocalDate.of(2026, 12, 13))
    }

    @Test
    fun orderedDaysOfWeek_startsAtConfiguredDay() {
        assertThat(DateTimeFormatters.orderedDaysOfWeek(DayOfWeek.MONDAY).first()).isEqualTo(DayOfWeek.MONDAY)
        assertThat(DateTimeFormatters.orderedDaysOfWeek(DayOfWeek.SUNDAY).first()).isEqualTo(DayOfWeek.SUNDAY)
    }
}
