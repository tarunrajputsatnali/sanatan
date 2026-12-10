package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.cycle.Cycle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CycleTest {
    private val last = LocalDate(2026, 12, 1)
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun expectedPeriods() {
        val r = Cycle.periods(last, 28, 5, d("2026-12-01"), d("2027-02-28"))
        assertEquals(listOf("2026-12-01", "2026-12-29", "2027-01-26", "2027-02-23"), r.map { it.start.toString() })
        assertEquals("2026-12-05", r[0].end.toString())
        assertEquals(5, r[0].days)
    }

    @Test fun windowStartsInsideAPeriod() {
        // 2 Jan is the 5th day of the period that began on 29 Dec.
        val r = Cycle.periods(last, 28, 5, d("2027-01-02"), d("2027-01-10"))
        assertEquals(listOf("2026-12-29"), r.map { it.start.toString() })
        // The day after it ends nothing is shown until the next one.
        assertTrue(Cycle.periods(last, 28, 5, d("2027-01-03"), d("2027-01-25")).isEmpty())
    }

    @Test fun nothingBeforeTheLoggedPeriod() {
        assertTrue(Cycle.periods(last, 28, 5, d("2026-01-01"), d("2026-11-30")).isEmpty())
    }

    @Test fun nextStart() {
        assertEquals(d("2026-12-29"), Cycle.nextStart(last, 28, d("2026-12-10")))
        assertEquals(d("2026-12-29"), Cycle.nextStart(last, 28, d("2026-12-29")))
        assertEquals(d("2026-12-01"), Cycle.nextStart(last, 28, d("2026-11-01")))
    }

    @Test fun valuesAreKeptInARealisticRange() {
        assertEquals(21, Cycle.clampCycle(5))
        assertEquals(45, Cycle.clampCycle(90))
        assertEquals(2, Cycle.clampPeriod(0))
    }
}
