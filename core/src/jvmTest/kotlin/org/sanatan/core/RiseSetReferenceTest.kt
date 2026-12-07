package org.sanatan.core

import org.sanatan.core.astro.Body
import org.sanatan.core.astro.RiseSet
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** Sunrise, sunset, moonrise and moonset against Swiss Ephemeris swe_rise_trans (Delhi, New York, Chennai). */
class RiseSetReferenceTest {
    @Test
    fun matchesSwissRiseSet() {
        val cities = listOf(doubleArrayOf(28.6356, 77.2244), doubleArrayOf(40.7128, -74.006), doubleArrayOf(13.0827, 80.2707))
        val rows = javaClass.getResource("/swiss_riseset.txt")!!.readText().trim().lines()
        val rs = RiseSet()
        val worst = DoubleArray(4)
        for (row in rows) {
            val v = row.trim().split(Regex("\\s+")).map { it.toDouble() }
            val c = cities[v[0].toInt()]
            val start = v[1]
            val got = listOf(
                rs.next(Body.SUN, true, start, c[0], c[1]),
                rs.next(Body.SUN, false, start, c[0], c[1]),
                rs.next(Body.MOON, true, start, c[0], c[1], 2.0),
                rs.next(Body.MOON, false, start, c[0], c[1], 2.0),
            )
            for (i in 0..3) {
                val d = (got[i]!! - v[2 + i]) * 86400.0
                if (abs(d) > abs(worst[i])) worst[i] = d
            }
        }
        println("rise/set worst seconds: sunrise=%.1f sunset=%.1f moonrise=%.1f moonset=%.1f".format(worst[0], worst[1], worst[2], worst[3]))
        assertTrue(worst.all { abs(it) < 30.0 }, "rise and set within 30 seconds of Swiss Ephemeris")
    }
}
