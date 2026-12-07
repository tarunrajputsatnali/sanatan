// Port of swemmoon.c from the Swiss Ephemeris: S. L. Moshier's analytical lunar theory
// (DE404 fit), adapted by Dieter Koch. Copyright (C) 1997 - 2021 Astrodienst AG, Switzerland.
// Kotlin port for Sanatan, distributed under the GNU Affero General Public License (AGPL).
@file:Suppress("LocalVariableName", "PropertyName", "FunctionName", "ObjectPropertyName")

package org.sanatan.core.astro

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Geometric geocentric position of the Moon, referred to the mean ecliptic and equinox of date.
 * Not thread safe: create one instance per thread.
 */
internal class MoshierMoon {
    private val z = MoonTables.z
    private val LR = MoonTables.LR
    private val MB = MoonTables.MB
    private val LRT = MoonTables.LRT
    private val BT = MoonTables.BT
    private val LRT2 = MoonTables.LRT2
    private val BT2 = MoonTables.BT2

    private val ss = Array(5) { DoubleArray(8) }
    private val cc = Array(5) { DoubleArray(8) }
    private var l = 0.0
    private var B = 0.0
    private val moonpol = DoubleArray(3)
    private var SWELP = 0.0
    private var M = 0.0
    private var MP = 0.0
    private var D = 0.0
    private var NF = 0.0
    private var T = 0.0
    private var T2 = 0.0
    private var f = 0.0
    private var g = 0.0
    private var Ve = 0.0
    private var Ea = 0.0
    private var Ma = 0.0
    private var Ju = 0.0
    private var Sa = 0.0
    private var cg = 0.0
    private var sg = 0.0
    private var l1 = 0.0
    private var l2 = 0.0
    private var l3 = 0.0
    private var l4 = 0.0
    private var a = 0.0

    /**
     * @param jdTT Julian day, Terrestrial Time.
     * @return [longitude rad, latitude rad, distance au], mean ecliptic and equinox of date.
     */
    fun compute(jdTT: Double): DoubleArray {
        T = (jdTT - J2000) / 36525.0
        T2 = T * T
        mean_elements()
        mean_elements_pl()
        for (i in 0 until 5) { ss[i].fill(0.0); cc[i].fill(0.0) }
        moon1()
        moon2()
        moon3()
        moon4()
        return doubleArrayOf(moonpol[0], moonpol[1], moonpol[2])
    }

    private fun mods3600(x: Double): Double = x - 1296000.0 * floor(x / 1296000.0)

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

    private fun chewm(pt: IntArray, nlines: Int, nangles: Int, typflg: Int, ans: DoubleArray) {
        var p = 0
        for (i in 0 until nlines) {
            var k1 = 0
            var sv = 0.0
            var cv = 0.0
            for (m in 0 until nangles) {
                val j = pt[p++]
                if (j != 0) {
                    val k = if (j < 0) -j else j
                    var su = ss[m][k - 1]
                    val cu = cc[m][k - 1]
                    if (j < 0) su = -su
                    if (k1 == 0) {
                        sv = su; cv = cu; k1 = 1
                    } else {
                        val ff = su * cv + cu * sv
                        cv = cu * cv - su * sv
                        sv = ff
                    }
                }
            }
            when (typflg) {
                1 -> {
                    var j = pt[p++]; var k = pt[p++]
                    ans[0] += (10000.0 * j + k) * sv
                    j = pt[p++]; k = pt[p++]
                    if (k != 0) ans[2] += (10000.0 * j + k) * cv
                }
                2 -> {
                    val j = pt[p++]; val k = pt[p++]
                    ans[0] += j * sv
                    ans[2] += k * cv
                }
                3 -> {
                    val j = pt[p++]; val k = pt[p++]
                    ans[1] += (10000.0 * j + k) * sv
                }
                4 -> {
                    val j = pt[p++]
                    ans[1] += j * sv
                }
            }
        }
    }

