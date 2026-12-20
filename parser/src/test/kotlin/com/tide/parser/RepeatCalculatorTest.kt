package com.tide.parser

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class RepeatCalculatorTest {

    @Test fun daily_simple() {
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 19), RepeatRule.DAILY))
            .isEqualTo(LocalDate.of(2026, 12, 20))
    }

    @Test fun daily_interval3() {
        assertThat(
            RepeatCalculator.nextOccurrenceDate(
                LocalDate.of(2026, 12, 30),
                RepeatRule(RepeatFrequency.DAILY, interval = 3),
            )
        ).isEqualTo(LocalDate.of(2027, 1, 2))
    }

    @Test fun weekdays_skipsWeekendFromFriday() {
        val rule = RepeatRule(RepeatFrequency.DAILY, weekdaysOnly = true)
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 18), rule))
            .isEqualTo(LocalDate.of(2026, 12, 21))
    }

    @Test fun weekdays_fromSaturdayGoesToMonday() {
        val rule = RepeatRule(RepeatFrequency.DAILY, weekdaysOnly = true)
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 19), rule))
            .isEqualTo(LocalDate.of(2026, 12, 21))
    }

    @Test fun weekly_sameDaySteps7() {
        val rule = RepeatRule(RepeatFrequency.WEEKLY, interval = 1, dayOfWeek = DayOfWeek.MONDAY)
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 21), rule))
            .isEqualTo(LocalDate.of(2026, 12, 28))
    }

    @Test fun weekly_interval2Steps14() {
        val rule = RepeatRule(RepeatFrequency.WEEKLY, interval = 2)
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 19), rule))
            .isEqualTo(LocalDate.of(2027, 1, 2))
    }

    @Test fun monthly_jan31ToFeb28NonLeap() {
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 1, 31), RepeatRule.MONTHLY, 31))
            .isEqualTo(LocalDate.of(2026, 2, 28))
    }

    @Test fun monthly_feb28RestoresToMar31WhenAnchored() {
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 2, 28), RepeatRule.MONTHLY, 31))
            .isEqualTo(LocalDate.of(2026, 3, 31))
    }

    @Test fun monthly_jan31ToFeb29LeapYear() {
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2028, 1, 31), RepeatRule.MONTHLY, 31))
            .isEqualTo(LocalDate.of(2028, 2, 29))
    }

    @Test fun monthly_apr30FromMar31() {
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 3, 31), RepeatRule.MONTHLY, 31))
            .isEqualTo(LocalDate.of(2026, 4, 30))
    }

    @Test fun monthly_customDayOfMonth5() {
        val rule = RepeatRule(RepeatFrequency.MONTHLY, interval = 1, dayOfMonth = 5)
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 5), rule))
            .isEqualTo(LocalDate.of(2027, 1, 5))
    }

    @Test fun yearly_leapDayToNonLeapClampsToFeb28() {
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2028, 2, 29), RepeatRule.YEARLY))
            .isEqualTo(LocalDate.of(2029, 2, 28))
    }

    @Test fun yearly_regularDate() {
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 25), RepeatRule.YEARLY))
            .isEqualTo(LocalDate.of(2027, 12, 25))
    }

    @Test fun none_returnsNull() {
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 19), RepeatRule.NONE))
            .isNull()
        assertThat(RepeatCalculator.nextOccurrenceDate(LocalDate.of(2026, 12, 19), null))
            .isNull()
    }

    @Test fun dst_springForwardPreservesWallClockTime() {
        val ny = ZoneId.of("America/New_York")
        // 2026-03-08 is DST spring forward (2 AM -> 3 AM)
        val millis = RepeatCalculator.nextTriggerEpochMillis(
            date = LocalDate.of(2026, 3, 8),
            time = LocalTime.of(9, 0),
            zoneId = ny,
        )
        val zdt = java.time.Instant.ofEpochMilli(millis).atZone(ny)
        assertThat(zdt.toLocalTime()).isEqualTo(LocalTime.of(9, 0))
        assertThat(zdt.offset.totalSeconds).isEqualTo(-4 * 3600) // EDT UTC-4
    }

    @Test fun dst_fallBackPreservesWallClockTime() {
        val ny = ZoneId.of("America/New_York")
        // 2026-11-01 is DST fall back
        val millis = RepeatCalculator.nextTriggerEpochMillis(
            date = LocalDate.of(2026, 11, 1),
            time = LocalTime.of(9, 0),
            zoneId = ny,
        )
        val zdt = java.time.Instant.ofEpochMilli(millis).atZone(ny)
        assertThat(zdt.toLocalTime()).isEqualTo(LocalTime.of(9, 0))
        assertThat(zdt.offset.totalSeconds).isEqualTo(-5 * 3600) // EST UTC-5
    }

    @Test fun triggerOffset_subtractsMinutesBefore() {
        val utc = ZoneId.of("UTC")
        val millis = RepeatCalculator.nextTriggerEpochMillis(
            date = LocalDate.of(2026, 12, 19),
            time = LocalTime.of(16, 0),
            zoneId = utc,
            minutesBefore = 30,
        )
        val zdt = java.time.Instant.ofEpochMilli(millis).atZone(utc)
        assertThat(zdt.toLocalTime()).isEqualTo(LocalTime.of(15, 30))
    }
}
