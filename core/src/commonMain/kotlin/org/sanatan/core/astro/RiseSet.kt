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

    /**
     * Positions are computed on a fixed grid (every 6 h for the Sun, 2 h for the Moon) and
     * interpolated with a cubic through the four nearest grid points. The grid is shared by
     * every search, so a year of sunrises costs about four Sun positions a day instead of
     * ~180. Interpolation error is far below 0.1 arcsecond.
     */
    private val grid = HashMap<Long, DoubleArray>()

    private fun step(body: Body) = if (body == Body.SUN) 0.25 else 1.0 / 12.0

    private fun node(body: Body, k: Long): DoubleArray {
        val key = k * 2 + (if (body == Body.SUN) 0 else 1)
        grid[key]?.let { return it }
        if (grid.size > 20000) grid.clear()
        val jd = k * step(body)
        val tt = DeltaT.toTT(jd)
        val ecl = if (body == Body.SUN) eph.sun(tt) else eph.moon(tt)
        val eq = eph.toEquatorial(ecl, tt)
        var eqeq = (eph.gast(jd) - gmst(jd)) % 360.0
        if (eqeq > 180) eqeq -= 360 else if (eqeq < -180) eqeq += 360
        val v = doubleArrayOf(eq.rightAscension, eq.declination, ecl.distanceAu, eqeq)
        grid[key] = v
        return v
    }

    private fun gmst(jdUT: Double): Double {
        val t = (jdUT - J2000) / 36525.0
        return 280.46061837 + 360.98564736629 * (jdUT - J2000) + 0.000387933 * t * t - t * t * t / 38710000.0
    }

    /** [ra, dec, distAu, equation of equinoxes] at [jdUT], interpolated. */
    private fun position(body: Body, jdUT: Double): DoubleArray {
        val h = step(body)
        val x = jdUT / h
        val k1 = kotlin.math.floor(x).toLong()
        val u = x - k1 // 0..1 between nodes k1 and k1+1
        val p = Array(4) { node(body, k1 - 1 + it) }
        // Lagrange weights for nodes at -1, 0, 1, 2
        val w0 = -u * (u - 1) * (u - 2) / 6
        val w1 = (u + 1) * (u - 1) * (u - 2) / 2
        val w2 = -(u + 1) * u * (u - 2) / 2
        val w3 = (u + 1) * u * (u - 1) / 6
        val w = doubleArrayOf(w0, w1, w2, w3)
        val out = DoubleArray(4)
        val ra0 = p[0][0]
        for (i in 0..3) {
            var ra = p[i][0] - ra0
            if (ra > 180) ra -= 360 else if (ra < -180) ra += 360
            out[0] += w[i] * ra
            for (j in 1..3) out[j] += w[i] * p[i][j]
        }
        out[0] += ra0
        return out
    }

    /** Geocentric altitude of the body's centre minus the altitude at which its upper limb rises. */
    private fun f(body: Body, jdUT: Double, latDeg: Double, lonDeg: Double): Double {
        val q = position(body, jdUT)
        val gast = gmst(jdUT) + q[3]
        val h = (gast + lonDeg - q[0]) * DEG
        val lat = latDeg * DEG
        val dec = q[1] * DEG
        val alt = asin(sin(lat) * sin(dec) + cos(lat) * cos(dec) * cos(h)) / DEG
        val dist = q[2]
        val target = if (body == Body.SUN) {
            -REFRACTION - SUN_SEMIDIAMETER_AU / dist / 3600.0
        } else {
            val km = dist * Ephemeris.AU_IN_KM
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
        // Illinois false position: converges to well under a second in a handful of steps.
        var a = a0; var fa = fa0; var b = b0; var fb = f(body, b, lat, lon)
        var side = 0
        var prev = Double.NaN
        repeat(40) {
            val c = (a * fb - b * fa) / (fb - fa)
            if (kotlin.math.abs(c - prev) < 1e-7) return c
            prev = c
            val fc = f(body, c, lat, lon)
            if (fc == 0.0) return c
            if ((fc < 0) == (fb < 0)) {
                b = c; fb = fc
                if (side == -1) fa /= 2
                side = -1
            } else {
                a = c; fa = fc
                if (side == 1) fb /= 2
                side = 1
            }
        }
        return (a * fb - b * fa) / (fb - fa)
    }

    companion object {
        /** Refraction at the horizon, degrees (34 arcminutes, the almanac standard). */
        var REFRACTION = 34.0 / 60.0
        private const val SUN_SEMIDIAMETER_AU = 959.63
        private const val MOON_RADIUS_KM = 1737.4
    }
}
