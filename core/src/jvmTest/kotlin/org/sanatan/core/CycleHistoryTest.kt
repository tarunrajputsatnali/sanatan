package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.cycle.CycleHistory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CycleHistoryTest {
    private fun d(s: String) = LocalDate.parse(s)

    @Test fun addCorrectsNearbyLog() {
        val h = CycleHistory.add(listOf(d("2026-10-01"), d("2026-10-29")), d("2026-10-31"))
        assertEquals(listOf(d("2026-10-01"), d("2026-10-31")), h)
        assertEquals(listOf(d("2026-09-01"), d("2026-10-01"), d("2026-10-31")), CycleHistory.add(h, d("2026-09-01")))
    }

    @Test fun regularHistory() {
        val h = listOf("2026-07-01", "2026-07-29", "2026-08-27", "2026-09-24", "2026-10-23").map(::d)
        val i = CycleHistory.insights(h)
        assertEquals(listOf(28, 29, 28, 29), i.lengths)
        assertEquals(29, i.average) // 28.5 rounds up
        assertEquals(true, i.regular)
        assertFalse(i.outsideTypical)
        assertEquals(29, CycleHistory.effectiveCycle(h, 28))
    }

    @Test fun varyingAndOutsideTypical() {
        val h = listOf("2026-01-01", "2026-02-10", "2026-03-30", "2026-05-12").map(::d)
        val i = CycleHistory.insights(h)
        assertEquals(listOf(40, 48, 43), i.lengths)
        assertEquals(false, i.regular)
        assertTrue(i.outsideTypical)
    }

    @Test fun tooLittleHistory() {
        val i = CycleHistory.insights(listOf(d("2026-11-01"), d("2026-11-30")))
        assertEquals(29, i.average)
        assertNull(i.regular)
        assertEquals(30, CycleHistory.effectiveCycle(listOf(d("2026-11-01"), d("2026-11-30")), 30)) // one cycle: keep entered
        // A 5 month gap (missed logs) is not a cycle.
        assertTrue(CycleHistory.lengths(listOf(d("2026-01-01"), d("2026-06-01"))).isEmpty())
    }

    @Test fun checkDaysFollowExpectedStart() {
        assertEquals(listOf(d("2026-12-30"), d("2026-12-31"), d("2027-01-01")), CycleHistory.checkDays(d("2026-12-01"), 28))
    }
}
