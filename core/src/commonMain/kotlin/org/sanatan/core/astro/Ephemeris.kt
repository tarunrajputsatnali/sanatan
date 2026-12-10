package org.sanatan.core.astro

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

internal const val J2000 = 2451545.0
internal const val J1900 = 2415020.0
internal const val DEG = PI / 180.0
internal const val ARCSEC = DEG / 3600.0
private const val EARTH_MOON_MRAT = 81.30056907419062
private const val AU_KM = 149597870.7
private const val C_AU_PER_DAY = 173.1446326846693

internal fun norm360(x: Double): Double {
    val y = x % 360.0
    return if (y < 0) y + 360.0 else y
}

internal fun polarToCart(lon: Double, lat: Double, r: Double): DoubleArray {
    val cb = cos(lat)
    return doubleArrayOf(r * cb * cos(lon), r * cb * sin(lon), r * sin(lat))
}

internal fun cartToPolar(x: DoubleArray): DoubleArray {
    val r = sqrt(x[0] * x[0] + x[1] * x[1] + x[2] * x[2])
    var lon = atan2(x[1], x[0])
    if (lon < 0) lon += 2 * PI
    return doubleArrayOf(lon, asin(x[2] / r), r)
}

/** Delta T = TT - UT, seconds. */
object DeltaT {
    fun seconds(jdUT: Double): Double {
        val y = 2000.0 + (jdUT - 2451544.5) / 365.25
        val tab = DeltaTTable.seconds
        val first = DeltaTTable.FIRST_YEAR
        val last = first + tab.size - 1
        if (y >= first && y < last) {
            val i = floor(y).toInt() - first
            val f = y - floor(y)
            return tab[i] + f * (tab[i + 1] - tab[i])
        }
        // Outside the table: Morrison and Stephenson's parabola, joined to the table's end value.
        fun parabola(year: Double): Double { val u = (year - 1820.0) / 100.0; return -20.0 + 32.0 * u * u }
        return if (y >= last) tab.last() + parabola(y) - parabola(last.toDouble())
        else tab.first() + parabola(y) - parabola(first.toDouble())
    }

    fun toTT(jdUT: Double) = jdUT + seconds(jdUT) / 86400.0
}

/** Ecliptic position of date. Angles in degrees, distance in au. */
data class EclipticPosition(val longitude: Double, val latitude: Double, val distanceAu: Double)

/** Equatorial position of date. Angles in degrees. */
data class EquatorialPosition(val rightAscension: Double, val declination: Double, val distanceAu: Double)

/**
 * Sun and Moon positions for the Panchang, following the Swiss Ephemeris in Moshier mode:
 * apparent tropical positions (light time, aberration, IAU 2006 precession, IAU 2000B nutation)
 * and Lahiri (Chitrapaksha) sidereal positions.
 *
 * Not thread safe: use one instance per thread.
 */
class Ephemeris {
    private val moshMoon = MoshierMoon()
    private val moshEarth = MoshierEarth()

    // ---- time-dependent rotations ----

    /** Nutation in longitude and obliquity, radians. IAU 2000B luni-solar series. */
    fun nutation(jdTT: Double): DoubleArray {
        val t = (jdTT - J2000) / 36525.0
        val m = norm360((485868.249036 + t * (1717915923.2178 + t * (31.8792 + t * (0.051635 + t * -0.00024470)))) / 3600.0) * DEG
        val sm = norm360((1287104.79305 + t * (129596581.0481 + t * (-0.5532 + t * (0.000136 + t * -0.00001149)))) / 3600.0) * DEG
        val f = norm360((335779.526232 + t * (1739527262.8478 + t * (-12.7512 + t * (-0.001037 + t * 0.00000417)))) / 3600.0) * DEG
        val d = norm360((1072260.70369 + t * (1602961601.2090 + t * (-6.3706 + t * (0.006593 + t * -0.00003169)))) / 3600.0) * DEG
        val om = norm360((450160.398036 + t * (-6962890.5431 + t * (7.4722 + t * (0.007702 + t * -0.00005939)))) / 3600.0) * DEG
        val nls = NutationTables.nls
        val cls = NutationTables.cls
        var dpsi = 0.0
        var deps = 0.0
        for (i in 76 downTo 0) {
            val j = i * 5
            val arg = nls[j] * m + nls[j + 1] * sm + nls[j + 2] * f + nls[j + 3] * d + nls[j + 4] * om
            val s = sin(arg); val c = cos(arg)
            val k = i * 6
            dpsi += (cls[k] + cls[k + 1] * t) * s + cls[k + 2] * c
            deps += (cls[k + 3] + cls[k + 4] * t) * c + cls[k + 5] * s
        }
        val unit = ARCSEC / 1.0e7
        return doubleArrayOf(dpsi * unit, deps * unit)
    }

