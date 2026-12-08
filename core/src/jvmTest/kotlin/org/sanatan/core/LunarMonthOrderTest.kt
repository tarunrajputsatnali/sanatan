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
