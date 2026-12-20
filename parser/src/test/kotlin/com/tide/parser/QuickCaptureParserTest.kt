package com.tide.parser

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

class QuickCaptureParserTest {

    // Fixed anchor: Saturday, 2026-12-19 10:00 AM UTC
    private val zone = ZoneId.of("UTC")
    private val baseDate = LocalDate.of(2026, 12, 19) // Saturday
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-19T10:00:00Z"), zone)

    private fun parser(
        clock: Clock = fixedClock,
        dayFirst: Boolean = true,
        config: ParserConfig = ParserConfig(
            locale = if (dayFirst) Locale.UK else Locale.US,
            dayFirstNumericDates = dayFirst,
        ),
    ) = QuickCaptureParser(clock = clock, config = config)

    // --- 1. Prompt canonical examples ---
    @Test fun canonical_01_remindMeMeetingAt4PmSunday() {
        val r = parser().parse("Remind me to attend the meeting at 4 PM on Sunday.")
        assertThat(r.draft.kind).isEqualTo(DraftKind.REMINDER)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 20))
        assertThat(r.draft.time).isEqualTo(LocalTime.of(16, 0))
        assertThat(r.draft.isAllDay).isFalse()
        assertThat(r.draft.reminderOffset).isEqualTo(ReminderOffset.AT_TIME)
        assertThat(r.draft.title).isEqualTo("attend the meeting")
        assertThat(r.ambiguity).isNull()
    }

    @Test fun canonical_02_buyGroceriesTomorrowEvening() {
        val r = parser().parse("Buy groceries tomorrow evening.")
        assertThat(r.draft.kind).isEqualTo(DraftKind.TASK)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 20))
        assertThat(r.draft.time).isEqualTo(LocalTime.of(18, 0))
        assertThat(r.draft.title).isEqualTo("Buy groceries")
        assertThat(r.draft.previewChips(baseDate)).containsExactly("Task", "Tomorrow", "Evening").inOrder()
    }

    @Test fun canonical_03_momsBirthdayDec25() {
        val r = parser().parse("Mom's birthday on December 25.")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
        assertThat(r.draft.isAllDay).isTrue()
        assertThat(r.draft.title).isEqualTo("Mom's birthday")
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.YEARLY_REPEAT_SUGGESTION)
    }

    @Test fun canonical_04_finishAssignmentByFriday() {
        val r = parser().parse("Finish my assignment by Friday.")
        assertThat(r.draft.kind).isEqualTo(DraftKind.TASK)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
        assertThat(r.draft.isAllDay).isTrue()
        assertThat(r.draft.title).isEqualTo("Finish my assignment")
    }

    // --- 2. Intent detection ---
    @Test fun intent_01_notePrefixColon() {
        val r = parser().parse("note: Calm morning thoughts")
        assertThat(r.draft.kind).isEqualTo(DraftKind.NOTE)
        assertThat(r.draft.title).isEqualTo("Calm morning thoughts")
        assertThat(r.ambiguity).isNull()
    }

    @Test fun intent_02_notePrefixUppercase() {
        val r = parser().parse("NOTE: Book recommendations")
        assertThat(r.draft.kind).isEqualTo(DraftKind.NOTE)
        assertThat(r.draft.title).isEqualTo("Book recommendations")
    }

    @Test fun intent_03_ideaPrefixColon() {
        val r = parser().parse("idea: Build a wooden bookshelf")
        assertThat(r.draft.kind).isEqualTo(DraftKind.NOTE)
        assertThat(r.draft.title).isEqualTo("Build a wooden bookshelf")
    }

    @Test fun intent_04_ideaPrefixDash() {
        val r = parser().parse("Idea - Try sourdough starter")
        assertThat(r.draft.kind).isEqualTo(DraftKind.NOTE)
        assertThat(r.draft.title).isEqualTo("Try sourdough starter")
    }

    @Test fun intent_05_notePrefixEmptyBody() {
        val r = parser().parse("note:   ")
        assertThat(r.isEmpty).isTrue()
    }

    @Test fun intent_06_remindMeTo() {
        val r = parser().parse("remind me to drink water at 3 PM")
        assertThat(r.draft.kind).isEqualTo(DraftKind.REMINDER)
        assertThat(r.draft.reminderOffset).isEqualTo(ReminderOffset.AT_TIME)
    }

    @Test fun intent_07_remindMeAbout() {
        val r = parser().parse("Remind me about dentist tomorrow at 9 AM")
        assertThat(r.draft.kind).isEqualTo(DraftKind.REMINDER)
        assertThat(r.draft.title).isEqualTo("dentist")
    }

    @Test fun intent_08_reminderPrefix() {
        val r = parser().parse("Reminder: call Alex tomorrow")
        assertThat(r.draft.kind).isEqualTo(DraftKind.REMINDER)
        assertThat(r.draft.title).isEqualTo("call Alex")
    }

    @Test fun intent_09_reminderFor() {
        val r = parser().parse("Reminder for rent on January 1")
        assertThat(r.draft.kind).isEqualTo(DraftKind.REMINDER)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2027, 1, 1))
    }

    @Test fun intent_10_meetingWithDateIsEvent() {
        val r = parser().parse("Team meeting tomorrow at 10 AM")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
        assertThat(r.draft.reminderOffset).isEqualTo(ReminderOffset.MIN_10)
    }

    @Test fun intent_11_appointmentWithDateIsEvent() {
        val r = parser().parse("Doctor appointment on December 22 at 2:30 PM")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 22))
        assertThat(r.draft.time).isEqualTo(LocalTime.of(14, 30))
    }

    @Test fun intent_12_anniversaryWithDateIsAllDayEvent() {
        val r = parser().parse("Wedding anniversary on June 14")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
        assertThat(r.draft.isAllDay).isTrue()
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.YEARLY_REPEAT_SUGGESTION)
    }

    @Test fun intent_13_birthdayWithoutDateRemainsTask() {
        val r = parser().parse("Buy birthday card")
        assertThat(r.draft.kind).isEqualTo(DraftKind.TASK)
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.MISSING_DATE)
    }

    @Test fun intent_14_meetingWithoutDateRemainsTask() {
        val r = parser().parse("Prepare meeting slides")
        assertThat(r.draft.kind).isEqualTo(DraftKind.TASK)
    }

    @Test fun intent_15_interviewWithDateIsEvent() {
        val r = parser().parse("Design interview on Monday at 11 AM")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
    }

    @Test fun intent_16_flightWithDateIsEvent() {
        val r = parser().parse("Flight to Tokyo on January 10")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
    }

    @Test fun intent_17_concertWithDateIsEvent() {
        val r = parser().parse("Jazz concert on December 28 at 8 PM")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
    }

    @Test fun intent_18_plainPhraseIsTask() {
        val r = parser().parse("Water the plants")
        assertThat(r.draft.kind).isEqualTo(DraftKind.TASK)
        assertThat(r.draft.title).isEqualTo("Water the plants")
    }

    @Test fun intent_19_remindMidSentenceIsNotPrefixIntent() {
        val r = parser().parse("Send email to remind me of notes tomorrow")
        assertThat(r.draft.kind).isEqualTo(DraftKind.TASK)
    }

    @Test fun intent_20_bdayShorthand() {
        val r = parser().parse("Sam bday on March 3")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2027, 3, 3))
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.YEARLY_REPEAT_SUGGESTION)
    }

    // --- 3. Relative dates ---
    @Test fun date_01_today() {
        assertThat(parser().parse("Clean desk today").draft.date).isEqualTo(baseDate)
    }

    @Test fun date_02_tonight() {
        val r = parser().parse("Read a chapter tonight")
        assertThat(r.draft.date).isEqualTo(baseDate)
        assertThat(r.draft.time).isEqualTo(LocalTime.of(21, 0))
        assertThat(r.draft.title).isEqualTo("Read a chapter")
    }

    @Test fun date_03_tomorrow() {
        assertThat(parser().parse("Call Sam tomorrow").draft.date).isEqualTo(baseDate.plusDays(1))
    }

    @Test fun date_04_dayAfterTomorrow() {
        assertThat(parser().parse("Pack suitcase day after tomorrow").draft.date).isEqualTo(baseDate.plusDays(2))
    }

    @Test fun date_05_theDayAfterTomorrow() {
        assertThat(parser().parse("Submit form the day after tomorrow").draft.date).isEqualTo(baseDate.plusDays(2))
    }

    @Test fun date_06_in1Day() {
        assertThat(parser().parse("Follow up in 1 day").draft.date).isEqualTo(baseDate.plusDays(1))
    }

    @Test fun date_07_in3Days() {
        assertThat(parser().parse("Check package in 3 days").draft.date).isEqualTo(baseDate.plusDays(3))
    }

    @Test fun date_08_inTwoDaysWord() {
        assertThat(parser().parse("Check bread in two days").draft.date).isEqualTo(baseDate.plusDays(2))
    }

    @Test fun date_09_in2Weeks() {
        assertThat(parser().parse("Follow up in 2 weeks").draft.date).isEqualTo(baseDate.plusWeeks(2))
    }

    @Test fun date_10_in1Week() {
        assertThat(parser().parse("Review budget in 1 week").draft.date).isEqualTo(baseDate.plusWeeks(1))
    }

    @Test fun date_11_inAWeek() {
        assertThat(parser().parse("Send update in a week").draft.date).isEqualTo(baseDate.plusWeeks(1))
    }

    @Test fun date_12_in3Months() {
        assertThat(parser().parse("Replace filter in 3 months").draft.date).isEqualTo(baseDate.plusMonths(3))
    }

    @Test fun date_13_nextWeek() {
        val r = parser().parse("Plan trip next week")
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 21)) // next Monday for UK locale
    }

    @Test fun date_14_nextWeekUsLocale() {
        val r = parser(dayFirst = false).parse("Plan trip next week")
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 20)) // next Sunday for US locale
    }

    @Test fun date_15_nextMonth() {
        assertThat(parser().parse("Pay insurance next month").draft.date).isEqualTo(LocalDate.of(2027, 1, 1))
    }

    @Test fun date_16_endOfTheMonth() {
        assertThat(parser().parse("Send invoice end of the month").draft.date).isEqualTo(LocalDate.of(2026, 12, 31))
    }

    @Test fun date_17_endOfMonthFebNonLeap() {
        val febClock = Clock.fixed(Instant.parse("2026-02-10T10:00:00Z"), zone)
        assertThat(parser(febClock).parse("Close books end of month").draft.date).isEqualTo(LocalDate.of(2026, 2, 28))
    }

    @Test fun date_18_endOfMonthFebLeap() {
        val febLeap = Clock.fixed(Instant.parse("2028-02-10T10:00:00Z"), zone)
        assertThat(parser(febLeap).parse("Close books end of month").draft.date).isEqualTo(LocalDate.of(2028, 2, 29))
    }

    @Test fun date_19_byTomorrow() {
        val r = parser().parse("Send draft by tomorrow")
        assertThat(r.draft.date).isEqualTo(baseDate.plusDays(1))
        assertThat(r.draft.title).isEqualTo("Send draft")
    }

    @Test fun date_20_forToday() {
        val r = parser().parse("Pick up dry cleaning for today")
        assertThat(r.draft.date).isEqualTo(baseDate)
        assertThat(r.draft.title).isEqualTo("Pick up dry cleaning")
    }

    // --- 4. Weekdays: this vs next vs same-day ---
    @Test fun weekday_01_sundayFromSaturday() {
        assertThat(parser().parse("Yoga on Sunday").draft.date).isEqualTo(LocalDate.of(2026, 12, 20))
    }

    @Test fun weekday_02_mondayFromSaturday() {
        assertThat(parser().parse("Standup Monday").draft.date).isEqualTo(LocalDate.of(2026, 12, 21))
    }

    @Test fun weekday_03_tuesdayShorthand() {
        assertThat(parser().parse("Call bank Tue").draft.date).isEqualTo(LocalDate.of(2026, 12, 22))
    }

    @Test fun weekday_04_wednesdayShorthand() {
        assertThat(parser().parse("Laundry Wed").draft.date).isEqualTo(LocalDate.of(2026, 12, 23))
    }

    @Test fun weekday_05_thursdayShorthand() {
        assertThat(parser().parse("Dentist Thurs").draft.date).isEqualTo(LocalDate.of(2026, 12, 24))
    }

    @Test fun weekday_06_fridayFromWednesdayThisVsNext() {
        val wedClock = Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), zone) // Wednesday
        val thisFri = parser(wedClock).parse("Demo this Friday").draft.date
        val nextFri = parser(wedClock).parse("Demo next Friday").draft.date
        assertThat(thisFri).isEqualTo(LocalDate.of(2026, 12, 18))
        assertThat(nextFri).isEqualTo(LocalDate.of(2026, 12, 25))
    }

    @Test fun weekday_07_sameDayTriggersAmbiguity() {
        // Base date is Saturday 2026-12-19
        val r = parser().parse("Market on Saturday")
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.SAME_DAY_WEEKDAY)
        assertThat(r.ambiguity?.choices?.map { it.label }).containsExactly("Today", "Next Saturday").inOrder()
    }

    @Test fun weekday_08_sundayOnSundayAmbiguity() {
        val sunClock = Clock.fixed(Instant.parse("2026-12-20T09:00:00Z"), zone)
        val r = parser(sunClock).parse("Brunch Sunday")
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.SAME_DAY_WEEKDAY)
        assertThat(r.ambiguity?.choices?.map { it.label }).containsExactly("Today", "Next Sunday").inOrder()
    }

    @Test fun weekday_09_thisSaturdayWhenTodayIsSaturday() {
        val r = parser().parse("Errands this Saturday")
        assertThat(r.draft.date).isEqualTo(baseDate)
        assertThat(r.ambiguity).isNull()
    }

    @Test fun weekday_10_nextSaturdayWhenTodayIsSaturday() {
        val r = parser().parse("Errands next Saturday")
        assertThat(r.draft.date).isEqualTo(baseDate.plusWeeks(1))
        assertThat(r.ambiguity).isNull()
    }

    @Test fun weekday_11_applySameDayChoiceNext() {
        val r = parser().parse("Market on Saturday")
        val nextChoice = r.ambiguity!!.choices[1]
        val resolved = parser().applyChoice(r.draft, nextChoice)
        assertThat(resolved.date).isEqualTo(LocalDate.of(2026, 12, 26))
    }

    @Test fun weekday_12_applySameDayChoiceToday() {
        val r = parser().parse("Market on Saturday")
        val todayChoice = r.ambiguity!!.choices[0]
        val resolved = parser().applyChoice(r.draft, todayChoice)
        assertThat(resolved.date).isEqualTo(baseDate)
    }

    // --- 5. Explicit & locale dates ---
    @Test fun explicit_01_monthDay() {
        assertThat(parser().parse("Holiday December 25").draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
    }

    @Test fun explicit_02_dayMonthShort() {
        assertThat(parser().parse("Party 25 Dec").draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
    }

    @Test fun explicit_03_dayOfMonthOrdinal() {
        assertThat(parser().parse("Concert on 25th of December").draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
    }

    @Test fun explicit_04_pastMonthRollsToNextYear() {
        assertThat(parser().parse("Tax check January 15").draft.date).isEqualTo(LocalDate.of(2027, 1, 15))
    }

    @Test fun explicit_05_explicitYear() {
        assertThat(parser().parse("Renew passport March 10, 2028").draft.date).isEqualTo(LocalDate.of(2028, 3, 10))
    }

    @Test fun explicit_06_slashDateDayFirstUnambiguous() {
        assertThat(parser(dayFirst = true).parse("Dinner 25/12").draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
    }

    @Test fun explicit_07_slashDateMonthFirstUnambiguous() {
        assertThat(parser(dayFirst = false).parse("Dinner 12/25").draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
    }

    @Test fun explicit_08_slashDateAmbiguousUsesUkLocale() {
        // 04/07 -> UK: 4 July 2027
        assertThat(parser(dayFirst = true).parse("Checkup 04/07").draft.date).isEqualTo(LocalDate.of(2027, 7, 4))
    }

    @Test fun explicit_09_slashDateAmbiguousUsesUsLocale() {
        // 04/07 -> US: April 7 2027
        assertThat(parser(dayFirst = false).parse("Checkup 04/07").draft.date).isEqualTo(LocalDate.of(2027, 4, 7))
    }

    @Test fun explicit_10_slashDateWithYear() {
        assertThat(parser(dayFirst = true).parse("Deadline 05/03/2027").draft.date).isEqualTo(LocalDate.of(2027, 3, 5))
    }

    @Test fun explicit_11_slashDateTwoDigitYear() {
        assertThat(parser(dayFirst = true).parse("Deadline 05/03/28").draft.date).isEqualTo(LocalDate.of(2028, 3, 5))
    }

    @Test fun explicit_12_isoDate() {
        assertThat(parser().parse("Audit 2027-04-12").draft.date).isEqualTo(LocalDate.of(2027, 4, 12))
    }

    @Test fun explicit_13_feb29LeapDayFrom2026() {
        // Next leap day after 2026-12-19 is 2028-02-29
        assertThat(parser().parse("Leap day note February 29").draft.date).isEqualTo(LocalDate.of(2028, 2, 29))
    }

    @Test fun explicit_14_feb29DuringLeapYear() {
        val leapClock = Clock.fixed(Instant.parse("2028-01-10T10:00:00Z"), zone)
        assertThat(parser(leapClock).parse("Party Feb 29").draft.date).isEqualTo(LocalDate.of(2028, 2, 29))
    }

    @Test fun explicit_15_invalidDateIgnored() {
        val r = parser().parse("Fix report 2026-02-30")
        assertThat(r.draft.date).isNull()
    }

    @Test fun explicit_16_septAbbreviation() {
        assertThat(parser().parse("Conference Sept 18").draft.date).isEqualTo(LocalDate.of(2027, 9, 18))
    }

    @Test fun explicit_17_ordinal1st() {
        assertThat(parser().parse("Rent due Jan 1st").draft.date).isEqualTo(LocalDate.of(2027, 1, 1))
    }

    @Test fun explicit_18_ordinal2nd() {
        assertThat(parser().parse("Launch Feb 2nd").draft.date).isEqualTo(LocalDate.of(2027, 2, 2))
    }

    @Test fun explicit_19_ordinal3rd() {
        assertThat(parser().parse("Meet Apr 3rd").draft.date).isEqualTo(LocalDate.of(2027, 4, 3))
    }

    @Test fun explicit_20_todayMatchesExplicitDate() {
        assertThat(parser().parse("Review Dec 19").draft.date).isEqualTo(LocalDate.of(2026, 12, 19))
    }

    // --- 6. Time parsing ---
    @Test fun time_01_4Pm() {
        assertThat(parser().parse("Tea tomorrow 4 PM").draft.time).isEqualTo(LocalTime.of(16, 0))
    }

    @Test fun time_02_430pmNoSpace() {
        assertThat(parser().parse("Tea tomorrow 4:30pm").draft.time).isEqualTo(LocalTime.of(16, 30))
    }

    @Test fun time_03_12amIsMidnight() {
        assertThat(parser().parse("Deploy tomorrow 12 AM").draft.time).isEqualTo(LocalTime.of(0, 0))
    }

    @Test fun time_04_12pmIsNoon() {
        assertThat(parser().parse("Lunch tomorrow 12 PM").draft.time).isEqualTo(LocalTime.of(12, 0))
    }

    @Test fun time_05_24Hour1600() {
        assertThat(parser().parse("Call tomorrow 16:00").draft.time).isEqualTo(LocalTime.of(16, 0))
    }

    @Test fun time_06_24Hour0830() {
        assertThat(parser().parse("Jog tomorrow 08:30").draft.time).isEqualTo(LocalTime.of(8, 30))
    }

    @Test fun time_07_24Hour2359() {
        assertThat(parser().parse("Submit tomorrow 23:59").draft.time).isEqualTo(LocalTime.of(23, 59))
    }

    @Test fun time_08_noon() {
        assertThat(parser().parse("Walk tomorrow noon").draft.time).isEqualTo(LocalTime.NOON)
    }

    @Test fun time_09_midday() {
        assertThat(parser().parse("Lunch today at midday").draft.time).isEqualTo(LocalTime.NOON)
    }

    @Test fun time_10_midnightRollsToTomorrowIfNoDate() {
        val r = parser().parse("Server backup at midnight")
        assertThat(r.draft.time).isEqualTo(LocalTime.MIDNIGHT)
        assertThat(r.draft.date).isEqualTo(baseDate.plusDays(1))
    }

    @Test fun time_11_midnightWithExplicitDate() {
        val r = parser().parse("Deploy on December 25 at midnight")
        assertThat(r.draft.time).isEqualTo(LocalTime.MIDNIGHT)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
    }

    @Test fun time_12_morningDefault9() {
        assertThat(parser().parse("Emails tomorrow morning").draft.time).isEqualTo(LocalTime.of(9, 0))
    }

    @Test fun time_13_afternoonDefault15() {
        assertThat(parser().parse("Stretch tomorrow afternoon").draft.time).isEqualTo(LocalTime.of(15, 0))
    }

    @Test fun time_14_eveningDefault18() {
        assertThat(parser().parse("Cook tomorrow evening").draft.time).isEqualTo(LocalTime.of(18, 0))
    }

    @Test fun time_15_nightDefault21() {
        assertThat(parser().parse("Journal tomorrow night").draft.time).isEqualTo(LocalTime.of(21, 0))
    }

    @Test fun time_16_customConfigVagueTimes() {
        val custom = ParserConfig(morningTime = LocalTime.of(8, 15), eveningTime = LocalTime.of(19, 30))
        val r = parser(config = custom).parse("Read tomorrow morning")
        assertThat(r.draft.time).isEqualTo(LocalTime.of(8, 15))
    }

    @Test fun time_17_ambiguousBareHourAt4() {
        val r = parser().parse("Call Mom tomorrow at 4")
        assertThat(r.draft.time).isNull()
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.AM_PM_TIME)
        assertThat(r.ambiguity?.choices?.map { it.label }).containsExactly("4 AM", "4 PM").inOrder()
    }

    @Test fun time_18_applyAmPmChoice() {
        val r = parser().parse("Call Mom tomorrow at 4")
        val pm = r.ambiguity!!.choices[1]
        val resolved = parser().applyChoice(r.draft, pm)
        assertThat(resolved.time).isEqualTo(LocalTime.of(16, 0))
        assertThat(resolved.isAllDay).isFalse()
    }

    @Test fun time_19_at12Ambiguous() {
        val r = parser().parse("Meet Alex tomorrow at 12")
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.AM_PM_TIME)
        assertThat(r.ambiguity?.choices?.map { it.label }).containsExactly("12 AM", "12 PM").inOrder()
    }

    @Test fun time_20_at16IsUnambiguous() {
        val r = parser().parse("Sync tomorrow at 16")
        assertThat(r.draft.time).isEqualTo(LocalTime.of(16, 0))
        assertThat(r.ambiguity).isNull()
    }

    @Test fun time_21_dottedAmPm() {
        assertThat(parser().parse("Call tomorrow 7:15 p.m.").draft.time).isEqualTo(LocalTime.of(19, 15))
    }

    @Test fun time_22_inTheMorningStripsPhrase() {
        val r = parser().parse("Meditate tomorrow in the morning")
        assertThat(r.draft.time).isEqualTo(LocalTime.of(9, 0))
        assertThat(r.draft.title).isEqualTo("Meditate")
    }

    // --- 7. Recurring rules ---
    @Test fun repeat_01_daily() {
        val r = parser().parse("Drink water daily")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.DAILY)
        assertThat(r.draft.repeat?.interval).isEqualTo(1)
        assertThat(r.draft.title).isEqualTo("Drink water")
    }

    @Test fun repeat_02_everyDay() {
        val r = parser().parse("Stretch every day at 7 AM")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.DAILY)
        assertThat(r.draft.time).isEqualTo(LocalTime.of(7, 0))
    }

    @Test fun repeat_03_everyWeekday() {
        val r = parser().parse("Check inbox every weekday")
        assertThat(r.draft.repeat?.weekdaysOnly).isTrue()
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 21)) // Mon since base is Sat
    }

    @Test fun repeat_04_everyMonday() {
        val r = parser().parse("Water plants every Monday")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.WEEKLY)
        assertThat(r.draft.repeat?.dayOfWeek).isEqualTo(DayOfWeek.MONDAY)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 21))
    }

    @Test fun repeat_05_every2Weeks() {
        val r = parser().parse("Clean fridge every 2 weeks")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.WEEKLY)
        assertThat(r.draft.repeat?.interval).isEqualTo(2)
    }

    @Test fun repeat_06_every3Days() {
        val r = parser().parse("Vitamins every 3 days")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.DAILY)
        assertThat(r.draft.repeat?.interval).isEqualTo(3)
    }

    @Test fun repeat_07_monthlyOnThe5th() {
        val r = parser().parse("Pay rent monthly on the 5th")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.MONTHLY)
        assertThat(r.draft.repeat?.dayOfMonth).isEqualTo(5)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2027, 1, 5))
    }

    @Test fun repeat_08_monthlyOnThe25thCurrentMonth() {
        val r = parser().parse("Transfer savings monthly on the 25th")
        assertThat(r.draft.repeat?.dayOfMonth).isEqualTo(25)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 25))
    }

    @Test fun repeat_09_weekly() {
        val r = parser().parse("Weekly review weekly")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.WEEKLY)
    }

    @Test fun repeat_10_yearly() {
        val r = parser().parse("Dentist checkup yearly")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.YEARLY)
    }

    @Test fun repeat_11_annually() {
        val r = parser().parse("Renew domain annually")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.YEARLY)
    }

    @Test fun repeat_12_every2Months() {
        val r = parser().parse("Air filter every 2 months")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.MONTHLY)
        assertThat(r.draft.repeat?.interval).isEqualTo(2)
    }

    @Test fun repeat_13_serializeRoundTrip() {
        val original = RepeatRule(RepeatFrequency.WEEKLY, interval = 2, dayOfWeek = DayOfWeek.WEDNESDAY)
        val roundTripped = RepeatRule.deserialize(original.serialize())
        assertThat(roundTripped).isEqualTo(original)
    }

    // --- 8. Priority detection ---
    @Test fun priority_01_urgent() {
        val r = parser().parse("Urgent fix login bug tomorrow")
        assertThat(r.draft.priority).isEqualTo(Priority.HIGH)
        assertThat(r.draft.title).isEqualTo("fix login bug")
    }

    @Test fun priority_02_important() {
        val r = parser().parse("Important call lawyer tomorrow")
        assertThat(r.draft.priority).isEqualTo(Priority.HIGH)
    }

    @Test fun priority_03_asap() {
        val r = parser().parse("Reply to Maya asap today")
        assertThat(r.draft.priority).isEqualTo(Priority.HIGH)
        assertThat(r.draft.title).isEqualTo("Reply to Maya")
    }

    @Test fun priority_04_doubleBang() {
        val r = parser().parse("Buy tickets !! tomorrow")
        assertThat(r.draft.priority).isEqualTo(Priority.HIGH)
        assertThat(r.draft.title).isEqualTo("Buy tickets")
    }

    @Test fun priority_05_tripleBang() {
        val r = parser().parse("Pay bill today !!!")
        assertThat(r.draft.priority).isEqualTo(Priority.HIGH)
    }

    @Test fun priority_06_lowPriority() {
        val r = parser().parse("Sort cables low priority tomorrow")
        assertThat(r.draft.priority).isEqualTo(Priority.LOW)
    }

    @Test fun priority_07_mediumPriority() {
        val r = parser().parse("Clean balcony medium priority tomorrow")
        assertThat(r.draft.priority).isEqualTo(Priority.MEDIUM)
    }

    @Test fun priority_08_noneByDefault() {
        assertThat(parser().parse("Walk dog tomorrow").draft.priority).isEqualTo(Priority.NONE)
    }

    @Test fun priority_09_highPriorityPhrase() {
        val r = parser().parse("Submit taxes high priority tomorrow")
        assertThat(r.draft.priority).isEqualTo(Priority.HIGH)
        assertThat(r.draft.title).isEqualTo("Submit taxes")
    }

    @Test fun priority_10_singleBangDoesNotTriggerHigh() {
        assertThat(parser().parse("Celebrate! tomorrow").draft.priority).isEqualTo(Priority.NONE)
    }

    // --- 9. Title cleanup & preservation ---
    @Test fun title_01_preservesCapitalization() {
        assertThat(parser().parse("Review PR for iOS App tomorrow").draft.title).isEqualTo("Review PR for iOS App")
    }

    @Test fun title_02_stripsTrailingPreposition() {
        assertThat(parser().parse("Meet Sarah on tomorrow").draft.title).isEqualTo("Meet Sarah")
    }

    @Test fun title_03_stripsTrailingAt() {
        assertThat(parser().parse("Sync at 4 PM").draft.title).isEqualTo("Sync")
    }

    @Test fun title_04_neverInventsWords() {
        assertThat(parser().parse("Milk tomorrow").draft.title).isEqualTo("Milk")
    }

    @Test fun title_05_onlyDateFallsBackToOriginal() {
        val r = parser().parse("tomorrow")
        assertThat(r.draft.date).isEqualTo(baseDate.plusDays(1))
        assertThat(r.draft.title).isNotEmpty()
    }

    @Test fun title_06_emojiPreserved() {
        val r = parser().parse("Buy flowers 💐 tomorrow morning")
        assertThat(r.draft.title).isEqualTo("Buy flowers 💐")
        assertThat(r.draft.date).isEqualTo(baseDate.plusDays(1))
    }

    @Test fun title_07_leadingEmojiPreserved() {
        val r = parser().parse("🌿 Water fern every 3 days")
        assertThat(r.draft.title).isEqualTo("🌿 Water fern")
    }

    @Test fun title_08_apostrophePreserved() {
        val r = parser().parse("Pick up Elena's prescription tomorrow")
        assertThat(r.draft.title).isEqualTo("Pick up Elena's prescription")
    }

    @Test fun title_09_punctuationTrimmed() {
        val r = parser().parse("Call dentist, tomorrow.")
        assertThat(r.draft.title).isEqualTo("Call dentist")
    }

    @Test fun title_10_hyphenatedWordPreserved() {
        val r = parser().parse("Follow-up with client tomorrow")
        assertThat(r.draft.title).isEqualTo("Follow-up with client")
    }

    // --- 10. Ambiguity rules ---
    @Test fun ambiguity_01_missingDateOnTask() {
        val r = parser().parse("Buy groceries")
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.MISSING_DATE)
        assertThat(r.ambiguity?.choices?.map { it.label })
            .containsExactly("Add without a date", "Today", "Tomorrow", "Pick a date").inOrder()
    }

    @Test fun ambiguity_02_noAmbiguityForNote() {
        assertThat(parser().parse("note: Random thought").ambiguity).isNull()
    }

    @Test fun ambiguity_03_noAmbiguityForCompleteTask() {
        assertThat(parser().parse("Buy milk tomorrow at 9 AM").ambiguity).isNull()
    }

    @Test fun ambiguity_04_timeAmbiguityTakesPriorityOverMissingDate() {
        val r = parser().parse("Call Alex at 4")
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.AM_PM_TIME)
    }

    @Test fun ambiguity_05_yearlyRepeatPromptOnBirthday() {
        val r = parser().parse("Dad's birthday May 10")
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.YEARLY_REPEAT_SUGGESTION)
        val resolved = parser().applyChoice(r.draft, r.ambiguity!!.choices[0])
        assertThat(resolved.repeat?.frequency).isEqualTo(RepeatFrequency.YEARLY)
    }

    @Test fun ambiguity_06_yearlyRepeatDeclined() {
        val r = parser().parse("Dad's birthday May 10")
        val resolved = parser().applyChoice(r.draft, r.ambiguity!!.choices[1])
        assertThat(resolved.repeat).isNull()
    }

    @Test fun ambiguity_07_keepNoDate() {
        val r = parser().parse("Clean garage")
        val resolved = parser().applyChoice(r.draft, r.ambiguity!!.choices[0])
        assertThat(resolved.date).isNull()
    }

    @Test fun ambiguity_08_repeatingTaskNeedsNoMissingDatePrompt() {
        assertThat(parser().parse("Journal daily").ambiguity).isNull()
    }

    // --- 11. Edge cases: empty, garbage, long input, year rollover, DST ---
    @Test fun edge_01_emptyString() {
        val r = parser().parse("")
        assertThat(r.isEmpty).isTrue()
        assertThat(r.isReadyToCommit).isFalse()
    }

    @Test fun edge_02_whitespaceOnly() {
        assertThat(parser().parse("   \t\n  ").isEmpty).isTrue()
    }

    @Test fun edge_03_garbageSymbols() {
        val r = parser().parse("@#$%^&*()_+=~")
        assertThat(r.isEmpty).isFalse()
        assertThat(r.draft.title).isNotEmpty()
    }

    @Test fun edge_04_veryLongInputTruncatedSafely() {
        val longText = "Write documentation " + "word ".repeat(300) + "tomorrow"
        val r = parser().parse(longText)
        assertThat(r.draft.title.length).isAtMost(500)
    }

    @Test fun edge_05_yearRolloverOnTomorrowDec31() {
        val dec31 = Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"), zone)
        assertThat(parser(dec31).parse("Rest tomorrow").draft.date).isEqualTo(LocalDate.of(2027, 1, 1))
    }

    @Test fun edge_06_yearRolloverIn3DaysDec30() {
        val dec30 = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), zone)
        assertThat(parser(dec30).parse("Call in 3 days").draft.date).isEqualTo(LocalDate.of(2027, 1, 2))
    }

    @Test fun edge_07_multipleSpacesNormalized() {
        val r = parser().parse("Buy   milk    tomorrow   at   9 AM")
        assertThat(r.draft.title).isEqualTo("Buy milk")
    }

    @Test fun edge_08_mixedCaseCommands() {
        val r = parser().parse("ReMiNd Me To Call JoHn ToMoRrOw At 5 pM")
        assertThat(r.draft.kind).isEqualTo(DraftKind.REMINDER)
        assertThat(r.draft.date).isEqualTo(baseDate.plusDays(1))
        assertThat(r.draft.time).isEqualTo(LocalTime.of(17, 0))
    }

    @Test fun edge_09_unicodeNonLatinTitle() {
        val r = parser().parse("牛乳を買う tomorrow morning")
        assertThat(r.draft.title).isEqualTo("牛乳を買う")
        assertThat(r.draft.date).isEqualTo(baseDate.plusDays(1))
    }

    @Test fun edge_10_numbersInTitleNotMistakenForTime() {
        val r = parser().parse("Buy 3 apples tomorrow")
        assertThat(r.draft.title).isEqualTo("Buy 3 apples")
        assertThat(r.draft.time).isNull()
    }

    @Test fun edge_11_roomNumberNotMistakenForTime() {
        val r = parser().parse("Visit room 402 tomorrow")
        assertThat(r.draft.title).isEqualTo("Visit room 402")
        assertThat(r.draft.time).isNull()
    }

    @Test fun edge_12_priceNotMistakenForTime() {
        val r = parser().parse("Transfer $50 tomorrow")
        assertThat(r.draft.title).isEqualTo("Transfer $50")
    }

    @Test fun edge_13_previewChips24HourFormat() {
        val r = parser().parse("Call tomorrow 4:30 PM")
        assertThat(r.draft.previewChips(baseDate, use24Hour = true)).contains("16:30")
    }

    @Test fun edge_14_previewChips12HourFormat() {
        val r = parser().parse("Call tomorrow 16:30")
        assertThat(r.draft.previewChips(baseDate, use24Hour = false)).contains("4:30 PM")
    }

    @Test fun edge_15_dstTimezoneClock() {
        val nyZone = ZoneId.of("America/New_York")
        val dstClock = Clock.fixed(Instant.parse("2026-03-07T15:00:00Z"), nyZone)
        val r = parser(dstClock).parse("Reset clocks tomorrow at 9 AM")
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 3, 8))
        assertThat(r.draft.time).isEqualTo(LocalTime.of(9, 0))
    }

    @Test fun edge_16_istTimezoneClockLateNight() {
        val ist = ZoneId.of("Asia/Kolkata")
        // 2026-12-19 20:00 UTC = 2026-12-20 01:30 IST
        val istClock = Clock.fixed(Instant.parse("2026-12-19T20:00:00Z"), ist)
        assertThat(parser(istClock).parse("Meditate today").draft.date).isEqualTo(LocalDate.of(2026, 12, 20))
    }

    @Test fun edge_17_previewChipsIncludePriorityAndRepeat() {
        val r = parser().parse("Urgent standup daily at 9 AM")
        assertThat(r.draft.previewChips(baseDate)).containsAtLeast("Task", "Daily", "High", "9 AM")
    }

    @Test fun edge_18_monthEndIn1MonthFromJan31() {
        val jan31 = Clock.fixed(Instant.parse("2026-01-31T10:00:00Z"), zone)
        assertThat(parser(jan31).parse("Check report in 1 month").draft.date).isEqualTo(LocalDate.of(2026, 2, 28))
    }

    @Test fun edge_19_leapYearIn1MonthFromJan31_2028() {
        val jan31 = Clock.fixed(Instant.parse("2028-01-31T10:00:00Z"), zone)
        assertThat(parser(jan31).parse("Check report in 1 month").draft.date).isEqualTo(LocalDate.of(2028, 2, 29))
    }

    @Test fun edge_20_dateBeforeTimeOrder() {
        val r = parser().parse("Sunday at 4 PM dinner")
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 20))
        assertThat(r.draft.time).isEqualTo(LocalTime.of(16, 0))
        assertThat(r.draft.title).isEqualTo("dinner")
    }

    // --- 12. Systematic matrix tests (additional 45 cases for >155 total) ---
    @Test fun matrix_01_allMonthsShortAndLong() {
        val pairs = listOf(
            "January" to 1, "Jan" to 1, "February" to 2, "Feb" to 2,
            "March" to 3, "Mar" to 3, "April" to 4, "Apr" to 4,
            "May" to 5, "June" to 6, "Jun" to 6, "July" to 7, "Jul" to 7,
            "August" to 8, "Aug" to 8, "September" to 9, "Sep" to 9,
            "October" to 10, "Oct" to 10, "November" to 11, "Nov" to 11,
            "December" to 12, "Dec" to 12,
        )
        pairs.forEach { (name, monthNum) ->
            val r = parser().parse("Check $name 10")
            assertThat(r.draft.date?.monthValue).isEqualTo(monthNum)
            assertThat(r.draft.date?.dayOfMonth).isEqualTo(10)
        }
    }

    @Test fun matrix_02_allHoursAmPm() {
        for (h in 1..11) {
            assertThat(parser().parse("Task tomorrow $h AM").draft.time).isEqualTo(LocalTime.of(h, 0))
            assertThat(parser().parse("Task tomorrow $h PM").draft.time).isEqualTo(LocalTime.of(h + 12, 0))
        }
    }

    @Test fun matrix_03_allDaysOfWeek() {
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Sunday").forEach { day ->
            val r = parser().parse("Task $day")
            assertThat(r.draft.date).isNotNull()
            assertThat(r.draft.date!!.dayOfWeek.name).isEqualTo(day.uppercase())
        }
    }

    @Test fun matrix_04_relativeCountsOneThroughSeven() {
        val words = listOf("one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7)
        words.forEach { (word, expected) ->
            assertThat(parser().parse("Task in $word days").draft.date).isEqualTo(baseDate.plusDays(expected.toLong()))
        }
    }

    @Test fun matrix_05_repeatSerializationAllFrequencies() {
        listOf(RepeatRule.DAILY, RepeatRule.WEEKLY, RepeatRule.MONTHLY, RepeatRule.YEARLY).forEach { rule ->
            assertThat(RepeatRule.deserialize(rule.serialize())).isEqualTo(rule)
        }
    }

    @Test fun extra_01_criticalPriority() {
        assertThat(parser().parse("Critical server check tomorrow").draft.priority).isEqualTo(Priority.HIGH)
    }

    @Test fun extra_02_noRepeatReturnsNullDeserialize() {
        assertThat(RepeatRule.deserialize("")).isNull()
        assertThat(RepeatRule.deserialize(null)).isNull()
    }

    @Test fun extra_03_repeatDisplayLabels() {
        assertThat(RepeatRule.DAILY.displayLabel()).isEqualTo("Daily")
        assertThat(RepeatRule(RepeatFrequency.WEEKLY, 2).displayLabel()).isEqualTo("Every 2 weeks")
        assertThat(RepeatRule(RepeatFrequency.DAILY, weekdaysOnly = true).displayLabel()).isEqualTo("Weekdays")
        assertThat(RepeatRule(RepeatFrequency.MONTHLY, dayOfMonth = 5).displayLabel()).isEqualTo("Monthly on day 5")
        assertThat(RepeatRule.YEARLY.displayLabel()).isEqualTo("Yearly")
    }

    @Test fun extra_04_dayFirstConfigDefault() {
        assertThat(ParserConfig.defaultDayFirst(Locale.US)).isFalse()
        assertThat(ParserConfig.defaultDayFirst(Locale.UK)).isTrue()
        assertThat(ParserConfig.defaultDayFirst(Locale.of("en", "IN"))).isTrue()
    }

    @Test fun extra_05_weekStartConfigDefault() {
        assertThat(ParserConfig.defaultWeekStart(Locale.US)).isEqualTo(DayOfWeek.SUNDAY)
        assertThat(ParserConfig.defaultWeekStart(Locale.UK)).isEqualTo(DayOfWeek.MONDAY)
    }

    @Test fun extra_06_everyFridayTimeCombo() {
        val r = parser().parse("Weekly retro every Friday at 3:30 PM")
        assertThat(r.draft.repeat?.dayOfWeek).isEqualTo(DayOfWeek.FRIDAY)
        assertThat(r.draft.time).isEqualTo(LocalTime.of(15, 30))
        assertThat(r.draft.title).isEqualTo("Weekly retro")
    }

    @Test fun extra_07_remindMeWithVagueEvening() {
        val r = parser().parse("Remind me to call Dad tomorrow evening")
        assertThat(r.draft.kind).isEqualTo(DraftKind.REMINDER)
        assertThat(r.draft.time).isEqualTo(LocalTime.of(18, 0))
        assertThat(r.draft.title).isEqualTo("call Dad")
    }

    @Test fun extra_08_dinnerWithFriendEvent() {
        val r = parser().parse("Dinner with Priya on December 24 at 7 PM")
        assertThat(r.draft.kind).isEqualTo(DraftKind.EVENT)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 24))
        assertThat(r.draft.time).isEqualTo(LocalTime.of(19, 0))
    }

    @Test fun extra_09_slashDateWithLeadingZero() {
        assertThat(parser(dayFirst = true).parse("Review 05/01").draft.date).isEqualTo(LocalDate.of(2027, 1, 5))
    }

    @Test fun extra_10_everyYearPhrase() {
        assertThat(parser().parse("Physical exam every year").draft.repeat?.frequency).isEqualTo(RepeatFrequency.YEARLY)
    }

    @Test fun extra_11_everyMonthPhrase() {
        assertThat(parser().parse("Pay bills every month").draft.repeat?.frequency).isEqualTo(RepeatFrequency.MONTHLY)
    }

    @Test fun extra_12_everyWeekPhrase() {
        assertThat(parser().parse("Backup photos every week").draft.repeat?.frequency).isEqualTo(RepeatFrequency.WEEKLY)
    }

    @Test fun extra_13_weekdaysKeyword() {
        assertThat(parser().parse("Daily standup weekdays 9:30 AM").draft.repeat?.weekdaysOnly).isTrue()
    }

    @Test fun extra_14_at4WithComma() {
        val r = parser().parse("Pick up kids, at 4")
        assertThat(r.ambiguity?.kind).isEqualTo(AmbiguityKind.AM_PM_TIME)
    }

    @Test fun extra_15_midnightFormatPreview() {
        val r = parser().parse("Release at midnight")
        assertThat(r.draft.previewChips(baseDate)).contains("Midnight")
    }

    @Test fun extra_16_noonFormatPreview() {
        val r = parser().parse("Break tomorrow noon")
        assertThat(r.draft.previewChips(baseDate)).contains("Noon")
    }

    @Test fun extra_17_afternoonFormatPreview() {
        val r = parser().parse("Errands tomorrow afternoon")
        assertThat(r.draft.previewChips(baseDate)).contains("Afternoon")
    }

    @Test fun extra_18_dayAfterTomorrowPreview() {
        val r = parser().parse("Haircut day after tomorrow")
        assertThat(r.draft.previewChips(baseDate)).contains("Monday")
    }

    @Test fun extra_19_monthlyOn1st() {
        val r = parser().parse("Rent monthly on the 1st")
        assertThat(r.draft.repeat?.dayOfMonth).isEqualTo(1)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2027, 1, 1))
    }

    @Test fun extra_20_explicitDateOverridesRepeatAnchor() {
        val r = parser().parse("Pay bill every month on December 28")
        assertThat(r.draft.repeat?.frequency).isEqualTo(RepeatFrequency.MONTHLY)
        assertThat(r.draft.date).isEqualTo(LocalDate.of(2026, 12, 28))
    }

    @Test fun multi_01_commaSeparatedPropagatesSharedDate() {
        val list = parser().parseMultiple("buy milk, call mom tomorrow")
        assertThat(list).hasSize(2)
        assertThat(list[0].draft.title).isEqualTo("buy milk")
        assertThat(list[0].draft.date).isEqualTo(baseDate.plusDays(1))
        assertThat(list[1].draft.title).isEqualTo("call mom")
        assertThat(list[1].draft.date).isEqualTo(baseDate.plusDays(1))
    }

    @Test fun multi_02_semicolonSeparatedIndependentDates() {
        val list = parser().parseMultiple("walk dog today; dentist Monday")
        assertThat(list).hasSize(2)
        assertThat(list[0].draft.date).isEqualTo(baseDate)
        assertThat(list[1].draft.date).isEqualTo(LocalDate.of(2026, 12, 21))
    }

    @Test fun multi_03_dateWithYearCommaNotSplit() {
        val list = parser().parseMultiple("Renew passport March 10, 2028")
        assertThat(list).hasSize(1)
        assertThat(list[0].draft.date).isEqualTo(LocalDate.of(2028, 3, 10))
    }

    @Test fun multi_04_noteWithCommasNotSplit() {
        val list = parser().parseMultiple("note: apples, pears, oranges")
        assertThat(list).hasSize(1)
        assertThat(list[0].draft.kind).isEqualTo(DraftKind.NOTE)
    }

    @Test fun multi_05_emptyInputReturnsEmptyList() {
        assertThat(parser().parseMultiple("   ")).isEmpty()
    }
}
