package org.sanatan.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place

/** Month names must not depend on what was computed before (the new-moon cache once skipped lunations). */
class LunarMonthOrderTest {
    @Test
    fun monthIndependentOfCacheOrder() {
        val delhi = Place("New Delhi", 28.6356, 77.2244, "Asia/Kolkata")
        val fresh = PanchangEngine(delhi)
        val used = PanchangEngine(delhi)
        FestivalEngine(used).year(2027) // fills the cache with later new moons first
        used.lunarMonthAt(used.frame(LocalDate(2026, 1, 20)).sunrise)
        for (d in listOf(LocalDate(2026, 2, 20), LocalDate(2026, 3, 25), LocalDate(2026, 6, 5), LocalDate(2026, 9, 1))) {
            assertEquals(fresh.lunarMonthAt(fresh.frame(d).sunrise), used.lunarMonthAt(used.frame(d).sunrise), "month on $d")
        }
    }
}

class GregorianDaysTest {
    @Test
    fun dates() {
        val y = org.sanatan.core.festival.Gregorian.year(2027).associate { it.id to it.date.toString() }
        assertEquals("2027-03-28", y["easter"])
        assertEquals("2027-03-26", y["good_friday"])
        assertEquals("2027-05-09", y["mothers_day"])
        assertEquals("2027-01-26", y["republic_day"])
        assertEquals("2026-04-05", org.sanatan.core.festival.Gregorian.easter(2026).toString())
    }
}
