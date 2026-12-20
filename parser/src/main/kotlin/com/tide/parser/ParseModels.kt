package com.tide.parser

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

enum class DraftKind {
    TASK,
    EVENT,
    REMINDER,
    NOTE,
}

enum class Priority(val level: Int) {
    NONE(0),
    LOW(1),
    MEDIUM(2),
    HIGH(3),
}

enum class RepeatFrequency {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}

data class RepeatRule(
    val frequency: RepeatFrequency,
    val interval: Int = 1,
    val dayOfWeek: DayOfWeek? = null,
    val dayOfMonth: Int? = null,
    val weekdaysOnly: Boolean = false,
) {
    fun serialize(): String {
        if (frequency == RepeatFrequency.NONE) return ""
        val parts = mutableListOf(frequency.name, interval.coerceAtLeast(1).toString())
        parts.add(dayOfWeek?.name ?: "")
        parts.add(dayOfMonth?.toString() ?: "")
        parts.add(weekdaysOnly.toString())
        return parts.joinToString("|")
    }

    fun displayLabel(): String {
        if (frequency == RepeatFrequency.NONE) return "None"
        if (weekdaysOnly) return "Weekdays"
        return when (frequency) {
            RepeatFrequency.DAILY -> if (interval == 1) "Daily" else "Every $interval days"
            RepeatFrequency.WEEKLY -> when {
                dayOfWeek != null && interval == 1 ->
                    "Every ${dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}"
                dayOfWeek != null ->
                    "Every $interval weeks on ${dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}"
                interval == 1 -> "Weekly"
                else -> "Every $interval weeks"
            }
            RepeatFrequency.MONTHLY -> when {
                dayOfMonth != null && interval == 1 -> "Monthly on day $dayOfMonth"
                dayOfMonth != null -> "Every $interval months on day $dayOfMonth"
                interval == 1 -> "Monthly"
                else -> "Every $interval months"
            }
            RepeatFrequency.YEARLY -> if (interval == 1) "Yearly" else "Every $interval years"
            RepeatFrequency.NONE -> "None"
        }
    }

    companion object {
        val NONE = RepeatRule(RepeatFrequency.NONE)
        val DAILY = RepeatRule(RepeatFrequency.DAILY)
        val WEEKLY = RepeatRule(RepeatFrequency.WEEKLY)
        val MONTHLY = RepeatRule(RepeatFrequency.MONTHLY)
        val YEARLY = RepeatRule(RepeatFrequency.YEARLY)

        fun deserialize(raw: String?): RepeatRule? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|")
            val freq = runCatching { RepeatFrequency.valueOf(parts[0]) }.getOrNull() ?: return null
            if (freq == RepeatFrequency.NONE) return null
            val interval = parts.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val dow = parts.getOrNull(2)?.takeIf { it.isNotBlank() }
                ?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }
            val dom = parts.getOrNull(3)?.toIntOrNull()
            val weekdays = parts.getOrNull(4)?.toBooleanStrictOrNull() ?: false
            return RepeatRule(freq, interval, dow, dom, weekdays)
        }
    }
}

enum class ReminderOffset(val minutesBefore: Int?, val label: String) {
    NONE(null, "No reminder"),
    AT_TIME(0, "At time"),
    MIN_5(5, "5 min before"),
    MIN_10(10, "10 min before"),
    MIN_30(30, "30 min before"),
    HOUR_1(60, "1 hour before"),
    DAY_1(1440, "1 day before"),
}

