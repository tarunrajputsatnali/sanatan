package org.sanatan.core

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.sanatan.core.festival.GazettedHolidays
import org.sanatan.core.festival.LeaveBreak
import org.sanatan.core.festival.LeaveSuggester
import org.sanatan.core.festival.LeaveSuggestion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LeaveSuggesterTest {
    private fun run(year: Int, max: Int = 2, saturday: Boolean = true, own: Set<String> = emptySet()): List<LeaveSuggestion> {
        val mine = own.map(LocalDate::parse).toSet()
        return LeaveSuggester.suggest(
            LocalDate(year, 1, 1), LocalDate(year, 12, 31), max,
            isWeeklyOff = { it.dayOfWeek == DayOfWeek.SUNDAY || (saturday && it.dayOfWeek == DayOfWeek.SATURDAY) },
            isHoliday = { it in GazettedHolidays.dates(it.year) || it in mine },
        )
    }

    private fun LeaveBreak.text() = "${leave.joinToString("+")} -> $start..$end"
    private fun List<LeaveSuggestion>.on(leaveDay: String) = firstOrNull { LocalDate.parse(leaveDay) in it.best.leave }

    @Test fun christmas2026() {
        val s = run(2026).on("2026-12-24")!!
        assertEquals("2026-12-24+2026-12-28 -> 2026-12-24..2026-12-28", s.best.text())
        assertEquals(5, s.best.days)
        assertEquals(4, s.quick!!.days)
    }

    /** Republic Day 2027 is a Tuesday: one day of leave on Monday gives four days. */
    @Test fun republicDay2027() {
        val s = run(2027, max = 1).on("2027-01-25")!!
        assertEquals("2027-01-25 -> 2027-01-23..2027-01-26", s.best.text())
    }

    /** Without Saturdays off the same week is only Sunday to Tuesday, too short to suggest with one day. */
    @Test fun saturdayOffChangesTheAnswer() {
        assertEquals(null, run(2027, max = 1, saturday = false).on("2027-01-25"))
    }

    /** A personal holiday on Thursday 8 July 2027: taking Friday makes four days. */
    @Test fun personalHoliday2027() {
        assertEquals(null, run(2027).on("2027-07-09"))
        val s = run(2027, own = setOf("2027-07-08")).on("2027-07-09")!!
        assertTrue(LocalDate(2027, 7, 8) >= s.best.start && LocalDate(2027, 7, 11) <= s.best.end, s.best.text())
    }

    @Test fun neverRepeatsOrOverlaps() {
        for (year in 2026..2028) for (max in 1..4) for (saturday in listOf(true, false)) {
            val all = run(year, max, saturday)
            all.zipWithNext { a, b -> assertTrue(a.best.end < b.best.start, "$year $max ${a.best.text()} / ${b.best.text()}") }
            for (s in all) assertTrue(s.best.leave.size <= max && s.best.days >= 4)
        }
    }
}
