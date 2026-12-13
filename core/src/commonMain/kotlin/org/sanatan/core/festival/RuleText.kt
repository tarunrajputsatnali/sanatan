package org.sanatan.core.festival

import org.sanatan.core.i18n.Lang
import org.sanatan.core.i18n.Names
import org.sanatan.core.panchang.PanchangEngine.Kala
import org.sanatan.core.panchang.Tithi

/** Hindi wording of a festival rule, built from the rule itself (North Indian month names). */
object RuleText {
    private fun kala(k: Kala) = when (k) {
        Kala.ARUNODAYA -> "अरुणोदय"
        Kala.SUNRISE -> "सूर्योदय"
        Kala.PURVAHNA -> "पूर्वाह्न"
        Kala.MADHYAHNA -> "मध्याह्न"
        Kala.APARAHNA -> "अपराह्न"
        Kala.SUNSET -> "सूर्यास्त"
        Kala.PRADOSH -> "प्रदोष काल"
        Kala.NISHITA -> "निशीथ काल (मध्यरात्रि)"
        Kala.MOONRISE -> "चंद्रोदय"
    }

    /** "मार्गशीर्ष कृष्ण अष्टमी" for an Amanta month index and tithi 1..30. */
    fun lunarDate(amantaMonth: Int, tithi: Int): String {
        val krishna = tithi > 15
        val m = Names.month(if (krishna) (amantaMonth + 1) % 12 else amantaMonth, Lang.HI)
        return when (tithi) {
            15 -> "$m पूर्णिमा"
            30 -> "$m अमावस्या"
            else -> "$m ${if (krishna) "कृष्ण" else "शुक्ल"} ${Names.tithi(Tithi(tithi), Lang.HI)}"
        }
    }

    private fun nameOf(id: String) = Catalog.festivals.firstOrNull { it.id == id }?.nameHi ?: id

    private fun describe(r: Rule): String = when (r) {
        is LunarRule -> "${lunarDate(r.month, r.tithi)}, ${kala(r.kala)} के समय व्याप्त तिथि के दिन" + when (r.special) {
            Special.HOLIKA -> "; भद्रा से बचते हुए, यदि पूर्णिमा अगले दिन के प्रदोष में भी हो"
            Special.RAKHI -> "; भद्रा से बचते हुए"
            Special.JANMASHTAMI -> "; अगले दिन सूर्योदय पर अष्टमी और मध्यरात्रि में रोहिणी हो तो अगला दिन (स्मार्त)"
            Special.AKSHAYA -> "; सूर्योदय के बाद तीन मुहूर्त से कम रहे तो पिछले दिन"
            Special.ADHIK -> "; अधिक मास वाले वर्ष में अधिक मास में"
            Special.NONE -> ""
        }
        is SolarRule -> "सूर्य के ${Names.rashi(r.sign, Lang.HI)} राशि में प्रवेश के दिन" + when (r.day) {
            SolarDay.ENTRY -> ""
            SolarDay.AFTER_SUNSET -> "; प्रवेश सूर्यास्त के बाद हो तो अगले दिन"
            SolarDay.AFTER_SUNRISE -> "; प्रवेश सूर्योदय के बाद हो तो अगले दिन"
        }
        is OffsetRule -> when {
            r.days == 0 -> "${nameOf(r.baseId)} के दिन"
            r.days == -1 -> "${nameOf(r.baseId)} से एक दिन पहले"
            r.days == 1 -> "${nameOf(r.baseId)} के अगले दिन"
            r.days < 0 -> "${nameOf(r.baseId)} से ${-r.days} दिन पहले"
            else -> "${nameOf(r.baseId)} के ${r.days} दिन बाद"
        }
        is PeriodRule -> "${describe(r.start)} से ${describe(r.end)} तक"
    }

    fun hindi(f: Festival): String = describe(f.rule) + "।"
}
