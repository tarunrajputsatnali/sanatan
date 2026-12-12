package org.sanatan.core

import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Every monthly vrat date of 2026 and 2027 for New Delhi, as month and day, compared with Drik
 * Panchang (New Delhi) on 12 Dec 2026. A day that a named festival takes (such as Guru Purnima,
 * Diwali or Maha Shivaratri) is listed under the festival and so is absent here.
 */
class MonthlyVratDatesTest {
    private val fe = FestivalEngine(PanchangEngine(Place("New Delhi", 28.6356, 77.2244, "Asia/Kolkata")))

    private fun check(year: Int, vararg rows: Pair<String, String>) {
        for ((id, expected) in rows) {
            val got = fe.year(year).filter { it.id == id }.joinToString(" ") {
                it.date.monthNumber.toString().padStart(2, '0') + it.date.dayOfMonth.toString().padStart(2, '0')
            }
            assertEquals(expected, got, "$id $year")
        }
    }

    @Test fun monthly2026() = check(
        2026,
        "ekadashi" to "0114 0129 0213 0227 0315 0329 0413 0427 0513 0527 0611 0625 0710 0725 0809 0823 0907 0922 1006 1022 1105 1120 1204 1220",
        "purnima" to "0201 0401 0530 0629 0827 0926 1223",
        "amavasya" to "0217 0319 0417 0516 0615 0714 0911 1109 1208",
        "pradosh" to "0101 0116 0130 0214 0301 0316 0330 0415 0428 0514 0528 0612 0627 0712 0726 0810 0825 0908 0924 1008 1023 1106 1122 1206 1221",
        "sankashti" to "0106 0205 0306 0405 0505 0603 0703 0802 0831 0929 1029 1127 1226",
        "masik_shivaratri" to "0116 0317 0415 0515 0613 0712 0811 0909 1008 1107 1207",
        "vinayaka" to "0122 0221 0322 0420 0520 0618 0717 0816 0914 1014 1113 1213",
        "kalashtami" to "0110 0209 0311 0410 0509 0608 0707 0805 0904 1003 1101 1230",
        "skanda_shashthi" to "0124 0222 0324 0422 0521 0619 0719 0817 0916 1016 1115 1215",
        "masik_durgashtami" to "0126 0224 0424 0523 0622 0721 0820 0919 1117 1217",
        "sankranti" to "0213 0315 0414 0515 0615 0716 0817 0917 1017 1116 1216",
    )

    @Test fun monthly2027() = check(
        2027,
        "ekadashi" to "0103 0118 0202 0217 0304 0318 0402 0417 0502 0516 0601 0614 0630 0714 0729 0812 0828 0911 0926 1011 1025 1110 1124 1209 1223",
        "purnima" to "0220 0322 0420 0618 0816 0915 1015 1113 1213",
        "amavasya" to "0107 0308 0406 0506 0604 0704 0831 0930 1128 1227",
        "pradosh" to "0105 0120 0203 0218 0305 0320 0404 0418 0503 0517 0602 0616 0701 0715 0731 0814 0829 0913 0927 1012 1027 1111 1125 1211 1225",
        "sankashti" to "0125 0224 0325 0424 0523 0622 0722 0820 0919 1018 1117 1216",
        "masik_shivaratri" to "0105 0204 0405 0504 0603 0702 0731 0830 0928 1027 1126 1225",
        "vinayaka" to "0111 0210 0312 0410 0509 0608 0707 0805 0904 1003 1102 1202 1231",
        "kalashtami" to "0129 0228 0329 0428 0528 0627 0726 0824 0923 1022 1220",
        "skanda_shashthi" to "0113 0212 0313 0412 0511 0609 0708 0807 0905 1005 1104 1203",
        "masik_durgashtami" to "0116 0214 0316 0513 0611 0711 0809 0908 1106 1206",
        "sankranti" to "0213 0315 0414 0515 0615 0717 0817 0917 1018 1117 1216",
    )
}
