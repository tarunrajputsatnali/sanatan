// Port of swi_moshplan2() and embofs_mosh() from swemplan.c of the Swiss Ephemeris:
// S. L. Moshier's planetary theory (DE404 fit), Earth-Moon barycenter table.
// Copyright (C) 1997 - 2021 Astrodienst AG, Switzerland.
// Kotlin port for Sanatan, distributed under the GNU Affero General Public License (AGPL).
package org.sanatan.core.astro

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Heliocentric Earth-Moon barycenter. Not thread safe: one instance per thread. */
internal class MoshierEarth {
    private val ss = Array(9) { DoubleArray(24) }
    private val cc = Array(9) { DoubleArray(24) }

    /** @return [longitude rad, latitude rad, radius au], ecliptic and equinox J2000. */
    fun emb(jdTT: Double): DoubleArray {
        val t = (jdTT - J2000) / TIMESCALE
        for (i in 0 until 9) {
            val j = MAX_HARMONIC[i]
            if (j > 0) {
                val sr = (mods3600(FREQS[i] * t) + PHASES[i]) * STR
                sscc(i, sr, j)
            }
        }
        val args = EarthArgs.v
        val pl = EarthLonTable.v
        val pb = EarthLatTable.v
        val pr = EarthRadTable.v
        var p = 0; var il = 0; var ib = 0; var ir = 0
        var sl = 0.0; var sb = 0.0; var sr = 0.0
        while (true) {
            val np = args[p++]
            if (np < 0) break
            if (np == 0) {
                val nt = args[p++]
                var cu = pl[il++]
                repeat(nt) { cu = cu * t + pl[il++] }
                sl += mods3600(cu)
                cu = pb[ib++]
                repeat(nt) { cu = cu * t + pb[ib++] }
                sb += cu
                cu = pr[ir++]
                repeat(nt) { cu = cu * t + pr[ir++] }
                sr += cu
                continue
            }
            var k1 = 0
            var cv = 0.0
            var sv = 0.0
            for (ip in 0 until np) {
                val j = args[p++]
                val m = args[p++] - 1
                if (j != 0) {
                    val k = (if (j < 0) -j else j) - 1
                    var su = ss[m][k]
                    if (j < 0) su = -su
                    val cu = cc[m][k]
                    if (k1 == 0) {
                        sv = su; cv = cu; k1 = 1
                    } else {
                        val tt = su * cv + cu * sv
                        cv = cu * cv - su * sv
                        sv = tt
                    }
                }
            }
            val nt = args[p++]
            var cu = pl[il++]; var su = pl[il++]
            repeat(nt) { cu = cu * t + pl[il++]; su = su * t + pl[il++] }
            sl += cu * cv + su * sv
            cu = pb[ib++]; su = pb[ib++]
            repeat(nt) { cu = cu * t + pb[ib++]; su = su * t + pb[ib++] }
            sb += cu * cv + su * sv
            cu = pr[ir++]; su = pr[ir++]
            repeat(nt) { cu = cu * t + pr[ir++]; su = su * t + pr[ir++] }
            sr += cu * cv + su * sv
        }
        return doubleArrayOf(STR * sl, STR * sb, STR * DISTANCE * sr + DISTANCE)
    }

    private fun sscc(k: Int, arg: Double, n: Int) {
        val su = sin(arg)
        val cu = cos(arg)
        ss[k][0] = su
        cc[k][0] = cu
        var sv = 2.0 * su * cu
        var cv = cu * cu - su * su
        ss[k][1] = sv
        cc[k][1] = cv
        for (i in 2 until n) {
            val s = su * cv + cu * sv
            cv = cu * cv - su * sv
            sv = s
            ss[k][i] = sv
            cc[k][i] = cv
        }
    }

    private fun mods3600(x: Double) = x - 1.296e6 * floor(x / 1.296e6)

    companion object {
        private const val TIMESCALE = 3652500.0
        private const val STR = 4.8481368110953599359e-6
        private const val DISTANCE = 1.0
        private val MAX_HARMONIC = intArrayOf(1, 9, 14, 17, 5, 5, 2, 1, 0)
        private val FREQS = doubleArrayOf(
            53810162868.8982, 21066413643.3548, 12959774228.3429, 6890507749.3988,
            1092566037.7991, 439960985.5372, 154248119.3933, 78655032.0744, 52272245.1795,
        )
        private val PHASES = doubleArrayOf(
            252.25090552 * 3600.0, 181.97980085 * 3600.0, 100.46645683 * 3600.0,
            355.43299958 * 3600.0, 34.35151874 * 3600.0, 50.07744430 * 3600.0,
            314.05500511 * 3600.0, 304.34866548 * 3600.0, 860492.1546,
        )

        /**
         * Geocentric Moon from the short series in embofs_mosh(), used only to move from the
         * Earth-Moon barycenter to the Earth. Ecliptic of date, rectangular, au.
         */
        fun moonOffsetOfDate(jdTT: Double): DoubleArray {
            val t = (jdTT - J1900) / 36525.0
            var a = norm360(((1.44e-5 * t + 0.009192) * t + 477198.8491) * t + 296.104608) * DEG
            val smp = sin(a); val cmp = cos(a)
            val s2mp = 2.0 * smp * cmp
            val c2mp = cmp * cmp - smp * smp
            a = 2.0 * DEG * norm360(((1.9e-6 * t - 0.001436) * t + 445267.1142) * t + 350.737486)
            val s2d = sin(a); val c2d = cos(a)
            a = norm360(((-3.0e-7 * t - 0.003211) * t + 483202.0251) * t + 11.250889) * DEG
            val sf = sin(a); val cf = cos(a)
            val s2f = 2.0 * sf * cf
            var sx = s2d * cmp - c2d * smp
            val cx = c2d * cmp + s2d * smp
            var l = ((1.9e-6 * t - 0.001133) * t + 481267.8831) * t + 270.434164
            val m = norm360(((-3.3e-6 * t - 1.50e-4) * t + 35999.0498) * t + 358.475833)
            l = l + 6.288750 * smp + 1.274018 * sx + 0.658309 * s2d + 0.213616 * s2mp -
                0.185596 * sin(DEG * m) - 0.114336 * s2f
            a = smp * cf
            sx = cmp * sf
            val b = (5.128189 * sf + 0.280606 * (a + sx) + 0.277693 * (a - sx) +
                0.173238 * (s2d * cf - c2d * sf)) * DEG
            val p = (0.950724 + 0.051818 * cmp + 0.009531 * cx + 0.007843 * c2d + 0.002824 * c2mp) * DEG
            val lon = norm360(l) * DEG
            val dist = 4.263523e-5 / sin(p)
            return polarToCart(lon, b, dist)
        }
    }
}