    /** Mean obliquity of the ecliptic (IAU 2006), radians. */
    fun meanObliquity(jdTT: Double): Double {
        val t = (jdTT - J2000) / 36525.0
        return (84381.406 + t * (-46.836769 + t * (-0.0001831 + t * (0.00200340 + t * (-0.000000576 + t * -0.0000000434))))) * ARCSEC
    }

    /** Ecliptic J2000 polar (radians) to ecliptic of date polar, IAU 2006 precession. */
    private fun precessEcliptic(lon0: Double, lat0: Double, jdTT: Double): DoubleArray {
        val t = (jdTT - J2000) / 36525.0
        val eta = (46.998973 * t - 0.0334926 * t * t - 0.00012559 * t * t * t) * ARCSEC
        val bigPi = (629546.7936 - 867.95758 * t + 0.157992 * t * t - 0.0005371 * t * t * t) * ARCSEC
        val p = (5028.796195 * t + 1.1054348 * t * t + 0.00007964 * t * t * t - 0.000023857 * t * t * t * t) * ARCSEC
        val a = cos(eta) * cos(lat0) * sin(bigPi - lon0) - sin(eta) * sin(lat0)
        val b = cos(lat0) * cos(bigPi - lon0)
        val c = cos(eta) * sin(lat0) + sin(eta) * cos(lat0) * sin(bigPi - lon0)
        var lon = p + bigPi - atan2(a, b)
        lon %= (2 * PI); if (lon < 0) lon += 2 * PI
        return doubleArrayOf(lon, asin(c))
    }

    /** Heliocentric Earth, ecliptic of date, rectangular au. */
    private fun earthOfDate(jdTT: Double): DoubleArray {
        val emb = moshEarth.emb(jdTT)
        val pd = precessEcliptic(emb[0], emb[1], jdTT)
        val x = polarToCart(pd[0], pd[1], emb[2])
        val mo = MoshierEarth.moonOffsetOfDate(jdTT)
        for (i in 0..2) x[i] -= mo[i] / (EARTH_MOON_MRAT + 1.0)
        return x
    }

    /** Apparent geocentric tropical Sun, ecliptic of date (true equinox). */
    fun sun(jdTT: Double): EclipticPosition {
        val h = 0.005
        val e0 = earthOfDate(jdTT)
        val e1 = earthOfDate(jdTT - h)
        val e2 = earthOfDate(jdTT + h)
        val r = sqrt(e0[0] * e0[0] + e0[1] * e0[1] + e0[2] * e0[2])
        val u = DoubleArray(3) { -e0[it] / r }
        val v = DoubleArray(3) { (e2[it] - e1[it]) / (2 * h) / C_AU_PER_DAY }
        val dot = u[0] * v[0] + u[1] * v[1] + u[2] * v[2]
        val app = DoubleArray(3) { u[it] + v[it] - u[it] * dot }
        val pol = cartToPolar(app)
        val dpsi = nutation(jdTT)[0]
        return EclipticPosition(norm360((pol[0] + dpsi) / DEG), pol[1] / DEG, r)
    }

    /** Apparent geocentric tropical Moon, ecliptic of date (true equinox). */
    fun moon(jdTT: Double): EclipticPosition {
        var m = moshMoon.compute(jdTT)
        val lt = m[2] / C_AU_PER_DAY
        m = moshMoon.compute(jdTT - lt)
        val dpsi = nutation(jdTT)[0]
        return EclipticPosition(norm360((m[0] + dpsi) / DEG), m[1] / DEG, m[2])
    }