    private fun moon1() {
        sscc( 0, STR*D, 6 )
        sscc( 1, STR*M, 4 )
        sscc( 2, STR*MP, 4 )
        sscc( 3, STR*NF, 4 )
        moonpol[0] = 0.0
        moonpol[1] = 0.0
        moonpol[2] = 0.0
        chewm( LRT2, 25, 4, 2, moonpol )
        chewm( BT2, 12, 4, 4, moonpol )
        f = 18 * Ve - 16 * Ea
        g = STR*(f - MP )
        cg = cos(g)
        sg = sin(g)
        l = 6.367278 * cg + 12.747036 * sg
        l1 = 23123.70 * cg - 10570.02 * sg
        l2 = z[12] * cg + z[13] * sg
        moonpol[2] += 5.01 * cg + 2.72 * sg
        g = STR * (10.0*Ve - 3.0*Ea - MP)
        cg = cos(g)
        sg = sin(g)
        l += -0.253102 * cg + 0.503359 * sg
        l1 += 1258.46 * cg + 707.29 * sg
        l2 += z[14] * cg + z[15] * sg
        g = STR*(8.0*Ve - 13.0*Ea)
        cg = cos(g)
        sg = sin(g)
        l += -0.187231 * cg - 0.127481 * sg
        l1 += -319.87 * cg - 18.34 * sg
        l2 += z[16] * cg + z[17] * sg
        a = 4.0*Ea - 8.0*Ma + 3.0*Ju
        g = STR * a
        cg = cos(g)
        sg = sin(g)
        l += -0.866287 * cg + 0.248192 * sg
        l1 += 41.87 * cg + 1053.97 * sg
        l2 += z[18] * cg + z[19] * sg
        g = STR*(a - MP)
        cg = cos(g)
        sg = sin(g)
        l += -0.165009 * cg + 0.044176 * sg
        l1 += 4.67 * cg + 201.55 * sg
        g = STR*f
        cg = cos(g)
        sg = sin(g)
        l += 0.330401 * cg + 0.661362 * sg
        l1 += 1202.67 * cg - 555.59 * sg
        l2 += z[20] * cg + z[21] * sg
        g = STR*(f - 2.0*MP )
        cg = cos(g)
        sg = sin(g)
        l += 0.352185 * cg + 0.705041 * sg
        l1 += 1283.59 * cg - 586.43 * sg
        g = STR * (2.0*Ju - 5.0*Sa)
        cg = cos(g)
        sg = sin(g)
        l += -0.034700 * cg + 0.160041 * sg
        l2 += z[22] * cg + z[23] * sg
        g = STR * (SWELP - NF)
        cg = cos(g)
        sg = sin(g)
        l += 0.000116 * cg + 7.063040 * sg
        l1 += 298.8 * sg
        sg = sin( STR * M )
        l3 = z[24] * sg
        l4 = 0.0
        g = STR * (2.0*D - M)
        sg = sin(g)
        cg = cos(g)
        moonpol[2] += -0.2655 * cg * T
        g = STR * (M - MP)
        moonpol[2] += -0.1568 * cos( g ) * T
        g = STR * (M + MP)
        moonpol[2] += 0.1309 * cos( g ) * T
        g = STR * (2.0*(D + M) - MP)
        sg = sin(g)
        cg = cos(g)
        moonpol[2] += 0.5568 * cg * T
        l2 += moonpol[0]
        g = STR*(2.0*D - M - MP)
        moonpol[2] += -0.1910 * cos( g ) * T
        moonpol[1] *= T
        moonpol[2] *= T
        moonpol[0] = 0.0
        chewm( BT, 16, 4, 4, moonpol )
        chewm( LRT, 38, 4, 1, moonpol )
        g = STR*(f - MP - NF - 2355767.6)
        moonpol[1] += -1127.0 * sin(g)
        g = STR*(f - MP + NF - 235353.6)
        moonpol[1] += -1123.0 * sin(g)
        g = STR*(Ea + D + 51987.6)
        moonpol[1] += 1303.0 * sin(g)
        g = STR*SWELP
        moonpol[1] += 342.0 * sin(g)
        g = STR*(2.0*Ve - 3.0*Ea)
        cg = cos(g)
        sg = sin(g)
        l += -0.343550 * cg - 0.000276 * sg
        l1 += 105.90 * cg + 336.53 * sg
        g = STR*(f - 2.0*D)
        cg = cos(g)
        sg = sin(g)
        l += 0.074668 * cg + 0.149501 * sg
        l1 += 271.77 * cg - 124.20 * sg
        g = STR*(f - 2.0*D - MP)
        cg = cos(g)
        sg = sin(g)
        l += 0.073444 * cg + 0.147094 * sg
        l1 += 265.24 * cg - 121.16 * sg
        g = STR*(f + 2.0*D - MP)
        cg = cos(g)
        sg = sin(g)
        l += 0.072844 * cg + 0.145829 * sg
        l1 += 265.18 * cg - 121.29 * sg
        g = STR*(f + 2.0*(D - MP))
        cg = cos(g)
        sg = sin(g)
        l += 0.070201 * cg + 0.140542 * sg
        l1 += 255.36 * cg - 116.79 * sg
        g = STR*(Ea + D - NF)
        cg = cos(g)
        sg = sin(g)
        l += 0.288209 * cg - 0.025901 * sg
        l1 += -63.51 * cg - 240.14 * sg
        g = STR*(2.0*Ea - 3.0*Ju + 2.0*D - MP)
        cg = cos(g)
        sg = sin(g)
        l += 0.077865 * cg + 0.438460 * sg
        l1 += 210.57 * cg + 124.84 * sg
        g = STR*(Ea - 2.0*Ma)
        cg = cos(g)
        sg = sin(g)
        l += -0.216579 * cg + 0.241702 * sg
        l1 += 197.67 * cg + 125.23 * sg
        g = STR*(a + MP)
        cg = cos(g)
        sg = sin(g)
        l += -0.165009 * cg + 0.044176 * sg
        l1 += 4.67 * cg + 201.55 * sg
        g = STR*(a + 2.0*D - MP)
        cg = cos(g)
        sg = sin(g)
        l += -0.133533 * cg + 0.041116 * sg
        l1 += 6.95 * cg + 187.07 * sg
        g = STR*(a - 2.0*D + MP)
        cg = cos(g)
        sg = sin(g)
        l += -0.133430 * cg + 0.041079 * sg
        l1 += 6.28 * cg + 169.08 * sg
        g = STR*(3.0*Ve - 4.0*Ea)
        cg = cos(g)
        sg = sin(g)
        l += -0.175074 * cg + 0.003035 * sg
        l1 += 49.17 * cg + 150.57 * sg
        g = STR*(2.0*(Ea + D - MP) - 3.0*Ju + 213534.0)
        l1 += 158.4 * sin(g)
        l1 += moonpol[0]
        a = 0.1 * T
        moonpol[1] *= a
        moonpol[2] *= a
    }

