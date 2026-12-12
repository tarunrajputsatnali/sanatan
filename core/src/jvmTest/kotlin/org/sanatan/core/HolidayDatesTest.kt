package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.festival.GazettedHolidays
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import kotlin.test.Test
import kotlin.test.assertEquals

/** The 2027 government holidays against the app's own festival dates for New Delhi. */
class HolidayDatesTest {
    private val fe = FestivalEngine(PanchangEngine(Place("New Delhi", 28.6356, 77.2244, "Asia/Kolkata")))

    private fun official(name: String) = GazettedHolidays.year(2027)!!.first { it.nameEn.startsWith(name) }.date

    @Test fun seventeenHolidaysSixOnWeekends() {
        val all = GazettedHolidays.year(2027)!!
        assertEquals(17, all.size)
        assertEquals(6, all.count { it.date.dayOfWeek.ordinal >= 5 })
    }

    @Test fun hinduDatesAgree() {
        val pairs = mapOf(
            "Ram Navami" to "ram_navami", "Mahavir" to "mahavir_jayanti", "Buddha" to "buddha_purnima", "Janmashtami" to "janmashtami",
            "Dussehra" to "vijayadashami", "Diwali" to "diwali", "Guru Nanak" to "kartik_purnima",
        )
        for ((name, id) in pairs) assertEquals(official(name), fe.year(2027).first { it.id == id }.date, name)
    }

    /** Known difference: the government marks Holi a day after the app's (Drik Panchang) date. */
    @Test fun holiDiffersByOneDay() {
        assertEquals(LocalDate(2027, 3, 23), official("Holi"))
        assertEquals(LocalDate(2027, 3, 22), fe.year(2027).first { it.id == "holi" }.date)
    }
}