data class ParserConfig(
    val morningTime: LocalTime = LocalTime.of(9, 0),
    val afternoonTime: LocalTime = LocalTime.of(15, 0),
    val eveningTime: LocalTime = LocalTime.of(18, 0),
    val nightTime: LocalTime = LocalTime.of(21, 0),
    val defaultAllDayReminderTime: LocalTime = LocalTime.of(9, 0),
    val locale: Locale = Locale.getDefault(),
    val dayFirstNumericDates: Boolean = defaultDayFirst(locale),
    val weekStart: DayOfWeek = defaultWeekStart(locale),
) {
    companion object {
        fun defaultDayFirst(locale: Locale): Boolean {
            val country = locale.country.uppercase(Locale.ROOT)
            return country !in setOf("US", "FM", "MH", "PW")
        }

        fun defaultWeekStart(locale: Locale): DayOfWeek {
            val country = locale.country.uppercase(Locale.ROOT)
            return if (country in setOf("US", "CA", "JP", "IL", "BR", "MX", "PH")) {
                DayOfWeek.SUNDAY
            } else {
                DayOfWeek.MONDAY
            }
        }
    }
}

enum class AmbiguityKind {
    AM_PM_TIME,
    SAME_DAY_WEEKDAY,
    MISSING_DATE,
    YEARLY_REPEAT_SUGGESTION,
}

sealed interface ChoiceAction {
    data class SetTime(val time: LocalTime) : ChoiceAction
    data class SetDate(val date: LocalDate) : ChoiceAction
    data object KeepNoDate : ChoiceAction
    data object OpenDatePicker : ChoiceAction
    data class SetRepeat(val repeat: RepeatRule?) : ChoiceAction
}

data class ClarificationChoice(
    val label: String,
    val action: ChoiceAction,
)

data class AmbiguityPrompt(
    val kind: AmbiguityKind,
    val question: String,
    val choices: List<ClarificationChoice>,
)

data class ParsedDraft(
    val kind: DraftKind,
    val title: String,
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val isAllDay: Boolean = true,
    val repeat: RepeatRule? = null,
    val priority: Priority = Priority.NONE,
    val reminderOffset: ReminderOffset = ReminderOffset.NONE,
    val rawInput: String = "",
    val timeLabel: String? = null,
    val resolvedDateHint: String? = null,
) {
    fun previewChips(today: LocalDate, use24Hour: Boolean = false): List<String> {
        val chips = mutableListOf<String>()
        chips.add(
            when (kind) {
                DraftKind.TASK -> "Task"
                DraftKind.EVENT -> "Event"
                DraftKind.REMINDER -> "Reminder"
                DraftKind.NOTE -> "Note"
            }
        )
        if (date != null) {
            chips.add(
                when (date) {
                    today -> "Today"
                    today.plusDays(1) -> "Tomorrow"
                    today.plusDays(2) -> "${date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}"
                    else -> "${date.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${date.dayOfMonth}"
                }
            )
        }
        if (!isAllDay && time != null) {
            chips.add(timeLabel ?: formatSimpleTime(time, use24Hour))
        }
        if (repeat != null && repeat.frequency != RepeatFrequency.NONE) {
            chips.add(repeat.displayLabel())
        }
        if (priority != Priority.NONE) {
            chips.add(
                when (priority) {
                    Priority.HIGH -> "High"
                    Priority.MEDIUM -> "Medium"
                    Priority.LOW -> "Low"
                    Priority.NONE -> ""
                }
            )
        }
        return chips.filter { it.isNotBlank() }
    }

    private fun formatSimpleTime(t: LocalTime, use24Hour: Boolean): String {
        if (use24Hour) return "%02d:%02d".format(Locale.ROOT, t.hour, t.minute)
        val h = when {
            t.hour == 0 -> 12
            t.hour > 12 -> t.hour - 12
            else -> t.hour
        }
        val ampm = if (t.hour < 12) "AM" else "PM"
        return if (t.minute == 0) "$h $ampm" else "%d:%02d %s".format(Locale.ROOT, h, t.minute, ampm)
    }
}

data class ParseResult(
    val draft: ParsedDraft,
    val ambiguity: AmbiguityPrompt? = null,
    val isEmpty: Boolean = false,
) {
    val isReadyToCommit: Boolean get() = !isEmpty && draft.title.isNotBlank()
}
