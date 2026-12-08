package org.sanatan.core.festival

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.PanchangEngine.Kala
import org.sanatan.core.panchang.Tithi
import org.sanatan.core.panchang.jdToInstant
import kotlin.math.floor
import kotlin.time.Instant

/** Recurring observance types, used for "remind me every ..." rules. */
enum class RecurringType {
    EKADASHI, PURNIMA, AMAVASYA, PRADOSH, SANKASHTI, VINAYAKA, MASIK_SHIVARATRI, SANKRANTI, PANCHAK,
    KALASHTAMI, SKANDA_SHASHTHI, MASIK_DURGASHTAMI,
}

/** One dated observance in one place. */
data class Observance(
    /** Stable key, unique per occurrence, e.g. "diwali@2026-11-08". */
    val key: String,
    /** Catalog id, or the recurring type name in lower case. */
    val id: String,
    val recurring: RecurringType?,
    val category: Category,
    val nameEn: String,
    val nameHi: String,
    val aboutEn: String,
    val aboutHi: String,
    val ruleEn: String,
    val date: LocalDate,
    val endDate: LocalDate? = null,
    /** Span of the tithi (or period) that sets this date, when meaningful. */
    val start: Instant? = null,
    val end: Instant? = null,
    /** Ekadashi only: window to break the fast on the next day. */
    val paranaStart: Instant? = null,
    val paranaEnd: Instant? = null,
    /** A smaller observance: listed, but shown lighter and without dots, marks or notifications. */
    val minor: Boolean = false,
    /** Hindi wording of [ruleEn]. */
    val ruleHi: String = "",
)

/**
 * Applies the festival rules to the Panchang of one place. Results are cached per year.
 * Not thread safe (shares the engine).
 */
class FestivalEngine(private val engine: PanchangEngine) {
    private val tithiCache = HashMap<Pair<LocalDate, Kala>, Int?>()
    private val yearCache = HashMap<Int, List<Observance>>()

    private fun tithiAtKala(d: LocalDate, k: Kala): Int? = tithiCache.getOrPut(d to k) {
        engine.kalaTime(d, k)?.let { engine.tithiAt(it).number }
    }

