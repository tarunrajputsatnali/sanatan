package org.sanatan.core

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.sanatan.core.events.AlertTime
import kotlin.test.Test
import kotlin.test.assertEquals

class AlertDateTest {
    private val ist = TimeZone.of("Asia/Kolkata")
    private fun d(s: String) = LocalDate.parse(s)

    /** A picked date is kept as days from the event, and comes back as the same date. */
    @Test fun pickedDateRoundTrips() {
        val event = d("2027-03-10")
        for (picked in listOf("2027-03-10", "2027-03-03", "2027-01-01", "2027-03-12", "2026-12-12"))
            assertEquals(d(picked), AlertTime.dayFor(event, AlertTime.offsetFor(event, d(picked))), picked)
        assertEquals(0, AlertTime.offsetFor(event, event))
    }

    /** Alerts saved as "1 day before", "On the day", "2 days after" keep the date and time they had. */
    @Test fun olderAlertsKeepTheirDateAndTime() {
        val event = d("2026-12-20")
        assertEquals(d("2026-12-19"), AlertTime.dayFor(event, -1))
        assertEquals(d("2026-12-20"), AlertTime.dayFor(event, 0))
        assertEquals(d("2026-12-22"), AlertTime.dayFor(event, 2))
    }

    @Test fun alertsSortByDateThenTime() {
        val a = d("2026-12-20")
        val b = d("2027-01-05")
        val alerts = listOf(
            "new year, early" to AlertTime.at(b, -4, 6 * 60, ist), // 1 Jan 06:00
            "evening before" to AlertTime.at(a, -1, 19 * 60, ist), // 19 Dec 19:00
            "on the day" to AlertTime.at(a, 0, 8 * 60, ist), // 20 Dec 08:00
            "morning before" to AlertTime.at(a, -1, 7 * 60, ist), // 19 Dec 07:00
        )
        assertEquals(listOf("morning before", "evening before", "on the day", "new year, early"), alerts.sortedBy { it.second }.map { it.first })
    }
}
