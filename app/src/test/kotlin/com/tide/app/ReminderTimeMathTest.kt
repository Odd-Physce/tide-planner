package com.tide.app

import com.google.common.truth.Truth.assertThat
import com.tide.app.core.model.TideItem
import com.tide.app.reminders.ReminderTimeMath
import com.tide.parser.ReminderOffset
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ReminderTimeMathTest {

    @Test
    fun computeTrigger_respectsOffsetAndLocalZone() {
        val zone = ZoneId.of("Asia/Kolkata")
        val item = TideItem(
            id = 1,
            title = "Meeting",
            dueDate = LocalDate.of(2026, 12, 20),
            dueTime = LocalTime.of(16, 0),
            isAllDay = false,
            zoneId = zone.id,
            reminderOffset = ReminderOffset.MIN_30,
        )
        val millis = ReminderTimeMath.computeTriggerEpochMillis(item, LocalTime.of(9, 0), zone)!!
        val zdt = Instant.ofEpochMilli(millis).atZone(zone)
        assertThat(zdt.toLocalDate()).isEqualTo(LocalDate.of(2026, 12, 20))
        assertThat(zdt.toLocalTime()).isEqualTo(LocalTime.of(15, 30))
    }

    @Test
    fun computeTrigger_skipsCompletedDeletedOrNoOffset() {
        val base = TideItem(title = "Task", dueDate = LocalDate.of(2026, 12, 20), reminderOffset = ReminderOffset.AT_TIME)
        assertThat(ReminderTimeMath.computeTriggerEpochMillis(base.copy(completed = true), LocalTime.of(9, 0))).isNull()
        assertThat(ReminderTimeMath.computeTriggerEpochMillis(base.copy(deletedAt = 1L), LocalTime.of(9, 0))).isNull()
        assertThat(ReminderTimeMath.computeTriggerEpochMillis(base.copy(reminderOffset = ReminderOffset.NONE), LocalTime.of(9, 0))).isNull()
    }

    @Test
    fun normalizeForNow_firesImmediatelyWithinOneMinuteElseSkipsStale() {
        val now = 1_000_000L
        assertThat(ReminderTimeMath.normalizeForNow(now + 5_000L, now)).isEqualTo(now + 5_000L)
        assertThat(ReminderTimeMath.normalizeForNow(now - 30_000L, now)).isEqualTo(now + 1_000L)
        assertThat(ReminderTimeMath.normalizeForNow(now - 120_000L, now)).isNull()
    }

    @Test
    fun dstSpringForward_preservesWallClockMorning() {
        val ny = ZoneId.of("America/New_York")
        val item = TideItem(
            title = "Morning alarm",
            dueDate = LocalDate.of(2026, 3, 8), // DST spring forward
            dueTime = LocalTime.of(9, 0),
            isAllDay = false,
            zoneId = ny.id,
            reminderOffset = ReminderOffset.AT_TIME,
        )
        val millis = ReminderTimeMath.computeTriggerEpochMillis(item, LocalTime.of(9, 0), ny)!!
        val zdt = Instant.ofEpochMilli(millis).atZone(ny)
        assertThat(zdt.toLocalTime()).isEqualTo(LocalTime.of(9, 0))
    }

    @Test
    fun leapDay_allDayUsesDefaultReminderTime() {
        val utc = ZoneId.of("UTC")
        val item = TideItem(
            title = "Leap day",
            dueDate = LocalDate.of(2028, 2, 29),
            isAllDay = true,
            zoneId = utc.id,
            reminderOffset = ReminderOffset.AT_TIME,
        )
        val millis = ReminderTimeMath.computeTriggerEpochMillis(item, LocalTime.of(8, 30), utc)!!
        val zdt = Instant.ofEpochMilli(millis).atZone(utc)
        assertThat(zdt.toLocalDate()).isEqualTo(LocalDate.of(2028, 2, 29))
        assertThat(zdt.toLocalTime()).isEqualTo(LocalTime.of(8, 30))
    }

    @Test
    fun tomorrowMorning_stepsMonthEndCorrectly() {
        val utc = ZoneId.of("UTC")
        val jan31 = Instant.parse("2026-01-31T20:00:00Z").toEpochMilli()
        val millis = ReminderTimeMath.tomorrowMorningEpochMillis(LocalTime.of(9, 0), utc, jan31)
        val zdt = Instant.ofEpochMilli(millis).atZone(utc)
        assertThat(zdt.toLocalDate()).isEqualTo(LocalDate.of(2026, 2, 1))
        assertThat(zdt.toLocalTime()).isEqualTo(LocalTime.of(9, 0))
    }
}
