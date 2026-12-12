package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Festival dates for New Delhi checked against Drik Panchang (New Delhi). The 2027 Holika Dahan,
 * Holi and Janmashtami rows were wrong in the first prototype and are fixed here.
 */
class FestivalDatesTest {
    private val delhi = Place("New Delhi", 28.6356, 77.2244, "Asia/Kolkata")
    private val fe = FestivalEngine(PanchangEngine(delhi))

    private fun date(id: String, year: Int) = fe.year(year).first { it.id == id }.date

    private val expected = mapOf(
        2026 to mapOf(
            "makar_sankranti" to "2026-01-14", "maha_shivaratri" to "2026-02-15", "ram_navami" to "2026-03-26", "raksha_bandhan" to "2026-08-28",
            "janmashtami" to "2026-09-04", "ganesh_chaturthi" to "2026-09-14", "vijayadashami" to "2026-10-20",
            "diwali" to "2026-11-08",
            // These three came out wrong before the month was named at the middle of the tithi.
            "hindu_new_year" to "2026-03-19", "sharad_navratri" to "2026-10-11", "govardhan_puja" to "2026-11-10",
        ),
        2027 to mapOf(
            "makar_sankranti" to "2027-01-15", "maha_shivaratri" to "2027-03-06", "holika_dahan" to "2027-03-21",
            "holi" to "2027-03-22", "ram_navami" to "2027-04-15", "raksha_bandhan" to "2027-08-17",
            "janmashtami" to "2027-08-25", "ganesh_chaturthi" to "2027-09-04", "vijayadashami" to "2027-10-09",
            "diwali" to "2027-10-29",
            "hindu_new_year" to "2027-04-07", "sharad_navratri" to "2027-09-30",
            // Wrong before Dec 2026 (kala was sunrise/pradosh/midday); checked against Astrosage and Prokerala, New Delhi.
            "radha_ashtami" to "2027-09-08", "sarva_pitru_amavasya" to "2027-09-29", "maha_navami" to "2027-10-08",
            "sharad_purnima" to "2027-10-14",
        ),
    )

    /**
     * In 2026 a lunar eclipse fell on Phalguna Purnima and Bhadra ran through the first evening.
     * Drik Panchang and the government list give Holi on March 4; some Braj panchangs differ, and
     * the app shows a note on these days.
     */
    @Test
    fun holi2026() {
        assertEquals(LocalDate(2026, 3, 3), date("holika_dahan", 2026))
        assertEquals(LocalDate(2026, 3, 4), date("holi", 2026))
    }

    /** Dates that were wrong before 12 Dec 2026, checked against Drik Panchang (New Delhi). */
    @Test
    fun correctedFestivalDates() {
        val rows = listOf(
            "ganga_dussehra" to "2026-05-25", "akshaya_tritiya" to "2026-04-19", "bhai_dooj" to "2026-11-11",
            "vishu" to "2026-04-15", "vishu" to "2027-04-15", "akshaya_tritiya" to "2027-05-09", "rishi_panchami" to "2027-09-04",
            "baisakhi" to "2028-04-13", "dhanteras" to "2028-10-15", "vishwakarma_puja" to "2028-09-16",
        )
        for ((id, d) in rows) assertEquals(LocalDate.parse(d), date(id, LocalDate.parse(d).year), "$id $d")
    }

    @Test
    fun majorFestivalsMatchDrikPanchang() {
        val misses = ArrayList<String>()
        for ((year, rows) in expected) for ((id, d) in rows) {
            val got = date(id, year)
            if (got != LocalDate.parse(d)) misses += "$id $year: expected $d, got $got"
        }
        assertEquals(emptyList(), misses)
    }

    @Test
    fun printsYear() {
        for (o in fe.year(2026)) println("${o.date}${o.endDate?.let { " to $it" } ?: ""}  ${o.nameEn}")
    }
}
