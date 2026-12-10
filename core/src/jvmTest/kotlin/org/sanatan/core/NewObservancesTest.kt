package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.festival.Gregorian
import org.sanatan.core.festival.RecurringType
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Days added in the month-by-month audit (Dec 2026). */
class NewObservancesTest {
    private val delhi = Place("New Delhi", 28.6356, 77.2244, "Asia/Kolkata")
    private val fe = FestivalEngine(PanchangEngine(delhi))

    @Test fun onam() {
        assertEquals(LocalDate(2026, 8, 26), fe.year(2026).first { it.id == "onam" }.date)
        assertEquals(LocalDate(2027, 9, 12), fe.year(2027).first { it.id == "onam" }.date)
    }

    @Test fun sawanSomwar2026() {
        val days = fe.year(2026).filter { it.id == "sawan_somwar" }.map { it.date.toString() }
        assertEquals(listOf("2026-08-03", "2026-08-10", "2026-08-17", "2026-08-24"), days)
    }

    @Test fun monthNamedPurnimaAndAmavasya() {
        val y = fe.year(2026)
        assertEquals("Magh Purnima", y.first { it.recurring == RecurringType.PURNIMA && it.date == LocalDate(2026, 2, 1) }.nameEn)
        assertEquals("Phalgun Amavasya", y.first { it.recurring == RecurringType.AMAVASYA && it.date == LocalDate(2026, 2, 17) }.nameEn)
        // Mauni Amavasya replaces the plain monthly entry of that day.
        assertTrue(y.none { it.recurring == RecurringType.AMAVASYA && it.date == LocalDate(2026, 1, 18) })
        assertEquals("Somvati Amavasya (Kartik)", y.first { it.recurring == RecurringType.AMAVASYA && it.date == LocalDate(2026, 11, 9) }.nameEn)
    }

    @Test fun minorDaysAreMarked() {
        val g = Gregorian.year(2027)
        assertTrue(g.first { it.id == "engineers_day" }.minor)
        assertTrue(!g.first { it.id == "army_day" }.minor)
        assertTrue(fe.year(2027).filter { it.recurring == RecurringType.KALASHTAMI }.all { it.minor })
    }

    @Test fun hindiRules() {
        val y = fe.year(2026)
        assertEquals("मार्गशीर्ष कृष्ण अष्टमी, निशीथ काल (मध्यरात्रि) के समय व्याप्त तिथि के दिन।",
            y.first { it.id == "kalabhairav_jayanti" }.ruleHi)
        assertTrue(y.all { it.ruleEn.isBlank() || it.ruleHi.isNotBlank() }, y.filter { it.ruleEn.isNotBlank() && it.ruleHi.isBlank() }.joinToString { it.id })
    }
}
