package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.events.Occurrence
import org.sanatan.core.events.Repeat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OccurrenceTest {
    private val d = LocalDate(2026, 12, 20) // a Sunday

    private fun dates(start: LocalDate, r: Repeat, from: String, to: String) =
        Occurrence.dates(start, r, LocalDate.parse(from), LocalDate.parse(to)).map { it.toString() }

    @Test fun never() {
        assertEquals(listOf("2026-12-20"), dates(d, Repeat.NEVER, "2026-12-01", "2026-12-31"))
        assertTrue(dates(d, Repeat.NEVER, "2027-01-01", "2027-12-31").isEmpty())
    }

    @Test fun weekly() {
        assertEquals(listOf("2026-12-20", "2026-12-27", "2027-01-03"), dates(d, Repeat.WEEKLY, "2026-12-01", "2027-01-05"))
        // Starts counting from the first date, on the same weekday, whatever the window.
        assertEquals(listOf("2027-02-07", "2027-02-14"), dates(d, Repeat.WEEKLY, "2027-02-01", "2027-02-20"))
        assertTrue(dates(d, Repeat.WEEKLY, "2026-11-01", "2026-12-19").isEmpty())
    }

    @Test fun monthly() {
        assertEquals(listOf("2027-01-20", "2027-02-20"), dates(d, Repeat.MONTHLY, "2027-01-01", "2027-02-28"))
        assertTrue(dates(d, Repeat.MONTHLY, "2026-01-01", "2026-11-30").isEmpty())
        // The 31st lands on the last day of shorter months.
        val thirtyFirst = LocalDate(2026, 1, 31)
        assertEquals(listOf("2026-02-28", "2026-03-31", "2026-04-30"), dates(thirtyFirst, Repeat.MONTHLY, "2026-02-01", "2026-04-30"))
    }

    @Test fun yearlyNeverBeforeItsFirstYear() {
        assertTrue(dates(d, Repeat.YEARLY, "2025-01-01", "2025-12-31").isEmpty())
        assertEquals(listOf("2027-12-20"), dates(d, Repeat.YEARLY, "2027-01-01", "2027-12-31"))
        assertEquals(2, dates(d, Repeat.YEARLY, "2026-01-01", "2027-12-31").size)
    }

    @Test fun leapDay() {
        val leap = LocalDate(2024, 2, 29)
        assertEquals(LocalDate(2027, 2, 28), Occurrence.inYear(leap, 2027))
        assertEquals(LocalDate(2028, 2, 29), Occurrence.inYear(leap, 2028))
        assertTrue(Occurrence.occursOn(leap, Repeat.YEARLY, LocalDate(2027, 2, 28)))
        assertFalse(Occurrence.occursOn(leap, Repeat.YEARLY, LocalDate(2027, 3, 1)))
    }

    @Test fun dailyWeekdaysFortnightlyQuarterlyHalfYearly() {
        val fri = LocalDate.parse("2026-12-11") // a Friday
        assertEquals(listOf("2026-12-11", "2026-12-12", "2026-12-13"), dates(fri, Repeat.DAILY, "2026-12-01", "2026-12-13"))
        assertEquals(listOf("2026-12-11", "2026-12-14", "2026-12-15"), dates(fri, Repeat.WEEKDAYS, "2026-12-01", "2026-12-15"))
        assertEquals(listOf("2026-12-11", "2026-12-25", "2027-01-08"), dates(fri, Repeat.BIWEEKLY, "2026-12-01", "2027-01-10"))
        assertEquals(listOf("2027-01-08", "2027-01-22"), dates(fri, Repeat.BIWEEKLY, "2027-01-01", "2027-01-31"))
        assertEquals(listOf("2026-12-11", "2027-03-11", "2027-06-11"), dates(fri, Repeat.QUARTERLY, "2026-01-01", "2027-06-30"))
        assertEquals(listOf("2027-06-11", "2027-12-11"), dates(fri, Repeat.HALF_YEARLY, "2027-01-01", "2027-12-31"))
        val thirtyFirst = LocalDate.parse("2026-01-31")
        assertEquals(listOf("2026-01-31", "2026-04-30", "2026-07-31"), dates(thirtyFirst, Repeat.QUARTERLY, "2026-01-01", "2026-08-31"))
    }
}
