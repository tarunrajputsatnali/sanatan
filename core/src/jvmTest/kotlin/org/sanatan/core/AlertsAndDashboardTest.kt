package org.sanatan.core

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.sanatan.core.cycle.CycleHistory
import org.sanatan.core.events.AlertTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class AlertsAndDashboardTest {
    private val ist = TimeZone.of("Asia/Kolkata")

    @Test fun alertBeforeOnAndAfter() {
        val d = LocalDate(2026, 12, 20)
        assertEquals(Instant.parse("2026-12-18T13:30:00Z"), AlertTime.at(d, -2, 19 * 60, ist)) // 7 PM two days before
        assertEquals(Instant.parse("2026-12-20T00:30:00Z"), AlertTime.at(d, 0, 6 * 60, ist))
        assertEquals(Instant.parse("2026-12-21T03:30:00Z"), AlertTime.at(d, 1, 9 * 60, ist))
        // Over a month and year end.
        assertEquals(Instant.parse("2026-12-31T02:30:00Z"), AlertTime.at(LocalDate(2027, 1, 1), -1, 8 * 60, ist))
    }

    @Test fun alertOffsetsAreClamped() {
        val d = LocalDate(2026, 12, 20)
        assertEquals(AlertTime.at(d, -366, 0, ist), AlertTime.at(d, -500, 0, ist))
        assertEquals(AlertTime.at(d, 0, 24 * 60 - 1, ist), AlertTime.at(d, 0, 5000, ist))
    }

    @Test fun monthsLogged() {
        val t = LocalDate(2026, 12, 9)
        assertEquals(0, CycleHistory.monthsLogged(emptyList(), t))
        assertEquals(0, CycleHistory.monthsLogged(listOf(LocalDate(2026, 11, 20)), t))
        assertEquals(1, CycleHistory.monthsLogged(listOf(LocalDate(2026, 11, 9)), t))
        assertEquals(5, CycleHistory.monthsLogged(listOf(LocalDate(2026, 6, 10), LocalDate(2026, 11, 1)), t))
        assertEquals(6, CycleHistory.monthsLogged(listOf(LocalDate(2026, 6, 9)), t))
        assertEquals(12, CycleHistory.monthsLogged(listOf(LocalDate(2025, 12, 1)), t))
    }

    @Test fun dashboardNeedsSixMonths() {
        val t = LocalDate(2026, 12, 9)
        // Three setup logs over about two months: locked.
        assertFalse(CycleHistory.dashboardUnlocked(listOf(LocalDate(2026, 10, 1), LocalDate(2026, 10, 29), LocalDate(2026, 11, 27)), t))
        // Six months of monthly logs: open.
        val six = (0..6).map { LocalDate(2026, 6, 5).let { d -> kotlinx.datetime.LocalDate.fromEpochDays(d.toEpochDays() + it * 28) } }
        assertTrue(CycleHistory.dashboardUnlocked(six, t))
        // Six months but a single log: still locked (no cycle measured).
        assertFalse(CycleHistory.dashboardUnlocked(listOf(LocalDate(2026, 5, 1)), t))
    }
}
