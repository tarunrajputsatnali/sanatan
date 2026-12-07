package org.sanatan.core

import org.sanatan.core.astro.DeltaT
import org.sanatan.core.astro.Ephemeris
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Compares the Kotlin port with the Swiss Ephemeris C library (Moshier mode, Lahiri) on 600
 * random moments between 1950 and 2100. Reference rows were made by swe_calc_ut():
 * jd_ut, sun, moon, sidereal sun, sidereal moon, ayanamsa, nutation, delta T (s), moon latitude.
 */
class SwissReferenceTest {
    private fun diffArcsec(a: Double, b: Double): Double {
        var d = (a - b) % 360.0
        if (d > 180) d -= 360.0
        if (d < -180) d += 360.0
        return d * 3600.0
    }

    @Test
    fun matchesSwissEphemeris() {
        val rows = javaClass.getResource("/swiss_reference.txt")!!.readText().trim().lines()
        val eph = Ephemeris()
        val worst = DoubleArray(7)
        for (row in rows) {
            val v = row.trim().split(Regex("\\s+")).map { it.toDouble() }
            val jdUT = v[0]
            val tt = DeltaT.toTT(jdUT)
            val sun = eph.sun(tt)
            val moon = eph.moon(tt)
            val d = doubleArrayOf(
                diffArcsec(sun.longitude, v[1]),
                diffArcsec(moon.longitude, v[2]),
                diffArcsec(eph.sidereal(sun.longitude, tt), v[3]),
                diffArcsec(eph.sidereal(moon.longitude, tt), v[4]),
                diffArcsec(eph.ayanamsa(tt), v[5]),
                (DeltaT.seconds(jdUT) - v[7]),
                diffArcsec(moon.latitude, v[8]),
            )
            for (i in d.indices) if (abs(d[i]) > abs(worst[i])) worst[i] = d[i]
        }
        val names = listOf("sun", "moon", "sid sun", "sid moon", "ayanamsa", "deltaT s", "moon lat")
        println(names.zip(worst.toList()).joinToString { "${it.first}=${"%.3f".format(it.second)}" })
        assertTrue(abs(worst[0]) < 0.1, "Sun within 0.1 arcsecond")
        assertTrue(abs(worst[1]) < 0.1, "Moon within 0.1 arcsecond")
        assertTrue(abs(worst[3]) < 0.1, "Sidereal Moon within 0.1 arcsecond")
    }
}
