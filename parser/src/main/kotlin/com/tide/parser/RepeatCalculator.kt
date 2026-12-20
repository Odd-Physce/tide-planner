package com.tide.parser

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Pure Kotlin calculator for repeating task/event occurrences.
 * Handles month-end clamping (e.g. Jan 31 -> Feb 28/29 -> Mar 31),
 * leap days (Feb 29 -> Feb 28 in non-leap years), and DST-safe wall-clock calculations.
 */
object RepeatCalculator {

    fun nextOccurrenceDate(
        currentDate: LocalDate,
        rule: RepeatRule?,
        anchorDayOfMonth: Int? = rule?.dayOfMonth ?: currentDate.dayOfMonth,
    ): LocalDate? {
        if (rule == null || rule.frequency == RepeatFrequency.NONE) return null
        val step = rule.interval.coerceAtLeast(1)

        if (rule.weekdaysOnly) {
            var candidate = currentDate.plusDays(1)
            while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                candidate = candidate.plusDays(1)
            }
            return candidate
        }

        return when (rule.frequency) {
            RepeatFrequency.NONE -> null

            RepeatFrequency.DAILY -> currentDate.plusDays(step.toLong())

            RepeatFrequency.WEEKLY -> {
                if (rule.dayOfWeek != null && step == 1 && currentDate.dayOfWeek != rule.dayOfWeek) {
                    currentDate.with(TemporalAdjusters.next(rule.dayOfWeek))
                } else {
                    currentDate.plusWeeks(step.toLong())
                }
            }

            RepeatFrequency.MONTHLY -> {
                val targetMonth = YearMonth.from(currentDate).plusMonths(step.toLong())
                val desiredDay = (rule.dayOfMonth ?: anchorDayOfMonth ?: currentDate.dayOfMonth).coerceAtLeast(1)
                targetMonth.atDay(desiredDay.coerceAtMost(targetMonth.lengthOfMonth()))
            }

            RepeatFrequency.YEARLY -> {
                val targetYear = currentDate.year + step
                val targetMonth = YearMonth.of(targetYear, currentDate.month)
                val desiredDay = currentDate.dayOfMonth.coerceAtMost(targetMonth.lengthOfMonth())
                targetMonth.atDay(desiredDay)
            }
        }
    }

    /**
     * Computes the next trigger instant in epoch millis while preserving wall-clock
     * LocalTime across DST transitions (using ZoneId rules to resolve gaps/overlaps).
     */
    fun nextTriggerEpochMillis(
        date: LocalDate,
        time: LocalTime,
        zoneId: ZoneId,
        minutesBefore: Int = 0,
    ): Long {
        val localDateTime = LocalDateTime.of(date, time).minusMinutes(minutesBefore.toLong())
        val zoned = localDateTime.atZone(zoneId)
        return zoned.toInstant().toEpochMilli()
    }
}
