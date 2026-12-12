package org.sanatan.core

import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.festival.GazettedHolidays
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The government holiday lists against the app's own festival dates for New Delhi. */
class HolidayDatesTest {
    private val fe = FestivalEngine(PanchangEngine(Place("New Delhi", 28.6356, 77.2244, "Asia/Kolkata")))

    @Test fun holidayCounts() {
        // 2026 has Ambedkar Jayanti too, added by a later memorandum.
        for ((y, n) in listOf(2025 to 17, 2026 to 18, 2027 to 17)) assertEquals(n, GazettedHolidays.year(y)!!.size, "$y")
        assertNull(GazettedHolidays.year(2028))
        assertEquals(3, GazettedHolidays.dates(2028).size)
    }

    /** Every Hindu-calendar holiday matches the app's date except the known ones listed here. */
    @Test fun hinduDatesAgreeExceptKnownDifferences() {
        val ids = mapOf(
            "Maha Shivaratri" to "maha_shivaratri", "Holi" to "holi", "Ram Navami" to "ram_navami",
            "Mahavir" to "mahavir_jayanti", "Buddha" to "buddha_purnima", "Janmashtami" to "janmashtami",
            "Dussehra" to "vijayadashami", "Diwali" to "diwali", "Guru Nanak" to "kartik_purnima",
        )
        val differences = mutableListOf<String>()
        for (y in 2025..2027) {
            val app = fe.year(y)
            for (h in GazettedHolidays.year(y)!!) {
                val id = ids.entries.firstOrNull { h.nameEn.startsWith(it.key) }?.value ?: continue
                val ours = app.first { it.id == id }.date
                if (ours != h.date) differences += "${h.nameEn} $y government ${h.date} app $ours"
            }
        }
        // The government takes the Vaishnav day for Janmashtami; the app follows the Smarta rule.
        // Holi 2027: the government is a day after the panchang.
        assertEquals(
            listOf(
                "Janmashtami 2025 government 2025-08-16 app 2025-08-15",
                "Holi 2027 government 2027-03-23 app 2027-03-22",
            ),
            differences,
        )
    }
}
