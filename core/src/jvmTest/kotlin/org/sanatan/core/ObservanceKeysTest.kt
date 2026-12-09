package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.festival.Gregorian
import org.sanatan.core.festival.mergeYears
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The Occasions tab lists this year and next in one LazyColumn keyed by Observance.key.
 * A repeated key crashes Compose ("Key ... was already used"), so keys must be unique
 * across two consecutive years, and every observance must sit in the year it was asked for.
 */
class ObservanceKeysTest {
    private val places = listOf(
        Place("New Delhi", 28.6356, 77.2244, "Asia/Kolkata"),
        Place("London", 51.5072, -0.1276, "Europe/London"),
        Place("New York", 40.7128, -74.006, "America/New_York"),
    )

    @Test fun mergedYearsHaveUniqueKeys() {
        var spill = 0
        for (p in places) {
            val fe = FestivalEngine(PanchangEngine(p))
            for (y in 2026..2029) {
                val a = fe.year(y) + Gregorian.year(y)
                val b = fe.year(y + 1) + Gregorian.year(y + 1)
                // Only periods that run over New Year may appear in both years.
                val shared = a.map { it.key }.toSet() intersect b.map { it.key }.toSet()
                for (k in shared) {
                    val o = a.first { it.key == k }
                    assertTrue(o.endDate != null && o.date.year == y && o.endDate!!.year == y + 1, "${p.name}: $k in two years")
                    spill++
                }
                val merged = mergeYears(a, b)
                assertEquals(merged.size, merged.map { it.key }.toSet().size, "${p.name} $y-${y + 1}")
                assertEquals((a + b).map { it.key }.toSet().size, merged.size)
            }
        }
        // London's Panchak of 31 Dec 2027 runs into 2028: the case that crashed the Occasions list.
        assertTrue(spill > 0)
    }

    @Test fun eachYearHoldsItsOwnDaysAndOnlyNewYearSpillovers() {
        val fe = FestivalEngine(PanchangEngine(places[1]))
        for (y in 2026..2029) for (o in fe.year(y)) {
            if (o.date.year == y) continue
            assertTrue(o.endDate != null && o.endDate!!.year == y, "${o.key} listed in $y")
        }
    }

    @Test fun periodsEndOnOrAfterStart() {
        val fe = FestivalEngine(PanchangEngine(places[0]))
        for (y in 2026..2028) for (o in fe.year(y)) {
            val e = o.endDate ?: continue
            assertTrue(e >= o.date, "${o.key} ends $e before it starts")
        }
        assertTrue(LocalDate(2026, 1, 1) < LocalDate(2026, 1, 2))
    }
}