    private fun moon2() {
        g = STR*(2*(Ea-Ju+D)-MP+648431.172)
        l += 1.14307 * sin(g)
        g = STR*(Ve-Ea+648035.568)
        l += 0.82155 * sin(g)
        g = STR*(3*(Ve-Ea)+2*D-MP+647933.184)
        l += 0.64371 * sin(g)
        g = STR*(Ea-Ju+4424.04)
        l += 0.63880 * sin(g)
        g = STR*(SWELP + MP - NF + 4.68)
        l += 0.49331 * sin(g)
        g = STR*(SWELP - MP - NF + 4.68)
        l += 0.4914 * sin(g)
        g = STR*(SWELP+NF+2.52)
        l += 0.36061 * sin(g)
        g = STR*(2.0*Ve - 2.0*Ea + 736.2)
        l += 0.30154 * sin(g)
        g = STR*(2.0*Ea - 3.0*Ju + 2.0*D - 2.0*MP + 36138.2)
        l += 0.28282 * sin(g)
        g = STR*(2.0*Ea - 2.0*Ju + 2.0*D - 2.0*MP + 311.0)
        l += 0.24516 * sin(g)
        g = STR*(Ea - Ju - 2.0*D + MP + 6275.88)
        l += 0.21117 * sin(g)
        g = STR*(2.0*(Ea - Ma) - 846.36)
        l += 0.19444 * sin(g)
        g = STR*(2.0*(Ea - Ju) + 1569.96)
        l -= 0.18457 * sin(g)
        g = STR*(2.0*(Ea - Ju) - MP - 55.8)
        l += 0.18256 * sin(g)
        g = STR*(Ea - Ju - 2.0*D + 6490.08)
        l += 0.16499 * sin(g)
        g = STR*(Ea - 2.0*Ju - 212378.4)
        l += 0.16427 * sin(g)
        g = STR*(2.0*(Ve - Ea - D) + MP + 1122.48)
        l += 0.16088 * sin(g)
        g = STR*(Ve - Ea - MP + 32.04)
        l -= 0.15350 * sin(g)
        g = STR*(Ea - Ju - MP + 4488.88)
        l += 0.14346 * sin(g)
        g = STR*(2.0*(Ve - Ea + D) - MP - 8.64)
        l += 0.13594 * sin(g)
        g = STR*(2.0*(Ve - Ea - D) + 1319.76)
        l += 0.13432 * sin(g)
        g = STR*(Ve - Ea - 2.0*D + MP - 56.16)
        l -= 0.13122 * sin(g)
        g = STR*(Ve - Ea + MP + 54.36)
        l -= 0.12722 * sin(g)
        g = STR*(3.0*(Ve - Ea) - MP + 433.8)
        l += 0.12539 * sin(g)
        g = STR*(Ea - Ju + MP + 4002.12)
        l += 0.10994 * sin(g)
        g = STR*(20.0*Ve - 21.0*Ea - 2.0*D + MP - 317511.72)
        l += 0.10652 * sin(g)
        g = STR*(26.0*Ve - 29.0*Ea - MP + 270002.52)
        l += 0.10490 * sin(g)
        g = STR*(3.0*Ve - 4.0*Ea + D - MP - 322765.56)
        l += 0.10386 * sin(g)
        g = STR*(SWELP+648002.556)
        B = 8.04508 * sin(g)
        g = STR*(Ea+D+996048.252)
        B += 1.51021 * sin(g)
        g = STR*(f - MP + NF + 95554.332)
        B += 0.63037 * sin(g)
        g = STR*(f - MP - NF + 95553.792)
        B += 0.63014 * sin(g)
        g = STR*(SWELP - MP + 2.9)
        B += 0.45587 * sin(g)
        g = STR*(SWELP + MP + 2.5)
        B += -0.41573 * sin(g)
        g = STR*(SWELP - 2.0*NF + 3.2)
        B += 0.32623 * sin(g)
        g = STR*(SWELP - 2.0*D + 2.5)
        B += 0.29855 * sin(g)
    }