    private fun days(from: LocalDate, to: LocalDate): Sequence<LocalDate> =
        generateSequence(from) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= to }

    private fun prevTithi(t: Int) = if (t == 1) 30 else t - 1
    private fun nextTithi(t: Int) = if (t == 30) 1 else t + 1

    /**
     * Days in [from]..[to] observing [tithi] at [kala]: the first day it prevails at the kala, or,
     * when it never does (kshaya), the day it runs through.
     */
    fun matchDays(tithi: Int, kala: Kala, from: LocalDate, to: LocalDate): List<LocalDate> {
        val out = ArrayList<LocalDate>()
        var prev = tithiAtKala(from.minus(DatePeriod(days = 1)), kala)
        for (d in days(from, to)) {
            val cur = tithiAtKala(d, kala) ?: continue
            if (cur == tithi && prev != tithi) out += d
            else if (cur == nextTithi(tithi) && prev == prevTithi(tithi)) {
                // Kshaya at this kala: a sunrise-based tithi belongs to the day it starts on.
                out += if (kala == Kala.SUNRISE || kala == Kala.ARUNODAYA) d.minus(DatePeriod(days = 1)) else d
            }
            prev = cur
        }
        return out
    }

    private fun monthOk(d: LocalDate, rule: LunarRule): Boolean {
        val t = engine.kalaTime(d, rule.kala) ?: engine.kalaTime(d, Kala.SUNRISE)!!
        // Name the month at the middle of the rule's tithi, so that kshaya days and day boundaries
        // are named correctly. The middle is 6 degrees (about half a day) from either end, so the
        // Moon's mean rate is close enough to find it.
        val e = engine.elongation(t)
        var d = ((rule.tithi - 0.5) * 12.0 - e) % 360.0
        if (d > 180) d -= 360 else if (d < -180) d += 360
        val mid = t + d / 12.19
        val m = engine.lunarMonthAt(mid)
        return m.amantaIndex == rule.month && !m.adhik
    }

    private fun lunarDates(rule: LunarRule, year: Int): List<LocalDate> {
        val from = LocalDate(year, 1, 1)
        val to = LocalDate(year, 12, 31)
        return matchDays(rule.tithi, rule.kala, from.minus(DatePeriod(days = 3)), to.plus(DatePeriod(days = 3)))
            .filter { monthOk(it, rule) }
            .map { applySpecial(it, rule) }
            .filter { it.year == year }
            .distinct()
    }

    private fun applySpecial(d: LocalDate, rule: LunarRule): LocalDate {
        val next = d.plus(DatePeriod(days = 1))
        return when (rule.special) {
            Special.NONE -> d
            Special.HOLIKA -> {
                val pd = engine.kalaTime(d, Kala.PRADOSH)!!
                if (engine.isBhadra(pd) && tithiAtKala(next, Kala.PRADOSH) == rule.tithi) next else d
            }
            Special.RAKHI -> {
                val ap = engine.kalaTime(d, Kala.APARAHNA)!!
                val f = engine.frame(next)
                if (engine.isBhadra(ap) && engine.tithiAt(f.sunrise + f.day * 3 / 15).number == rule.tithi) next else d
            }
            Special.JANMASHTAMI -> {
                val rohini = 3
                val nishita = engine.kalaTime(d, Kala.NISHITA)!!
                val nextNishita = engine.kalaTime(next, Kala.NISHITA)!!
                if (engine.nakshatraAt(nishita) != rohini &&
                    tithiAtKala(next, Kala.SUNRISE) == rule.tithi &&
                    engine.nakshatraAt(nextNishita) == rohini
                ) next else d
            }
        }
    }

    private fun solarDate(sign: Int, year: Int): Pair<LocalDate, Double> {
        val jan1 = engine.localMidnightJd(LocalDate(year, 1, 1))
        var t = engine.sankranti(sign, jan1 - 1)
        if (engine.localDate(t).year < year) t = engine.sankranti(sign, t + 300)
        var d = engine.localDate(t)
        if (t > engine.frame(d).sunset) d = d.plus(DatePeriod(days = 1))
        return d to t
    }

    private fun ruleDates(rule: Rule, year: Int): List<LocalDate> = when (rule) {
        is LunarRule -> lunarDates(rule, year)
        is SolarRule -> listOf(solarDate(rule.sign, year).first)
        is OffsetRule -> {
            val base = Catalog.byId.getValue(rule.baseId).rule
            (ruleDates(base, year - 1) + ruleDates(base, year) + ruleDates(base, year + 1))
                .map { it.plus(DatePeriod(days = rule.days)) }.filter { it.year == year }
        }
        is PeriodRule -> ruleDates(rule.start, year)
    }

    private fun span(d: LocalDate, kala: Kala): Pair<Instant, Instant>? {
        val t = engine.kalaTime(d, kala) ?: return null
        return jdToInstant(engine.tithiStart(t)) to jdToInstant(engine.tithiEnd(t))
    }

    private fun catalogObservances(year: Int): List<Observance> {
        val out = ArrayList<Observance>()
        for (fest in Catalog.festivals) {
            for (d in ruleDates(fest.rule, year)) {
                var endDate: LocalDate? = null
                if (fest.rule is PeriodRule) {
                    endDate = (ruleDates(fest.rule.end, year) + ruleDates(fest.rule.end, year + 1))
                        .filter { it >= d }.minOrNull()
                }
                val tspan = (fest.rule as? LunarRule)?.let { span(d, it.kala) }
                out += Observance(
                    key = "${fest.id}@$d", id = fest.id, recurring = null, category = fest.category,
                    nameEn = fest.nameEn, nameHi = fest.nameHi, aboutEn = fest.aboutEn, aboutHi = fest.aboutHi,
                    ruleEn = fest.ruleEn, ruleHi = RuleText.hindi(fest), date = d, endDate = endDate,
                    start = tspan?.first, end = tspan?.second,
                )
            }
        }
        return out
    }

    private fun recurring(year: Int): List<Observance> {
        val from = LocalDate(year, 1, 1)
        val to = LocalDate(year, 12, 31)
        val out = ArrayList<Observance>()
        fun monthOf(d: LocalDate, k: Kala) = engine.lunarMonthAt(engine.kalaTime(d, k) ?: engine.kalaTime(d, Kala.SUNRISE)!!)
        fun add(type: RecurringType, d: LocalDate, en: String, hi: String, aboutEn: String, aboutHi: String, rule: String, k: Kala,
                parana: Pair<Instant, Instant>? = null, minor: Boolean = false) {
            val ruleHi = RULE_HI[rule] ?: ""
            val s = span(d, k)
            out += Observance("${type.name.lowercase()}@$d", type.name.lowercase(), type, Category.VRAT, en, hi, aboutEn, aboutHi, rule, d,
                start = s?.first, end = s?.second, paranaStart = parana?.first, paranaEnd = parana?.second, minor = minor, ruleHi = ruleHi)
        }
        // Ekadashi (Smarta: Ekadashi at sunrise; the first day if it holds at two sunrises).
        for (t in intArrayOf(11, 26)) for (d in matchDays(t, Kala.SUNRISE, from, to)) {
            val m = monthOf(d, Kala.SUNRISE)
            val names = if (m.adhik) Catalog.EKADASHI_EN[12] else Catalog.EKADASHI_EN[m.amantaIndex]
            val namesHi = if (m.adhik) Catalog.EKADASHI_HI[12] else Catalog.EKADASHI_HI[m.amantaIndex]
            val en = if (t == 11) names.first else names.second
            val hi = if (t == 11) namesHi.first else namesHi.second
            add(RecurringType.EKADASHI, d, "$en Ekadashi", "$hi एकादशी",
                "Fast for Vishnu from sunrise, broken on the next day within the parana time.",
                "सूर्योदय से भगवान विष्णु का व्रत, अगले दिन पारण समय में खोला जाता है।",
                "Ekadashi at sunrise (Smarta).", Kala.SUNRISE, parana(d))
        }
        // Purnima and Amavasya carry their month name, North Indian style (e.g. "Paush Purnima").
        for (d in matchDays(15, Kala.PRADOSH, from, to)) {
            val m = monthOf(d, Kala.PRADOSH)
            val (en, hi) = monthName(m.amantaIndex, m.adhik)
            add(RecurringType.PURNIMA, d, "$en Purnima", "$hi पूर्णिमा",
                "Full moon fast and Satyanarayan puja in many homes; holy dip and charity.",
                "पूर्णिमा का व्रत, कई घरों में सत्यनारायण पूजा; स्नान और दान।",
                "Purnima prevailing in the evening.", Kala.PRADOSH)
        }
        for (d in matchDays(30, Kala.SUNRISE, from, to)) {
            val m = monthOf(d, Kala.SUNRISE)
            val (mEn, mHi) = monthName(if (m.adhik) m.amantaIndex else (m.amantaIndex + 1) % 12, m.adhik)
            val w = (d.dayOfWeek.ordinal + 1) % 7
            val (en, hi) = when (w) {
                1 -> "Somvati Amavasya ($mEn)" to "सोमवती अमावस्या ($mHi)"
                6 -> "Shani Amavasya ($mEn)" to "शनि अमावस्या ($mHi)"
                else -> "$mEn Amavasya" to "$mHi अमावस्या"
            }
            add(RecurringType.AMAVASYA, d, en, hi,
                "New moon day for ancestor offerings and charity.", "पितरों के तर्पण और दान का दिन।",
                "Amavasya at sunrise; the month is named the North Indian way.", Kala.SUNRISE)
        }
        for (d in matchDays(23, Kala.NISHITA, from, to)) {
            if (monthOf(d, Kala.NISHITA).let { it.amantaIndex == 7 && !it.adhik }) continue // Kalabhairav Jayanti instead
            add(RecurringType.KALASHTAMI, d, "Kalashtami", "कालाष्टमी",
                "Monthly worship of Kala Bhairav on Krishna Ashtami.", "कृष्ण अष्टमी को काल भैरव की मासिक पूजा।",
                "Krishna Ashtami prevailing at midnight.", Kala.NISHITA, minor = true)
        }
        for (d in matchDays(6, Kala.SUNRISE, from, to)) add(RecurringType.SKANDA_SHASHTHI, d, "Skanda Shashthi", "स्कंद षष्ठी",
            "Monthly fast for Lord Kartikeya (Skanda, Murugan).", "भगवान कार्तिकेय (स्कंद) का मासिक व्रत।",
            "Shukla Shashthi at sunrise.", Kala.SUNRISE, minor = true)
        for (d in matchDays(8, Kala.SUNRISE, from, to)) {
            if (monthOf(d, Kala.SUNRISE).let { !it.adhik && (it.amantaIndex == 6 || it.amantaIndex == 0) }) continue // Navratri Ashtami
            add(RecurringType.MASIK_DURGASHTAMI, d, "Masik Durgashtami", "मासिक दुर्गाष्टमी",
                "Monthly fast for Goddess Durga on Shukla Ashtami.", "शुक्ल अष्टमी को माँ दुर्गा का मासिक व्रत।",
                "Shukla Ashtami at sunrise.", Kala.SUNRISE, minor = true)
        }
        val pradoshEn = listOf("Ravi Pradosh", "Som Pradosh", "Bhauma Pradosh", "Budha Pradosh", "Guru Pradosh", "Shukra Pradosh", "Shani Pradosh")
        val pradoshHi = listOf("रवि प्रदोष", "सोम प्रदोष", "भौम प्रदोष", "बुध प्रदोष", "गुरु प्रदोष", "शुक्र प्रदोष", "शनि प्रदोष")
        for (t in intArrayOf(13, 28)) for (d in matchDays(t, Kala.PRADOSH, from, to)) {
            val w = d.dayOfWeek.ordinal.let { (it + 1) % 7 }
            add(RecurringType.PRADOSH, d, "${pradoshEn[w]} Vrat", "${pradoshHi[w]} व्रत",
                "Shiva worship at dusk on Trayodashi.", "त्रयोदशी को संध्या समय शिव पूजा।",
                "Trayodashi prevailing at pradosh (after sunset).", Kala.PRADOSH)
        }
        for (d in matchDays(19, Kala.MOONRISE, from, to)) add(RecurringType.SANKASHTI, d, "Sankashti Chaturthi", "संकष्टी चतुर्थी",
            "Ganesha fast broken after moonrise.", "गणेश जी का व्रत, चंद्रोदय के बाद खोला जाता है।",
            "Krishna Chaturthi prevailing at moonrise.", Kala.MOONRISE)
        for (d in matchDays(4, Kala.MADHYAHNA, from, to)) add(RecurringType.VINAYAKA, d, "Vinayaka Chaturthi", "विनायक चतुर्थी",
            "Monthly Ganesha worship at midday.", "मासिक गणेश पूजा, मध्याह्न में।",
            "Shukla Chaturthi at midday.", Kala.MADHYAHNA)
        for (d in matchDays(29, Kala.NISHITA, from, to)) {
            if (monthOf(d, Kala.NISHITA).let { it.amantaIndex == 10 && !it.adhik }) continue // Maha Shivaratri instead
            add(RecurringType.MASIK_SHIVARATRI, d, "Masik Shivaratri", "मासिक शिवरात्रि",
                "Monthly night of Shiva.", "भगवान शिव की मासिक रात्रि।",
                "Krishna Chaturdashi at midnight.", Kala.NISHITA)
        }
        for (sign in 0..11) {
            if (sign == 9) continue // Makar Sankranti is in the catalog
            val (d, t) = solarDate(sign, year)
            out += Observance("sankranti@$d", "sankranti", RecurringType.SANKRANTI, Category.SANKRANTI,
                "${Catalog.SIGN_EN[sign]} Sankranti", "${Catalog.SIGN_HI[sign]} संक्रांति",
                "The Sun enters ${Catalog.SIGN_EN[sign]}.", "सूर्य का ${Catalog.SIGN_HI[sign]} राशि में प्रवेश।",
                "Day of the Sun's sidereal ingress; the next day if after sunset.", d, start = jdToInstant(t), end = jdToInstant(t),
                ruleHi = "सूर्य के राशि प्रवेश का दिन; प्रवेश सूर्यास्त के बाद हो तो अगला दिन।")
        }
        out += sawanSomwar(year)
        onam(year)?.let { out += it }
        out += panchak(year)
        return out
    }

    private fun monthName(i: Int, adhik: Boolean): Pair<String, String> {
        val en = SHORT_MONTH_EN[i]
        val hi = SHORT_MONTH_HI[i]
        return if (adhik) "Adhik $en" to "अधिक $hi" else en to hi
    }

    /** Mondays of the North Indian Shravan month (Krishna Pratipada after Ashadha Purnima to Shravan Purnima). */
    private fun sawanSomwar(year: Int): List<Observance> {
        val out = ArrayList<Observance>()
        var d = LocalDate(year, 6, 1)
        while (d.dayOfWeek != kotlinx.datetime.DayOfWeek.MONDAY) d = d.plus(DatePeriod(days = 1))
        var n = 0
        while (d.monthNumber <= 9) {
            val sr = engine.frame(d).sunrise
            val m = engine.lunarMonthAt(sr)
            val paksha = engine.tithiAt(sr).paksha
            if (!m.adhik && m.purnimantaIndex(paksha) == 4) {
                n++
                out += Observance("sawan_somwar@$d", "sawan_somwar", null, Category.VRAT,
                    "${ORD_EN[n - 1]} Sawan Somwar Vrat", "${ORD_HI[n - 1]} सावन सोमवार व्रत",
                    "Monday fast for Lord Shiva in the holy month of Sawan.", "सावन के पवित्र महीने में भगवान शिव का सोमवार व्रत।",
                    "Mondays of Shravan, North Indian month (Purnimanta).", d,
                    ruleHi = "श्रावण मास (पूर्णिमांत) के सोमवार।")
            }
            d = d.plus(DatePeriod(days = 7))
        }
        return out
    }

    /** Thiruvonam: the Moon in Shravana nakshatra at sunrise during the solar month of Simha (Chingam). */
    private fun onam(year: Int): Observance? {
        var d = LocalDate(year, 8, 10)
        val end = LocalDate(year, 9, 25)
        while (d <= end) {
            val sr = engine.frame(d).sunrise
            if (floor(engine.siderealSun(sr) / 30).toInt() == 4 && engine.nakshatraAt(sr) == 21) {
                return Observance("onam@$d", "onam", null, Category.FESTIVAL, "Onam (Thiruvonam)", "ओणम (तिरुवोणम)",
                    "Kerala's harvest festival welcoming King Mahabali, with pookalam and sadya.",
                    "केरल का फसल उत्सव, राजा महाबली के स्वागत में पूकलम और सद्या।",
                    "Shravana (Thiruvonam) nakshatra at sunrise in the solar month of Simha (Chingam).", d,
                    ruleHi = "सिंह सौर मास (चिंगम) में सूर्योदय के समय श्रवण (तिरुवोणम) नक्षत्र।")
            }
            d = d.plus(DatePeriod(days = 1))
        }
        return null
    }

    /** Panchak: the Moon in sidereal 300..360 degrees (Dhanishta second half to Revati). */
    private fun panchak(year: Int): List<Observance> {
        val out = ArrayList<Observance>()
        var t = engine.localMidnightJd(LocalDate(year, 1, 1)) - 30
        val end = engine.localMidnightJd(LocalDate(year + 1, 1, 1))
        while (t < end) {
            val s = crossing(300.0, t)
            val e = crossing(0.0, s + 0.1)
            val sd = engine.localDate(s)
            val ed = engine.localDate(e)
            if (ed.year >= year && sd.year <= year) {
                out += Observance("panchak@$sd", "panchak", RecurringType.PANCHAK, Category.PERIOD,
                    "Panchak", "पंचक",
                    "Five days of the Moon in Dhanishta to Revati, avoided for some works.",
                    "चंद्रमा के धनिष्ठा से रेवती नक्षत्र में रहने के पाँच दिन, कुछ कार्य वर्जित।",
                    "Moon in sidereal Kumbha and Meena.", sd, ed, jdToInstant(s), jdToInstant(e),
                    ruleHi = "चंद्रमा कुम्भ और मीन राशि में।")
            }
            t = e + 1
        }
        return out
    }

    private fun crossing(target: Double, from: Double): Double {
        var t = from + PanchangEngine.norm(target - engine.siderealMoon(from)) / 13.18
        repeat(30) {
            val d = PanchangEngine.wrap(target - engine.siderealMoon(t))
            if (kotlin.math.abs(d) < 1e-6) return t
            t += d / 13.18
        }
        return t
    }

    /** Parana: after Hari Vasara (first quarter of Dwadashi) and sunrise, within the morning. (guess on the end) */
    private fun parana(d: LocalDate): Pair<Instant, Instant>? {
        val next = d.plus(DatePeriod(days = 1))
        val f = engine.frame(next)
        val sr = engine.frame(d).sunrise
        val ekEnd = engine.tithiEnd(sr)
        val dwEnd = engine.tithiEnd(ekEnd + 1e-4)
        val hariVasaraEnd = ekEnd + (dwEnd - ekEnd) / 4
        val start = maxOf(f.sunrise, hariVasaraEnd)
        val morningEnd = f.sunrise + f.day * 3 / 15
        val end = if (dwEnd > start) minOf(dwEnd, maxOf(morningEnd, start + 1.0 / 24)) else maxOf(morningEnd, start + 1.0 / 24)
        return jdToInstant(start) to jdToInstant(end)
    }

    fun year(year: Int): List<Observance> = yearCache.getOrPut(year) {
        val cat = catalogObservances(year)
        // A named festival on a Purnima or Amavasya replaces the plain monthly entry of that day.
        val named = cat.filter { it.nameEn.contains("Purnima") || it.nameEn.contains("Amavasya") || it.id == "diwali" || it.id == "holika_dahan" }
            .map { it.date }.toSet()
        val rec = recurring(year).filter {
            !((it.recurring == RecurringType.PURNIMA || it.recurring == RecurringType.AMAVASYA) && it.date in named)
        }.map {
            // The evening Purnima fast can fall a day before the named festival (kept at sunrise): call it the fast.
            val near = it.recurring == RecurringType.PURNIMA &&
                (it.date.plus(DatePeriod(days = 1)) in named || it.date.minus(DatePeriod(days = 1)) in named)
            if (near) it.copy(nameEn = "${it.nameEn} Vrat", nameHi = "${it.nameHi} व्रत") else it
        }
        (cat + rec).sortedWith(compareBy({ it.date }, { it.category.ordinal }))
    }

    fun on(date: LocalDate): List<Observance> =
        year(date.year).filter { it.date == date || (it.endDate != null && it.date <= date && date <= it.endDate && it.category == Category.PERIOD) }

    fun upcoming(from: LocalDate, count: Int): List<Observance> =
        (year(from.year) + year(from.year + 1)).filter { it.date >= from }.take(count)

    private companion object {
        val RULE_HI = mapOf(
            "Ekadashi at sunrise (Smarta)." to "सूर्योदय के समय एकादशी (स्मार्त)।",
            "Purnima prevailing in the evening." to "संध्या (प्रदोष) के समय पूर्णिमा।",
            "Amavasya at sunrise; the month is named the North Indian way." to "सूर्योदय के समय अमावस्या; मास का नाम उत्तर भारतीय (पूर्णिमांत) पद्धति से।",
            "Krishna Ashtami prevailing at midnight." to "मध्यरात्रि में कृष्ण अष्टमी।",
            "Shukla Shashthi at sunrise." to "सूर्योदय के समय शुक्ल षष्ठी।",
            "Shukla Ashtami at sunrise." to "सूर्योदय के समय शुक्ल अष्टमी।",
            "Trayodashi prevailing at pradosh (after sunset)." to "प्रदोष काल (सूर्यास्त के बाद) में त्रयोदशी।",
            "Krishna Chaturthi prevailing at moonrise." to "चंद्रोदय के समय कृष्ण चतुर्थी।",
            "Shukla Chaturthi at midday." to "मध्याह्न में शुक्ल चतुर्थी।",
            "Krishna Chaturdashi at midnight." to "मध्यरात्रि में कृष्ण चतुर्दशी।",
        )
        val ORD_EN = listOf("First", "Second", "Third", "Fourth", "Fifth")
        val ORD_HI = listOf("पहला", "दूसरा", "तीसरा", "चौथा", "पाँचवाँ")
        val SHORT_MONTH_EN = listOf("Chaitra", "Vaishakh", "Jyeshtha", "Ashadha", "Shravan", "Bhadrapad", "Ashwin",
            "Kartik", "Margashirsha", "Paush", "Magh", "Phalgun")
        val SHORT_MONTH_HI = listOf("चैत्र", "वैशाख", "ज्येष्ठ", "आषाढ़", "श्रावण", "भाद्रपद", "आश्विन",
            "कार्तिक", "मार्गशीर्ष", "पौष", "माघ", "फाल्गुन")
    }

    @Suppress("unused")
    private fun tithiNumber(t: Double) = Tithi(floor(engine.elongation(t) / 12).toInt() + 1)
}
