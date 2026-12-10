package org.sanatan.core.i18n

import org.sanatan.core.panchang.MuhuratKind
import org.sanatan.core.panchang.Paksha
import org.sanatan.core.panchang.Tithi

enum class Lang { EN, HI }

/** Panchang terms in English transliteration and Hindi (Devanagari). Hindi needs native review. */
object Names {
    private val TITHI_EN = listOf("Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami", "Shashthi", "Saptami", "Ashtami",
        "Navami", "Dashami", "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima", "Amavasya")
    private val TITHI_HI = listOf("प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पंचमी", "षष्ठी", "सप्तमी", "अष्टमी",
        "नवमी", "दशमी", "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "पूर्णिमा", "अमावस्या")
    private val NAK_EN = listOf("Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashirsha", "Ardra", "Punarvasu", "Pushya",
        "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha",
        "Anuradha", "Jyeshtha", "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta",
        "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati")
    private val NAK_HI = listOf("अश्विनी", "भरणी", "कृत्तिका", "रोहिणी", "मृगशिरा", "आर्द्रा", "पुनर्वसु", "पुष्य",
        "आश्लेषा", "मघा", "पूर्वा फाल्गुनी", "उत्तरा फाल्गुनी", "हस्त", "चित्रा", "स्वाती", "विशाखा",
        "अनुराधा", "ज्येष्ठा", "मूल", "पूर्वाषाढ़ा", "उत्तराषाढ़ा", "श्रवण", "धनिष्ठा",
        "शतभिषा", "पूर्वा भाद्रपद", "उत्तरा भाद्रपद", "रेवती")
    private val YOGA_EN = listOf("Vishkambha", "Priti", "Ayushman", "Saubhagya", "Shobhana", "Atiganda", "Sukarma", "Dhriti",
        "Shula", "Ganda", "Vriddhi", "Dhruva", "Vyaghata", "Harshana", "Vajra", "Siddhi", "Vyatipata",
        "Variyana", "Parigha", "Shiva", "Siddha", "Sadhya", "Shubha", "Shukla", "Brahma", "Indra", "Vaidhriti")
    private val YOGA_HI = listOf("विष्कम्भ", "प्रीति", "आयुष्मान", "सौभाग्य", "शोभन", "अतिगण्ड", "सुकर्मा", "धृति",
        "शूल", "गण्ड", "वृद्धि", "ध्रुव", "व्याघात", "हर्षण", "वज्र", "सिद्धि", "व्यतीपात",
        "वरीयान", "परिघ", "शिव", "सिद्ध", "साध्य", "शुभ", "शुक्ल", "ब्रह्म", "इन्द्र", "वैधृति")
    private val KARANA_EN = listOf("Bava", "Balava", "Kaulava", "Taitila", "Garaja", "Vanija", "Vishti (Bhadra)",
        "Shakuni", "Chatushpada", "Naga", "Kimstughna")
    private val KARANA_HI = listOf("बव", "बालव", "कौलव", "तैतिल", "गर", "वणिज", "विष्टि (भद्रा)",
        "शकुनि", "चतुष्पद", "नाग", "किंस्तुघ्न")
    private val MONTH_EN = listOf("Chaitra", "Vaishakha", "Jyeshtha", "Ashadha", "Shravana", "Bhadrapada", "Ashvin",
        "Kartika", "Margashirsha", "Pausha", "Magha", "Phalguna")
    private val MONTH_HI = listOf("चैत्र", "वैशाख", "ज्येष्ठ", "आषाढ़", "श्रावण", "भाद्रपद", "आश्विन",
        "कार्तिक", "मार्गशीर्ष", "पौष", "माघ", "फाल्गुन")
    private val VARA_EN = listOf("Ravivara", "Somavara", "Mangalavara", "Budhavara", "Guruvara", "Shukravara", "Shanivara")
    private val VARA_HI = listOf("रविवार", "सोमवार", "मंगलवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार")
    private val RASHI_EN = listOf("Mesha", "Vrishabha", "Mithuna", "Karka", "Simha", "Kanya", "Tula", "Vrishchika",
        "Dhanu", "Makara", "Kumbha", "Meena")
    private val RASHI_HI = listOf("मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या", "तुला", "वृश्चिक", "धनु", "मकर", "कुम्भ", "मीन")

    fun tithi(t: Tithi, l: Lang): String {
        val i = if (t.number == 30) 15 else (t.inPaksha - 1)
        return if (l == Lang.HI) TITHI_HI[i] else TITHI_EN[i]
    }
    fun paksha(p: Paksha, l: Lang) = when (l) {
        Lang.EN -> if (p == Paksha.SHUKLA) "Shukla" else "Krishna"
        Lang.HI -> if (p == Paksha.SHUKLA) "शुक्ल" else "कृष्ण"
    }
    fun pakshaShort(p: Paksha, l: Lang) = when (l) {
        Lang.EN -> if (p == Paksha.SHUKLA) "S" else "K"
        Lang.HI -> if (p == Paksha.SHUKLA) "शु" else "कृ"
    }
    fun nakshatra(i: Int, l: Lang) = if (l == Lang.HI) NAK_HI[i] else NAK_EN[i]
    fun yoga(i: Int, l: Lang) = if (l == Lang.HI) YOGA_HI[i] else YOGA_EN[i]
    fun karana(i: Int, l: Lang) = if (l == Lang.HI) KARANA_HI[i] else KARANA_EN[i]
    fun month(i: Int, l: Lang) = if (l == Lang.HI) MONTH_HI[i] else MONTH_EN[i]
    fun vara(i: Int, l: Lang) = if (l == Lang.HI) VARA_HI[i] else VARA_EN[i]
    fun rashi(i: Int, l: Lang) = if (l == Lang.HI) RASHI_HI[i] else RASHI_EN[i]
    fun adhik(l: Lang) = if (l == Lang.HI) "अधिक" else "Adhik"

    fun muhurat(k: MuhuratKind, l: Lang): String = when (k) {
        MuhuratKind.BRAHMA_MUHURTA -> if (l == Lang.HI) "ब्रह्म मुहूर्त" else "Brahma Muhurta"
        MuhuratKind.ABHIJIT -> if (l == Lang.HI) "अभिजित मुहूर्त" else "Abhijit Muhurta"
        MuhuratKind.VIJAYA -> if (l == Lang.HI) "विजय मुहूर्त" else "Vijaya Muhurta"
        MuhuratKind.GODHULI -> if (l == Lang.HI) "गोधूलि मुहूर्त" else "Godhuli Muhurta"
        MuhuratKind.RAHU_KAAL -> if (l == Lang.HI) "राहु काल" else "Rahu Kaal"
        MuhuratKind.YAMAGANDA -> if (l == Lang.HI) "यमगण्ड" else "Yamaganda"
        MuhuratKind.GULIKA -> if (l == Lang.HI) "गुलिक काल" else "Gulika Kaal"
        MuhuratKind.DUR_MUHURTA -> if (l == Lang.HI) "दुर्मुहूर्त" else "Dur Muhurta"
        MuhuratKind.VARJYAM -> if (l == Lang.HI) "वर्ज्यम" else "Varjyam"
    }

    private const val DEVANAGARI_ZERO = '०'
    fun devanagariDigits(s: String) = buildString { for (c in s) append(if (c in '0'..'9') DEVANAGARI_ZERO + (c - '0') else c) }
}