    private fun moon3() {
        moonpol[0] = 0.0
        chewm( LR, 118, 4, 1, moonpol )
        chewm( MB, 77, 4, 3, moonpol )
        l += (((l4 * T + l3) * T + l2) * T + l1) * T * 1.0e-5
        moonpol[0] = SWELP + l + 1.0e-4 * moonpol[0]
        moonpol[1] = 1.0e-4 * moonpol[1] + B
        moonpol[2] = 1.0e-4 * moonpol[2] + 385000.52899
    }

    private fun moon4() {
        moonpol[2] /= (AUNIT / 1000.0)
        moonpol[0] = STR * mods3600( moonpol[0] )
        moonpol[1] = STR * moonpol[1]
        B = moonpol[1]
    }

    private fun mean_elements() {
        val fracT = T % 1.0
        M = mods3600(129600000.0 * fracT - 3418.961646 * T + 1287104.76154)
        M += (((((((( 1.62e-20 * T - 1.0390e-17 ) * T - 3.83508e-15 ) * T + 4.237343e-13 ) * T + 8.8555011e-11 ) * T - 4.77258489e-8 ) * T - 1.1297037031e-5 ) * T + 1.4732069041e-4 ) * T - 0.552891801772 ) * T2
        NF = mods3600(1739232000.0 * fracT + 295263.0983 * T - 2.079419901760e-01 * T + 335779.55755)
        MP = mods3600(1717200000.0 * fracT + 715923.4728 * T - 2.035946368532e-01 * T + 485868.28096)
        D = mods3600(1601856000.0 * fracT + 1105601.4603 * T + 3.962893294503e-01 * T + 1072260.73512)
        SWELP = mods3600(1731456000.0 * fracT + 1108372.83264 * T - 6.784914260953e-01 * T + 785939.95571)
        NF += ((z[2]*T + z[1])*T + z[0])*T2
        MP += ((z[5]*T + z[4])*T + z[3])*T2
        D += ((z[8]*T + z[7])*T + z[6])*T2
        SWELP += ((z[11]*T + z[10])*T + z[9])*T2
    }

    private fun mean_elements_pl() {
        Ve = mods3600( 210664136.4335482 * T + 655127.283046 )
        Ve += (((((((( -9.36e-023 * T - 1.95e-20 ) * T + 6.097e-18 ) * T + 4.43201e-15 ) * T + 2.509418e-13 ) * T - 3.0622898e-10 ) * T - 2.26602516e-9 ) * T - 1.4244812531e-5 ) * T + 0.005871373088 ) * T2
        Ea = mods3600( 129597742.26669231 * T + 361679.214649 )
        Ea += (((((((( -1.16e-22 * T + 2.976e-19 ) * T + 2.8460e-17 ) * T - 1.08402e-14 ) * T - 1.226182e-12 ) * T + 1.7228268e-10 ) * T + 1.515912254e-7 ) * T + 8.863982531e-6 ) * T - 2.0199859001e-2 ) * T2
        Ma = mods3600( 68905077.59284 * T + 1279559.78866 )
        Ma += (-1.043e-5*T + 9.38012e-3)*T2
        Ju = mods3600( 10925660.428608 * T + 123665.342120 )
        Ju += (1.543273e-5*T - 3.06037836351e-1)*T2
        Sa = mods3600( 4399609.65932 * T + 180278.89694 )
        Sa += (( 4.475946e-8*T - 6.874806e-5 ) * T + 7.56161437443e-1)*T2
    }

    private companion object {
        const val STR = 4.8481368110953599359e-6
        const val J2000 = 2451545.0
        const val AUNIT = 1.49597870700e+11
    }
}
