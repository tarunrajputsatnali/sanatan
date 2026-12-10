package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.festival.Greetings
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The morning App Notification wishes only famous festivals, on their (first) day. */
class GreetingsTest {
    private val delhi = Place("New Delhi", 28.6356, 77.2244, "Asia/Kolkata")
    private val fe = FestivalEngine(PanchangEngine(delhi))

    private fun on(d: String) = LocalDate.parse(d).let { day -> Greetings.forDay(fe.year(day.year).filter { it.date <= day && (it.endDate ?: it.date) >= day }, day) }

    @Test fun famousFestivalsAreWished() {
        assertEquals("diwali", on("2026-11-08")?.id)
        assertEquals("Diwali", on("2026-11-08")?.en)
        assertEquals("janmashtami", on("2026-09-04")?.id)
        // Navratri on its first day only.
        assertEquals("sharad_navratri", on("2026-10-11")?.id)
        assertNull(on("2026-10-13"))
    }

    @Test fun ordinaryDaysAreNot() {
        assertNull(on("2026-12-10"))
    }

    @Test fun everyFamousIdIsInTheCatalog() {
        val ids = (fe.year(2026) + fe.year(2027)).map { it.id }.toSet()
        val missing = Greetings.FAMOUS.map { it.id }.filter { it !in ids }
        assertTrue(missing.isEmpty(), "Not in the catalog: $missing")
    }
}