    /**
     * Lahiri ayanamsa (mean, without nutation), degrees, computed the way the Swiss Ephemeris
     * does it: the vernal point of date is precessed to J2000 (IAU 2006), then to the Lahiri
     * epoch 1956-03-21 with IAU 1976 precession, and measured on the ecliptic of that epoch.
     */
    fun ayanamsa(jdTT: Double): Double {
        val t = (jdTT - J2000) / 36525.0
        var x = doubleArrayOf(1.0, 0.0, 0.0)
        x = applyTransposed(precessionMatrix(
            (2.650545 + 2306.083227 * t + 0.2988499 * t * t + 0.01801828 * t * t * t - 0.000005971 * t * t * t * t) * ARCSEC,
            (-2.650545 + 2306.077181 * t + 1.0927348 * t * t + 0.01826837 * t * t * t - 0.000028596 * t * t * t * t) * ARCSEC,
            (2004.191903 * t - 0.4294934 * t * t - 0.04182264 * t * t * t - 0.000007089 * t * t * t * t) * ARCSEC,
        ), x)
        val t0 = (LAHIRI_T0 - J2000) / 36525.0
        x = apply(precessionMatrix(
            (2306.2181 * t0 + 0.30188 * t0 * t0 + 0.017998 * t0 * t0 * t0) * ARCSEC,
            (2306.2181 * t0 + 1.09468 * t0 * t0 + 0.018203 * t0 * t0 * t0) * ARCSEC,
            (2004.3109 * t0 - 0.42665 * t0 * t0 - 0.041833 * t0 * t0 * t0) * ARCSEC,
        ), x)
        val eps0 = (84381.448 - 46.8150 * t0 - 0.00059 * t0 * t0 + 0.001813 * t0 * t0 * t0) * ARCSEC
        val y = x[1] * cos(eps0) + x[2] * sin(eps0)
        return LAHIRI_T0_VALUE - atan2(y, x[0]) / DEG
    }

    private fun precessionMatrix(zeta: Double, z: Double, theta: Double): Array<DoubleArray> {
        val cz = cos(zeta); val sz = sin(zeta)
        val cZ = cos(z); val sZ = sin(z)
        val ct = cos(theta); val st = sin(theta)
        return arrayOf(
            doubleArrayOf(cZ * ct * cz - sZ * sz, -cZ * ct * sz - sZ * cz, -cZ * st),
            doubleArrayOf(sZ * ct * cz + cZ * sz, -sZ * ct * sz + cZ * cz, -sZ * st),
            doubleArrayOf(st * cz, -st * sz, ct),
        )
    }

    private fun apply(m: Array<DoubleArray>, x: DoubleArray) =
        DoubleArray(3) { i -> m[i][0] * x[0] + m[i][1] * x[1] + m[i][2] * x[2] }

    private fun applyTransposed(m: Array<DoubleArray>, x: DoubleArray) =
        DoubleArray(3) { i -> m[0][i] * x[0] + m[1][i] * x[1] + m[2][i] * x[2] }

    /** Sidereal (Lahiri) longitude from an apparent tropical longitude. */
    fun sidereal(tropical: Double, jdTT: Double): Double =
        norm360(tropical - nutation(jdTT)[0] / DEG - ayanamsa(jdTT))

    fun toEquatorial(p: EclipticPosition, jdTT: Double): EquatorialPosition {
        val eps = meanObliquity(jdTT) + nutation(jdTT)[1]
        val l = p.longitude * DEG
        val b = p.latitude * DEG
        val ra = atan2(sin(l) * cos(eps) - kotlin.math.tan(b) * sin(eps), cos(l))
        val dec = asin(sin(b) * cos(eps) + cos(b) * sin(eps) * sin(l))
        return EquatorialPosition(norm360(ra / DEG), dec / DEG, p.distanceAu)
    }

    /** Greenwich apparent sidereal time, degrees. */
    fun gast(jdUT: Double): Double {
        val t = (jdUT - J2000) / 36525.0
        val gmst = 280.46061837 + 360.98564736629 * (jdUT - J2000) + 0.000387933 * t * t - t * t * t / 38710000.0
        val tt = DeltaT.toTT(jdUT)
        val n = nutation(tt)
        val eps = meanObliquity(tt) + n[1]
        return norm360(gmst + n[0] / DEG * cos(eps))
    }

    companion object {
        const val LAHIRI_T0 = 2435553.5
        const val LAHIRI_T0_VALUE = 23.250182778 - 0.004658035
        const val MOON_EARTH_RADIUS_KM = 6378.137
        const val AU_IN_KM = AU_KM
    }
}
