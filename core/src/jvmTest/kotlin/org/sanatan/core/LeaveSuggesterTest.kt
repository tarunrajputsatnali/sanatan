package org.sanatan.core

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.sanatan.core.festival.HolidayRules
import org.sanatan.core.festival.LeaveBreak
import org.sanatan.core.festival.LeaveSuggester
import org.sanatan.core.festival.SaturdayRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LeaveSuggesterTest {
    private fun rules(
        saturdays: SaturdayRule = SaturdayRule.ALL, sundays: Boolean = true,
        weekdays: Set<DayOfWeek> = emptySet(), own: Set<String> = emptySet(),
    ): HolidayRules {
        val mine = own.map(LocalDate::parse).toSet()
        return HolidayRules(sundays, saturdays, weekdays) { it in mine }
    }

    private fun run(year: Int, max: Int = 2, saturdays: SaturdayRule = SaturdayRule.ALL, own: Set<String> = emptySet()) =
        run(year, max, rules(saturdays, own = own))

    private fun run(year: Int, max: Int, rules: HolidayRules): List<LeaveBreak> =
        LeaveSuggester.suggest(LocalDate(year, 1, 1), LocalDate(year, 12, 31), max, rules)

    private fun LeaveBreak.text() = "${leave.joinToString("+")} -> $start..$end"
    private fun List<LeaveBreak>.on(leaveDay: String) = firstOrNull { LocalDate.parse(leaveDay) in it.leave }

    @Test fun christmas2026() {
        val s = run(2026).on("2026-12-24")!!
        assertEquals("2026-12-24+2026-12-28 -> 2026-12-24..2026-12-28", s.text())
        assertEquals(5, s.days)
    }

    /** Republic Day 2027 is a Tuesday: one day of leave on Monday gives four days. */
    @Test fun republicDay2027() {
        val s = run(2027, max = 1).on("2027-01-25")!!
        assertEquals("2027-01-25 -> 2027-01-23..2027-01-26", s.text())
    }

    /** Without Saturdays off the same week is only Sunday to Tuesday, too short to suggest with one day. */
    @Test fun saturdayOffChangesTheAnswer() {
        assertEquals(null, run(2027, max = 1, saturdays = SaturdayRule.OFF).on("2027-01-25"))
    }

    /** A personal holiday on Thursday 8 July 2027: taking Friday makes four days. */
    @Test fun personalHoliday2027() {
        assertEquals(null, run(2027).on("2027-07-09"))
        val s = run(2027, own = setOf("2027-07-08")).on("2027-07-09")!!
        assertTrue(LocalDate(2027, 7, 8) >= s.start && LocalDate(2027, 7, 11) <= s.end, s.text())
    }

    @Test fun whichSaturdaysAreOff() {
        // January 2027: Saturdays are the 2nd, 9th, 16th, 23rd and 30th.
        fun off(rule: SaturdayRule) = listOf(2, 9, 16, 23, 30).filter { rule.covers(LocalDate(2027, 1, it)) }
        assertEquals(emptyList(), off(SaturdayRule.OFF))
        assertEquals(listOf(2, 9, 16, 23, 30), off(SaturdayRule.ALL))
        assertEquals(listOf(9, 23), off(SaturdayRule.SECOND_AND_FOURTH))
        assertEquals(listOf(9), off(SaturdayRule.SECOND_ONLY))
    }

    /** With 2nd and 4th Saturdays off, 17 April 2027 (the 3rd) is a working day and is offered as leave. */
    @Test fun secondAndFourthSaturdays() {
        val s = run(2027, saturdays = SaturdayRule.SECOND_AND_FOURTH).on("2027-04-16")!!
        assertEquals("2027-04-16+2027-04-17 -> 2027-04-15..2027-04-19", s.text())
    }

    /** With only the 2nd Saturday off, the 4th one (26 December 2026) has to be taken as leave. */
    @Test fun secondSaturdayOnly() {
        val s = run(2026, saturdays = SaturdayRule.SECOND_ONLY).on("2026-12-26")!!
        assertEquals("2026-12-24+2026-12-26 -> 2026-12-24..2026-12-27", s.text())
    }

    /** Leave is never a day the settings already count as a holiday, whatever is selected. */
    @Test fun leaveFollowsTheSettings() {
        val choices = listOf(
            rules(SaturdayRule.OFF, sundays = false), rules(SaturdayRule.SECOND_AND_FOURTH, weekdays = setOf(DayOfWeek.MONDAY)),
            rules(SaturdayRule.SECOND_ONLY, own = setOf("2027-07-08")), rules(SaturdayRule.ALL, weekdays = setOf(DayOfWeek.FRIDAY)),
        )
        for (r in choices) for (s in run(2027, 3, r)) {
            for (d in s.leave) assertTrue(!r.isHoliday(d), "$d")
            var d = s.start
            while (d <= s.end) {
                assertTrue(d in s.leave || r.isHoliday(d), "$d")
                d = d.plus(DatePeriod(days = 1))
            }
        }
    }

    /** Turning Sundays off or a weekday on changes what is suggested. */
    @Test fun sundaysAndWeekdaysCount() {
        assertEquals(null, run(2027, 1, rules(sundays = false)).on("2027-01-25"))
        // Mondays off: Republic Day (a Tuesday) already makes four days, so nothing needs taking there.
        assertEquals(null, run(2027, 1, rules(weekdays = setOf(DayOfWeek.MONDAY))).on("2027-01-25"))
    }

    /** Each choice shows only breaks that cost exactly that many days; fewer belong to the smaller choice. */
    private fun exactly(n: Int) {
        for (saturdays in SaturdayRule.entries) for (year in 2026..2027)
            for (s in run(year, n, saturdays)) assertEquals(n, s.leave.size, "$saturdays ${s.text()}")
        assertTrue(run(2027, n).isNotEmpty(), "nothing for $n")
    }

    @Test fun exactlyOneLeave() = exactly(1)
    @Test fun exactlyTwoLeaves() = exactly(2)
    @Test fun exactlyThreeLeaves() = exactly(3)
    @Test fun exactlyFourLeaves() = exactly(4)

    @Test fun neverRepeatsOrOverlaps() {
        for (year in 2026..2028) for (max in 1..4) for (saturdays in SaturdayRule.entries) {
            val all = run(year, max, saturdays)
            all.zipWithNext { a, b -> assertTrue(a.end < b.start, "$year $max $saturdays ${a.text()} / ${b.text()}") }
            for (s in all) assertTrue(s.leave.size == max && s.days >= 4)
        }
    }
}
