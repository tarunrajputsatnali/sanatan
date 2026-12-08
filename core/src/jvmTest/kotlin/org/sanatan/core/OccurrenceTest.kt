package org.sanatan.core

import kotlinx.datetime.LocalDate
import org.sanatan.core.events.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OccurrenceTest {
    private val d = LocalDate(2026, 12, 20)

    @Test fun oneOff() {
        assertEquals(listOf(d), Occurrence.dates(d, false, LocalDate(2026, 12, 1), LocalDate(2026, 12, 31)))
        assertTrue(Occurrence.dates(d, false, LocalDate(2027, 1, 1), LocalDate(2027, 12, 31)).isEmpty())
    }

    @Test fun yearlyNeverBeforeItsFirstYear() {
        assertTrue(Occurrence.dates(d, true, LocalDate(2025, 1, 1), LocalDate(2025, 12, 31)).isEmpty())
        assertEquals(listOf(LocalDate(2027, 12, 20)), Occurrence.dates(d, true, LocalDate(2027, 1, 1), LocalDate(2027, 12, 31)))
        assertEquals(2, Occurrence.dates(d, true, LocalDate(2026, 1, 1), LocalDate(2027, 12, 31)).size)
    }

    @Test fun leapDay() {
        val leap = LocalDate(2024, 2, 29)
        assertEquals(LocalDate(2027, 2, 28), Occurrence.inYear(leap, 2027))
        assertEquals(LocalDate(2028, 2, 29), Occurrence.inYear(leap, 2028))
        assertTrue(Occurrence.occursOn(leap, true, LocalDate(2027, 2, 28)))
        assertFalse(Occurrence.occursOn(leap, true, LocalDate(2027, 3, 1)))
    }
}
