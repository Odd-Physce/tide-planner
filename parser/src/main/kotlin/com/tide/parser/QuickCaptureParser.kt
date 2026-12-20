package com.tide.parser

import java.time.Clock
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Deterministic, offline, rule-based natural-language quick capture parser.
 * Zero Android dependencies. Uses an injectable [Clock] for deterministic testing.
 */
class QuickCaptureParser(
    private val clock: Clock = Clock.systemDefaultZone(),
    private val config: ParserConfig = ParserConfig(),
) {
    private data class Span(val start: Int, val end: Int)

    private val monthMap = mapOf(
        "jan" to Month.JANUARY, "january" to Month.JANUARY,
        "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
        "mar" to Month.MARCH, "march" to Month.MARCH,
        "apr" to Month.APRIL, "april" to Month.APRIL,
        "may" to Month.MAY,
        "jun" to Month.JUNE, "june" to Month.JUNE,
        "jul" to Month.JULY, "july" to Month.JULY,
        "aug" to Month.AUGUST, "august" to Month.AUGUST,
        "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
        "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
        "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
        "dec" to Month.DECEMBER, "december" to Month.DECEMBER,
    )

    private val weekdayMap = mapOf(
        "mon" to DayOfWeek.MONDAY, "monday" to DayOfWeek.MONDAY,
        "tue" to DayOfWeek.TUESDAY, "tues" to DayOfWeek.TUESDAY, "tuesday" to DayOfWeek.TUESDAY,
        "wed" to DayOfWeek.WEDNESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
        "thu" to DayOfWeek.THURSDAY, "thur" to DayOfWeek.THURSDAY, "thurs" to DayOfWeek.THURSDAY, "thursday" to DayOfWeek.THURSDAY,
        "fri" to DayOfWeek.FRIDAY, "friday" to DayOfWeek.FRIDAY,
        "sat" to DayOfWeek.SATURDAY, "saturday" to DayOfWeek.SATURDAY,
        "sun" to DayOfWeek.SUNDAY, "sunday" to DayOfWeek.SUNDAY,
    )

    private val monthNamesPattern = monthMap.keys.sortedByDescending { it.length }.joinToString("|")
    private val weekdayPattern = weekdayMap.keys.sortedByDescending { it.length }.joinToString("|")

    fun parse(rawInput: String): ParseResult {
        val original = rawInput.trim()
        if (original.isEmpty()) {
            return ParseResult(
                draft = ParsedDraft(kind = DraftKind.TASK, title = "", rawInput = rawInput),
                ambiguity = null,
                isEmpty = true,
            )
        }

        // Guard against excessively long input while keeping prefix intact
        val text = if (original.length > 500) original.substring(0, 500).trim() else original
        val today = LocalDate.now(clock)
        val removed = mutableListOf<Span>()

        // 1. Check explicit Note / Idea prefix
        val notePrefixRegex = Regex("""^(?i)(note|idea)\s*[:\-]\s*""")
        val noteMatch = notePrefixRegex.find(text)
        if (noteMatch != null) {
            val cleanedTitle = text.substring(noteMatch.range.last + 1).trim()
            return ParseResult(
                draft = ParsedDraft(
                    kind = DraftKind.NOTE,
                    title = cleanedTitle.ifEmpty { text },
                    rawInput = rawInput,
                ),
                ambiguity = null,
                isEmpty = cleanedTitle.isEmpty(),
            )
        }

        var kind = DraftKind.TASK
        var reminderOffset = ReminderOffset.NONE
        var priority = Priority.NONE
        var parsedDate: LocalDate? = null
        var parsedTime: LocalTime? = null
        var timeLabel: String? = null
        var ambiguousHour: Int? = null
        var repeatRule: RepeatRule? = null
        var sameDayWeekdayAmbiguity: DayOfWeek? = null
        var suggestYearlyRepeat = false
        var dateHint: String? = null

        // 2. Intent detection: "remind me to..." / "reminder to..."
        val remindRegex = Regex("""(?i)\b(?:remind\s+me(?:\s+to|\s+about)?|reminder(?:\s+to|\s+for|\s*:)?)\s+""")
        remindRegex.find(text)?.let { m ->
            if (m.range.first == 0 || text.substring(0, m.range.first).isBlank()) {
                kind = DraftKind.REMINDER
                reminderOffset = ReminderOffset.AT_TIME
                removed += Span(m.range.first, m.range.last + 1)
            }
        }

        // 3. Priority detection
        val highBangRegex = Regex("""(?:^|\s)(!!+)(?=\s|$|[.,!?])""")
        highBangRegex.find(text)?.let { m ->
            priority = Priority.HIGH
            val g = m.groups[1]!!
            removed += Span(g.range.first, g.range.last + 1)
        }
        val priorityWordRegex = Regex("""(?i)\b(high\s+priority|urgent|asap|important|critical)\b""")
        priorityWordRegex.find(text)?.let { m ->
            priority = Priority.HIGH
            removed += Span(m.range.first, m.range.last + 1)
        }
        if (priority == Priority.NONE) {
            Regex("""(?i)\b(medium\s+priority|med\s+priority)\b""").find(text)?.let { m ->
                priority = Priority.MEDIUM
                removed += Span(m.range.first, m.range.last + 1)
            }
            Regex("""(?i)\b(low\s+priority|!low|whenever)\b""").find(text)?.let { m ->
                if (!m.value.equals("whenever", ignoreCase = true)) {
                    priority = Priority.LOW
                    removed += Span(m.range.first, m.range.last + 1)
                }
            }
        }

        // 4. Recurring rules
        val repeatResult = extractRepeat(text, today, removed)
        if (repeatResult != null) {
            repeatRule = repeatResult.first
            parsedDate = repeatResult.second
        }

        // 5. Explicit & relative dates (if not already resolved by repeat with specific anchor)
        val dateResult = extractDate(text, today, removed, existingDate = parsedDate)
        if (dateResult.date != null && parsedDate == null) {
            parsedDate = dateResult.date
            dateHint = dateResult.hint
        } else if (dateResult.date != null && repeatRule != null && dateResult.explicitOverride) {
            parsedDate = dateResult.date
        }
        if (dateResult.sameDayWeekday != null) {
            sameDayWeekdayAmbiguity = dateResult.sameDayWeekday
        }

        // 6. Time extraction
        val timeResult = extractTime(text, removed, today, parsedDate)
        if (timeResult.time != null) {
            parsedTime = timeResult.time
            timeLabel = timeResult.label
            if (timeResult.impliedDate != null && parsedDate == null) {
                parsedDate = timeResult.impliedDate
            }
        } else if (timeResult.ambiguousHour != null) {
            ambiguousHour = timeResult.ambiguousHour
        }

        // 7. Event keyword detection (birthday, anniversary, meeting, appointment)
        val isBirthdayOrAnniversary = Regex("""(?i)\b(birthday|bday|anniversary)\b""").containsMatchIn(text)
        val isEventWord = Regex("""(?i)\b(meeting|appointment|appt|interview|flight|concert|dinner\s+with)\b""").containsMatchIn(text)

        if (kind == DraftKind.TASK && parsedDate != null && (isBirthdayOrAnniversary || isEventWord)) {
            kind = DraftKind.EVENT
        } else if (kind == DraftKind.REMINDER && parsedDate != null && isEventWord) {
            // "Remind me to attend the meeting at 4 PM on Sunday" -> Reminder (with reminder at time)
            kind = DraftKind.REMINDER
            reminderOffset = ReminderOffset.AT_TIME
        }

        if (isBirthdayOrAnniversary && parsedDate != null) {
            if (parsedTime == null) {
                // Birthdays/anniversaries default to all-day
                parsedTime = null
            }
            if (repeatRule == null) {
                suggestYearlyRepeat = true
            }
        }

        // If reminder has a time/date and no offset yet, set AT_TIME
        if (kind == DraftKind.REMINDER && reminderOffset == ReminderOffset.NONE) {
            reminderOffset = ReminderOffset.AT_TIME
        }
        // If user says "remind me" with no explicit time on a date, default reminder to AT_TIME on all-day default time
        if (kind == DraftKind.EVENT && parsedTime != null && reminderOffset == ReminderOffset.NONE) {
            reminderOffset = ReminderOffset.MIN_10
        }

        // 8. Clean up title without inventing words
        val cleanedTitle = buildCleanTitle(text, removed)
        val finalTitle = cleanedTitle.ifBlank { original }

        val draft = ParsedDraft(
            kind = kind,
            title = finalTitle,
            date = parsedDate,
            time = parsedTime,
            isAllDay = parsedTime == null,
            repeat = repeatRule,
            priority = priority,
            reminderOffset = reminderOffset,
            rawInput = rawInput,
            timeLabel = timeLabel,
            resolvedDateHint = dateHint,
        )

        // 9. Determine single highest-priority ambiguity prompt
        val ambiguity = when {
            ambiguousHour != null -> buildAmPmAmbiguity(ambiguousHour)
            sameDayWeekdayAmbiguity != null -> buildSameDayWeekdayAmbiguity(sameDayWeekdayAmbiguity, today)
            suggestYearlyRepeat -> AmbiguityPrompt(
                kind = AmbiguityKind.YEARLY_REPEAT_SUGGESTION,
                question = "Repeat this every year?",
                choices = listOf(
                    ClarificationChoice("Repeat yearly", ChoiceAction.SetRepeat(RepeatRule.YEARLY)),
                    ClarificationChoice("Just once", ChoiceAction.SetRepeat(null)),
                ),
            )
            parsedDate == null && repeatRule == null && kind != DraftKind.NOTE -> AmbiguityPrompt(
                kind = AmbiguityKind.MISSING_DATE,
                question = "Add a date for this ${if (kind == DraftKind.REMINDER) "reminder" else "task"}?",
                choices = listOf(
                    ClarificationChoice("Add without a date", ChoiceAction.KeepNoDate),
                    ClarificationChoice("Today", ChoiceAction.SetDate(today)),
                    ClarificationChoice("Tomorrow", ChoiceAction.SetDate(today.plusDays(1))),
                    ClarificationChoice("Pick a date", ChoiceAction.OpenDatePicker),
                ),
            )
            else -> null
        }

        return ParseResult(
            draft = draft,
            ambiguity = ambiguity,
            isEmpty = false,
        )
    }

    fun applyChoice(current: ParsedDraft, choice: ClarificationChoice): ParsedDraft {
        return when (val action = choice.action) {
            is ChoiceAction.SetTime -> current.copy(
                time = action.time,
                isAllDay = false,
                timeLabel = null,
                reminderOffset = if (current.kind == DraftKind.REMINDER) ReminderOffset.AT_TIME else current.reminderOffset,
            )
            is ChoiceAction.SetDate -> current.copy(date = action.date)
            is ChoiceAction.KeepNoDate -> current.copy(date = null)
            is ChoiceAction.OpenDatePicker -> current
            is ChoiceAction.SetRepeat -> current.copy(repeat = action.repeat)
        }
    }

    /**
     * Parses potentially multi-item input separated by commas or semicolons
     * (e.g. "buy milk, call mom tomorrow"). Avoids splitting explicit dates like
     * "March 10, 2028" or note prefixes ("note: a, b, c").
     */
    fun parseMultiple(rawInput: String): List<ParseResult> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (Regex("""^(?i)(note|idea)\s*[:\-]""").containsMatchIn(trimmed)) {
            return listOf(parse(trimmed))
        }
        // Protect month-day-year comma patterns (e.g. "March 10, 2028")
        val protected = trimmed.replace(
            Regex("""(?i)\b($monthNamesPattern)\.?\s+(\d{1,2})(?:st|nd|rd|th)?,\s*(\d{4})\b""")
        ) { m -> m.value.replace(",", "\u0000") }

        val segments = protected
            .split(Regex("""\s*[;,]\s*"""))
            .map { it.replace("\u0000", ",").trim() }
            .filter { it.isNotEmpty() }

        if (segments.size <= 1) {
            return listOf(parse(trimmed))
        }

        // Parse each segment; if the last segment carries a date/time and earlier ones
        // have none, propagate that shared date cleanly (e.g. "buy milk, call mom tomorrow").
        val results = segments.map { parse(it) }
        val sharedDate = results.lastOrNull()?.draft?.date
        return results.mapIndexed { idx, res ->
            if (idx < results.lastIndex && res.draft.date == null && sharedDate != null && res.draft.kind != DraftKind.NOTE) {
                val updatedDraft = res.draft.copy(date = sharedDate)
                res.copy(
                    draft = updatedDraft,
                    ambiguity = if (res.ambiguity?.kind == AmbiguityKind.MISSING_DATE) null else res.ambiguity,
                )
            } else {
                res
            }
        }
    }

    private fun buildAmPmAmbiguity(hour12: Int): AmbiguityPrompt {
        val amHour = if (hour12 == 12) 0 else hour12
        val pmHour = if (hour12 == 12) 12 else hour12 + 12
        return AmbiguityPrompt(
            kind = AmbiguityKind.AM_PM_TIME,
            question = "Did you mean AM or PM?",
            choices = listOf(
                ClarificationChoice("$hour12 AM", ChoiceAction.SetTime(LocalTime.of(amHour, 0))),
                ClarificationChoice("$hour12 PM", ChoiceAction.SetTime(LocalTime.of(pmHour, 0))),
            ),
        )
    }

    private fun buildSameDayWeekdayAmbiguity(day: DayOfWeek, today: LocalDate): AmbiguityPrompt {
        val name = day.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }
        return AmbiguityPrompt(
            kind = AmbiguityKind.SAME_DAY_WEEKDAY,
            question = "Today is $name. Which one?",
            choices = listOf(
                ClarificationChoice("Today", ChoiceAction.SetDate(today)),
                ClarificationChoice("Next $name", ChoiceAction.SetDate(today.plusWeeks(1))),
            ),
        )
    }

    private fun extractRepeat(
        text: String,
        today: LocalDate,
        removed: MutableList<Span>,
    ): Pair<RepeatRule, LocalDate>? {
        // "every 2 weeks", "every 3 days", "every 2 months", "every 2 years"
        Regex("""(?i)\bevery\s+(\d+)\s+(day|days|week|weeks|month|months|year|years)\b""").find(text)?.let { m ->
            val n = m.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
            val unit = m.groupValues[2].lowercase(Locale.ROOT)
            val rule = when {
                unit.startsWith("day") -> RepeatRule(RepeatFrequency.DAILY, interval = n)
                unit.startsWith("week") -> RepeatRule(RepeatFrequency.WEEKLY, interval = n)
                unit.startsWith("month") -> RepeatRule(RepeatFrequency.MONTHLY, interval = n)
                else -> RepeatRule(RepeatFrequency.YEARLY, interval = n)
            }
            removed += Span(m.range.first, m.range.last + 1)
            return rule to today
        }

        // "monthly on the 5th" / "every month on the 15th"
        Regex("""(?i)\b(?:monthly|every\s+month)\s+on\s+(?:the\s+)?(\d{1,2})(?:st|nd|rd|th)?\b""").find(text)?.let { m ->
            val dom = m.groupValues[1].toIntOrNull()?.coerceIn(1, 31) ?: today.dayOfMonth
            val ym = YearMonth.from(today)
            val candidate = ym.atDay(dom.coerceAtMost(ym.lengthOfMonth()))
            val startDate = if (!candidate.isBefore(today)) candidate else {
                val nextYm = ym.plusMonths(1)
                nextYm.atDay(dom.coerceAtMost(nextYm.lengthOfMonth()))
            }
            removed += Span(m.range.first, m.range.last + 1)
            return RepeatRule(RepeatFrequency.MONTHLY, interval = 1, dayOfMonth = dom) to startDate
        }

        // "every weekday" / "weekdays"
        Regex("""(?i)\b(?:every\s+weekday|on\s+weekdays|weekdays)\b""").find(text)?.let { m ->
            var d = today
            while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) d = d.plusDays(1)
            removed += Span(m.range.first, m.range.last + 1)
            return RepeatRule(RepeatFrequency.DAILY, weekdaysOnly = true) to d
        }

        // "every Monday", "every Fri"
        Regex("""(?i)\bevery\s+($weekdayPattern)\b""").find(text)?.let { m ->
            val dow = weekdayMap[m.groupValues[1].lowercase(Locale.ROOT)]!!
            val next = if (today.dayOfWeek == dow) today else today.with(TemporalAdjusters.next(dow))
            removed += Span(m.range.first, m.range.last + 1)
            return RepeatRule(RepeatFrequency.WEEKLY, interval = 1, dayOfWeek = dow) to next
        }

        // "daily" / "every day"
        Regex("""(?i)\b(daily|every\s+day)\b""").find(text)?.let { m ->
            removed += Span(m.range.first, m.range.last + 1)
            return RepeatRule.DAILY to today
        }

        // "weekly" / "every week"
        Regex("""(?i)\b(weekly|every\s+week)\b""").find(text)?.let { m ->
            removed += Span(m.range.first, m.range.last + 1)
            return RepeatRule.WEEKLY to today
        }

        // "monthly" / "every month"
        Regex("""(?i)\b(monthly|every\s+month)\b""").find(text)?.let { m ->
            removed += Span(m.range.first, m.range.last + 1)
            return RepeatRule.MONTHLY to today
        }

        // "yearly" / "annually" / "every year"
        Regex("""(?i)\b(yearly|annually|every\s+year)\b""").find(text)?.let { m ->
            removed += Span(m.range.first, m.range.last + 1)
            return RepeatRule.YEARLY to today
        }

        return null
    }

    private data class DateExtraction(
        val date: LocalDate? = null,
        val sameDayWeekday: DayOfWeek? = null,
        val hint: String? = null,
        val explicitOverride: Boolean = false,
    )

    private fun extractDate(
        text: String,
        today: LocalDate,
        removed: MutableList<Span>,
        existingDate: LocalDate?,
    ): DateExtraction {
        // 1. ISO date yyyy-MM-dd
        Regex("""\b(\d{4})-(\d{1,2})-(\d{1,2})\b""").find(text)?.let { m ->
            val y = m.groupValues[1].toIntOrNull()
            val mo = m.groupValues[2].toIntOrNull()
            val d = m.groupValues[3].toIntOrNull()
            if (y != null && mo != null && d != null) {
                safeDate(y, mo, d)?.let { dt ->
                    removed += Span(m.range.first, m.range.last + 1)
                    return DateExtraction(date = dt, explicitOverride = true)
                }
            }
        }

        // 2. Explicit month name + day: "December 25", "Dec 25th", "on December 25, 2027"
        Regex("""(?i)(?:\b(?:on|by|for)\s+)?\b($monthNamesPattern)\.?\s+(\d{1,2})(?:st|nd|rd|th)?(?:,?\s+(\d{4}))?\b""")
            .find(text)?.let { m ->
                if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                    val month = monthMap[m.groupValues[1].lowercase(Locale.ROOT)]!!
                    val day = m.groupValues[2].toInt()
                    val explicitYear = m.groupValues[3].takeIf { it.isNotBlank() }?.toIntOrNull()
                    resolveMonthDay(month, day, explicitYear, today)?.let { dt ->
                        removed += Span(m.range.first, m.range.last + 1)
                        return DateExtraction(date = dt, explicitOverride = true)
                    }
                }
            }

        // 3. Explicit day + month name: "25 Dec", "25th of December 2027"
        Regex("""(?i)(?:\b(?:on|by|for)\s+)?\b(\d{1,2})(?:st|nd|rd|th)?\s+(?:of\s+)?($monthNamesPattern)\.?(?:,?\s+(\d{4}))?\b""")
            .find(text)?.let { m ->
                if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                    val day = m.groupValues[1].toInt()
                    val month = monthMap[m.groupValues[2].lowercase(Locale.ROOT)]!!
                    val explicitYear = m.groupValues[3].takeIf { it.isNotBlank() }?.toIntOrNull()
                    resolveMonthDay(month, day, explicitYear, today)?.let { dt ->
                        removed += Span(m.range.first, m.range.last + 1)
                        return DateExtraction(date = dt, explicitOverride = true)
                    }
                }
            }

        // 4. Numeric slash date: "25/12", "12/25", "25/12/2027" (resolved by locale)
        Regex("""(?i)(?:\b(?:on|by|for)\s+)?\b(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                val a = m.groupValues[1].toInt()
                val b = m.groupValues[2].toInt()
                val rawYear = m.groupValues[3].takeIf { it.isNotBlank() }?.toIntOrNull()
                val explicitYear = rawYear?.let { if (it < 100) 2000 + it else it }
                val (day, monthNum) = when {
                    a > 12 && b in 1..12 -> a to b
                    b > 12 && a in 1..12 -> b to a
                    config.dayFirstNumericDates -> a to b
                    else -> b to a
                }
                if (monthNum in 1..12) {
                    resolveMonthDay(Month.of(monthNum), day, explicitYear, today)?.let { dt ->
                        removed += Span(m.range.first, m.range.last + 1)
                        return DateExtraction(date = dt, explicitOverride = true)
                    }
                }
            }
        }

        // 5. "day after tomorrow"
        Regex("""(?i)\b(?:the\s+)?day\s+after\s+tomorrow\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                removed += Span(m.range.first, m.range.last + 1)
                return DateExtraction(date = today.plusDays(2))
            }
        }

        // 6. "in N days / weeks / months"
        Regex("""(?i)\bin\s+(\d+|a|an|one|two|three|four|five|six|seven)\s+(day|days|week|weeks|month|months)\b""")
            .find(text)?.let { m ->
                if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                    val count = wordToNumber(m.groupValues[1]) ?: 1
                    val unit = m.groupValues[2].lowercase(Locale.ROOT)
                    val target = when {
                        unit.startsWith("day") -> today.plusDays(count.toLong())
                        unit.startsWith("week") -> today.plusWeeks(count.toLong())
                        else -> today.plusMonths(count.toLong())
                    }
                    removed += Span(m.range.first, m.range.last + 1)
                    return DateExtraction(date = target)
                }
            }

        // 7. "end of the month" / "end of month" / "eom"
        Regex("""(?i)\b(?:at\s+the\s+|by\s+the\s+)?end\s+of\s+(?:the\s+)?month\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                val eom = YearMonth.from(today).atEndOfMonth()
                removed += Span(m.range.first, m.range.last + 1)
                return DateExtraction(date = eom)
            }
        }

        // 8. "next week" / "next month"
        Regex("""(?i)\bnext\s+week\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                removed += Span(m.range.first, m.range.last + 1)
                val target = today.with(TemporalAdjusters.next(config.weekStart))
                return DateExtraction(date = target)
            }
        }
        Regex("""(?i)\bnext\s+month\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                removed += Span(m.range.first, m.range.last + 1)
                return DateExtraction(date = today.plusMonths(1).withDayOfMonth(1))
            }
        }

        // 9. "tomorrow"
        Regex("""(?i)\b(?:on\s+|by\s+|for\s+)?tomorrow\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                removed += Span(m.range.first, m.range.last + 1)
                return DateExtraction(date = today.plusDays(1))
            }
        }

        // 10. "today"
        Regex("""(?i)\b(?:on\s+|by\s+|for\s+)?today\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                removed += Span(m.range.first, m.range.last + 1)
                return DateExtraction(date = today)
            }
        }

        // 11. "next <weekday>"
        Regex("""(?i)\b(?:on\s+|by\s+)?next\s+($weekdayPattern)\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                val dow = weekdayMap[m.groupValues[1].lowercase(Locale.ROOT)]!!
                val nextOccurrence = today.with(TemporalAdjusters.next(dow))
                // If within the current week (before end of week) and user says "next Friday",
                // step to the following week if it's less than 3 days away.
                val target = if (nextOccurrence.isBefore(today.plusDays(7)) && today.dayOfWeek != dow) {
                    val daysUntil = java.time.temporal.ChronoUnit.DAYS.between(today, nextOccurrence)
                    if (daysUntil <= 6 && dow.value > today.dayOfWeek.value) nextOccurrence.plusWeeks(1) else nextOccurrence
                } else {
                    nextOccurrence
                }
                removed += Span(m.range.first, m.range.last + 1)
                return DateExtraction(date = target, hint = "next")
            }
        }

        // 12. "this <weekday>"
        Regex("""(?i)\b(?:on\s+|by\s+)?this\s+($weekdayPattern)\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                val dow = weekdayMap[m.groupValues[1].lowercase(Locale.ROOT)]!!
                val target = if (today.dayOfWeek == dow) today else today.with(TemporalAdjusters.next(dow))
                removed += Span(m.range.first, m.range.last + 1)
                return DateExtraction(date = target, hint = "this")
            }
        }

        // 13. Bare weekday name: "Sunday", "on Sunday", "by Friday"
        Regex("""(?i)\b(?:on\s+|by\s+|for\s+)?($weekdayPattern)\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                val dow = weekdayMap[m.groupValues[1].lowercase(Locale.ROOT)]!!
                removed += Span(m.range.first, m.range.last + 1)
                return if (today.dayOfWeek == dow && existingDate == null) {
                    DateExtraction(date = today, sameDayWeekday = dow)
                } else {
                    DateExtraction(date = today.with(TemporalAdjusters.next(dow)))
                }
            }
        }

        // 14. "tonight" implies today (time handled separately)
        if (Regex("""(?i)\btonight\b""").containsMatchIn(text) && existingDate == null) {
            return DateExtraction(date = today)
        }

        return DateExtraction()
    }

    private data class TimeExtraction(
        val time: LocalTime? = null,
        val label: String? = null,
        val impliedDate: LocalDate? = null,
        val ambiguousHour: Int? = null,
    )

    private fun extractTime(
        text: String,
        removed: MutableList<Span>,
        today: LocalDate,
        existingDate: LocalDate?,
    ): TimeExtraction {
        // 1. Explicit AM/PM time: "4 PM", "4:30pm", "11:05 a.m."
        Regex("""(?i)(?:\bat\s+)?\b(\d{1,2})(?::(\d{2}))?\s*(a\.?m\.?|p\.?m\.?)\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                val rawHour = m.groupValues[1].toInt()
                val minute = m.groupValues[2].takeIf { it.isNotBlank() }?.toInt() ?: 0
                val isPm = m.groupValues[3].lowercase(Locale.ROOT).startsWith("p")
                if (rawHour in 1..12 && minute in 0..59) {
                    val hour24 = when {
                        isPm && rawHour < 12 -> rawHour + 12
                        !isPm && rawHour == 12 -> 0
                        else -> rawHour
                    }
                    removed += Span(m.range.first, m.range.last + 1)
                    return TimeExtraction(time = LocalTime.of(hour24, minute))
                }
            }
        }

        // 2. 24-hour time: "16:00", "08:30", "23:59"
        Regex("""(?i)(?:\bat\s+)?\b([01]?\d|2[0-3]):([0-5]\d)\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                val hour = m.groupValues[1].toInt()
                val minute = m.groupValues[2].toInt()
                removed += Span(m.range.first, m.range.last + 1)
                return TimeExtraction(time = LocalTime.of(hour, minute))
            }
        }

        // 3. "noon" / "midday"
        Regex("""(?i)(?:\bat\s+)?\b(noon|midday)\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                removed += Span(m.range.first, m.range.last + 1)
                return TimeExtraction(time = LocalTime.NOON, label = "Noon")
            }
        }

        // 4. "midnight"
        Regex("""(?i)(?:\bat\s+)?\bmidnight\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                removed += Span(m.range.first, m.range.last + 1)
                val implied = existingDate ?: today.plusDays(1)
                return TimeExtraction(time = LocalTime.MIDNIGHT, label = "Midnight", impliedDate = implied)
            }
        }

        // 5. "tonight"
        Regex("""(?i)\btonight\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                removed += Span(m.range.first, m.range.last + 1)
                return TimeExtraction(time = config.nightTime, label = "Night", impliedDate = today)
            }
        }

        // 6. Vague parts of day: morning, afternoon, evening, night
        Regex("""(?i)(?:\bin\s+the\s+|\bthis\s+|\bat\s+)?\b(morning|afternoon|evening|night)\b""").find(text)?.let { m ->
            if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                val part = m.groupValues[1].lowercase(Locale.ROOT)
                val time = when (part) {
                    "morning" -> config.morningTime
                    "afternoon" -> config.afternoonTime
                    "evening" -> config.eveningTime
                    else -> config.nightTime
                }
                val label = part.replaceFirstChar { it.uppercase() }
                removed += Span(m.range.first, m.range.last + 1)
                return TimeExtraction(time = time, label = label)
            }
        }

        // 7. Ambiguous bare hour: "at 4", "at 7", "at 12" (without AM/PM)
        Regex("""(?i)\bat\s+(\d{1,2})\b(?!\s*(?::|\d|am|pm|a\.m|p\.m|days?|weeks?|months?|years?|hours?|mins?|minutes?))""")
            .find(text)?.let { m ->
                if (!isOverlapping(m.range.first, m.range.last + 1, removed)) {
                    val h = m.groupValues[1].toInt()
                    if (h in 1..12) {
                        removed += Span(m.range.first, m.range.last + 1)
                        return TimeExtraction(ambiguousHour = h)
                    } else if (h in 13..23) {
                        removed += Span(m.range.first, m.range.last + 1)
                        return TimeExtraction(time = LocalTime.of(h, 0))
                    }
                }
            }

        return TimeExtraction()
    }

    private fun resolveMonthDay(
        month: Month,
        day: Int,
        explicitYear: Int?,
        today: LocalDate,
    ): LocalDate? {
        if (day !in 1..31) return null
        if (explicitYear != null) {
            return safeDate(explicitYear, month.value, day)
        }
        // Handle Feb 29 specially when current year isn't leap
        if (month == Month.FEBRUARY && day == 29) {
            var y = today.year
            val thisYearCandidate = safeDate(y, 2, 29)
            if (thisYearCandidate != null && !thisYearCandidate.isBefore(today)) return thisYearCandidate
            do {
                y++
            } while (safeDate(y, 2, 29) == null && y <= today.year + 8)
            return safeDate(y, 2, 29)
        }
        val candidate = safeDate(today.year, month.value, day) ?: return null
        return if (candidate.isBefore(today)) {
            safeDate(today.year + 1, month.value, day)
        } else {
            candidate
        }
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? =
        try {
            LocalDate.of(year, month, day)
        } catch (_: DateTimeException) {
            null
        }

    private fun wordToNumber(token: String): Int? = when (token.lowercase(Locale.ROOT)) {
        "a", "an", "one" -> 1
        "two" -> 2
        "three" -> 3
        "four" -> 4
        "five" -> 5
        "six" -> 6
        "seven" -> 7
        else -> token.toIntOrNull()
    }

    private fun isOverlapping(start: Int, end: Int, spans: List<Span>): Boolean =
        spans.any { start < it.end && end > it.start }

    private fun buildCleanTitle(text: String, removed: List<Span>): String {
        if (removed.isEmpty()) return tidyPunctuation(text)
        val merged = mergeSpans(removed)
        val sb = StringBuilder()
        var cursor = 0
        for (span in merged) {
            if (span.start > cursor) {
                sb.append(text, cursor, span.start)
                sb.append(' ')
            }
            cursor = maxOf(cursor, span.end)
        }
        if (cursor < text.length) {
            sb.append(text, cursor, text.length)
        }
        return tidyPunctuation(sb.toString())
    }

    private fun mergeSpans(spans: List<Span>): List<Span> {
        val sorted = spans.sortedBy { it.start }
        val result = mutableListOf<Span>()
        for (s in sorted) {
            if (result.isEmpty() || s.start > result.last().end) {
                result += s
            } else {
                val last = result.removeAt(result.lastIndex)
                result += Span(last.start, maxOf(last.end, s.end))
            }
        }
        return result
    }

    private fun tidyPunctuation(raw: String): String {
        var s = raw
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""\s+([.,!?;:])"""), "$1")
            .trim()

        // Strip trailing punctuation like "." or "," or "-" left behind
        s = s.trimEnd('.', ',', ';', ':', '-', ' ')
        // Strip leading dangling punctuation
        s = s.trimStart(',', ';', ':', '-', ' ')
        // Strip dangling prepositions left at the end after removing date/time phrases
        val trailingPrep = Regex("""(?i)\s+\b(on|at|by|for|to|in|from|the|this|next|every)\s*$""")
        while (trailingPrep.containsMatchIn(s)) {
            s = s.replace(trailingPrep, "").trimEnd('.', ',', ';', ':', '-', ' ')
        }
        // Strip leading "on"/"by"/"at" if a date at start was stripped
        s = s.replace(Regex("""(?i)^(and|with)\s+"""), "").trim()

        return s
    }
}
