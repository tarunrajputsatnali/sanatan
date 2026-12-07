package org.sanatan.core.astro

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

enum class Body { SUN, MOON }

/**
 * Rising and setting of the Sun and Moon: the moment the upper limb touches the horizon,
 * with standard atmospheric refraction, as published by most Panchangs (and Swiss Ephemeris'
 * swe_rise_trans default).
 */
class RiseSet(private val eph: Ephemeris = Ephemeris()) {

    /** Geocentric altitude of the body's centre minus the altitude at which its upper limb rises. */
    private fun f(body: Body, jdUT: Double, latDeg: Double, lonDeg: Double): Double {
        val tt = DeltaT.toTT(jdUT)
        val ecl = if (body == Body.SUN) eph.sun(tt) else eph.moon(tt)
        val eq = eph.toEquatorial(ecl, tt)
        val h = (eph.gast(jdUT) + lonDeg - eq.rightAscension) * DEG
        val lat = latDeg * DEG
        val dec = eq.declination * DEG
        val alt = asin(sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(h)) / DEG
        val target = if (body == Body.SUN) {
            -REFRACTION - SUN_SEMIDIAMETER_AU / ecl.distanceAu / 3600.0
        } else {
            val km = ecl.distanceAu * Ephemeris.AU_IN_KM
            val parallax = asin(Ephemeris.MOON_EARTH_RADIUS_KM / km) / DEG
            val sd = asin(MOON_RADIUS_KM / km) / DEG
            parallax - REFRACTION - sd
        }
        return alt - target
    }

    /**
     * First rise (or set) after [startJdUT], searching [windowDays] ahead; null if none
     * (polar day or night, or the Moon skipping a day).
     */
    fun next(
        body: Body, rise: Boolean, startJdUT: Double, latDeg: Double, lonDeg: Double,
        windowDays: Double = 1.0,
    ): Double? {
        val step = 1.0 / 24.0
        var t0 = startJdUT
        var f0 = f(body, t0, latDeg, lonDeg)
        while (t0 < startJdUT + windowDays) {
            val t1 = t0 + step
            val f1 = f(body, t1, latDeg, lonDeg)
            val crosses = if (rise) f0 < 0 && f1 >= 0 else f0 > 0 && f1 <= 0
            if (crosses) return refine(body, t0, f0, t1, latDeg, lonDeg)
            t0 = t1; f0 = f1
        }
        return null
    }

    private fun refine(body: Body, a0: Double, fa0: Double, b0: Double, lat: Double, lon: Double): Double {
        var a = a0; var fa = fa0; var b = b0
        repeat(20) {
            val m = (a + b) / 2
            val fm = f(body, m, lat, lon)
            if ((fm < 0) == (fa < 0)) { a = m; fa = fm } else b = m
        }
        return (a + b) / 2
    }

    companion object {
        /** Refraction at the horizon, degrees (34 arcminutes, the almanac standard). */
        var REFRACTION = 34.0 / 60.0
        private const val SUN_SEMIDIAMETER_AU = 959.63
        private const val MOON_RADIUS_KM = 1737.4
    }
}
