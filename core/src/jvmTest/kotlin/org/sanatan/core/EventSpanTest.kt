package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.events.EventSpan
import org.sanatan.core.events.Repeat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EventSpanTest {
    private fun d(s: String) = LocalDate.parse(s)

    private fun days(start: String, end: String?, r: Repeat, from: String, to: String) =
        EventSpan.days(d(start), end?.let(::d), r, d(from), d(to)).map { "${it.date} ${it.day}/${it.length}" }

    @Test fun oneDayWhenNoEndOrEndTooEarly() {
        assertEquals(1, EventSpan.length(d("2027-06-14"), null))
        assertEquals(1, EventSpan.length(d("2027-06-14"), d("2027-06-14")))
        assertEquals(1, EventSpan.length(d("2027-06-14"), d("2027-06-10")))
        assertEquals(4, EventSpan.length(d("2027-06-14"), d("2027-06-17")))
        assertEquals(EventSpan.MAX_DAYS, EventSpan.length(d("2027-01-01"), d("2030-01-01")))
    }

    @Test fun everyDayOfTheSpan() {
        assertEquals(listOf("2027-06-14 1/4", "2027-06-15 2/4", "2027-06-16 3/4", "2027-06-17 4/4"),
            days("2027-06-14", "2027-06-17", Repeat.NEVER, "2027-06-01", "2027-06-30"))
    }

    @Test fun windowCutsTheSpanButKeepsDayNumbers() {
        assertEquals(listOf("2027-01-01 3/4", "2027-01-02 4/4"),
            days("2026-12-30", "2027-01-02", Repeat.NEVER, "2027-01-01", "2027-01-31"))
    }

    @Test fun repeatsKeepTheSpan() {
        assertEquals(listOf("2027-06-14 1/2", "2027-06-15 2/2", "2028-06-14 1/2", "2028-06-15 2/2"),
            days("2027-06-14", "2027-06-15", Repeat.YEARLY, "2027-01-01", "2028-12-31"))
        assertEquals(d("2027-06-21"), EventSpan.on(d("2027-06-14"), d("2027-06-15"), Repeat.WEEKLY, d("2027-06-22"))?.start)
        assertNull(EventSpan.on(d("2027-06-14"), d("2027-06-15"), Repeat.WEEKLY, d("2027-06-23")))
    }

    @Test fun overlappingRepeatsShowEachDateOnce() {
        assertEquals(listOf("2027-06-14 1/3", "2027-06-15 1/3", "2027-06-16 1/3"),
            days("2027-06-14", "2027-06-16", Repeat.DAILY, "2027-06-14", "2027-06-16"))
    }

    @Test fun endFollowsTheStart() {
        // One day: stays one day, whichever way the start moves.
        assertEquals(d("2027-06-20"), EventSpan.endAfterStartMoves(d("2027-06-14"), d("2027-06-14"), d("2027-06-20")))
        assertEquals(d("2027-06-10"), EventSpan.endAfterStartMoves(d("2027-06-14"), d("2027-06-14"), d("2027-06-10")))
        // Longer: the end stays while it is still after the start.
        assertEquals(d("2027-06-17"), EventSpan.endAfterStartMoves(d("2027-06-14"), d("2027-06-17"), d("2027-06-12")))
        assertEquals(d("2027-06-17"), EventSpan.endAfterStartMoves(d("2027-06-14"), d("2027-06-17"), d("2027-06-16")))
        // Past the end: the same length from the new start.
        assertEquals(d("2027-06-23"), EventSpan.endAfterStartMoves(d("2027-06-14"), d("2027-06-17"), d("2027-06-20")))
    }
}
