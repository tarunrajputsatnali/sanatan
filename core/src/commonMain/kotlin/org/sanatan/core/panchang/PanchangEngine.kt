package org.sanatan.core.panchang

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.sanatan.core.astro.Body
import org.sanatan.core.astro.DeltaT
import org.sanatan.core.astro.Ephemeris
import org.sanatan.core.astro.RiseSet
import kotlin.math.abs
import kotlin.math.floor
import kotlin.time.Instant

fun Instant.toJd(): Double = toEpochMilliseconds() / 86_400_000.0 + 2440587.5
fun jdToInstant(jd: Double): Instant = Instant.fromEpochMilliseconds(((jd - 2440587.5) * 86_400_000.0).toLong())

/**
 * Drik (observational) Panchang for one place, computed on the device.
 * Not thread safe: use one engine per thread. Results for a date are cached.
 */
class PanchangEngine(val place: Place) {
    private val eph = Ephemeris()
    private val riseSet = RiseSet(eph)
    val zone: TimeZone = TimeZone.of(place.timeZone)
    private val dayCache = HashMap<LocalDate, DayFrame>()
    private val newMoonCache = ArrayList<Double>() // sorted JD UT of new moons

    // ------------------------------------------------------------------ angles

    private fun tt(jdUT: Double) = DeltaT.toTT(jdUT)

    /** Moon minus Sun, degrees 0..360 (defines tithi and karana). */
    fun elongation(jdUT: Double): Double {
        val t = tt(jdUT)
        return norm(eph.moon(t).longitude - eph.sun(t).longitude)
    }

    fun siderealMoon(jdUT: Double): Double { val t = tt(jdUT); return eph.sidereal(eph.moon(t).longitude, t) }
    fun siderealSun(jdUT: Double): Double { val t = tt(jdUT); return eph.sidereal(eph.sun(t).longitude, t) }
    private fun yogaArc(jdUT: Double) = norm(siderealMoon(jdUT) + siderealSun(jdUT))

    fun tithiAt(jdUT: Double) = Tithi(floor(elongation(jdUT) / 12.0).toInt() + 1)
    fun nakshatraAt(jdUT: Double) = floor(siderealMoon(jdUT) / NAK_ARC).toInt()
    fun yogaAt(jdUT: Double) = floor(yogaArc(jdUT) / NAK_ARC).toInt()
    /** Karana 0..10: 0 Bava .. 6 Vishti (Bhadra), 7 Shakuni, 8 Chatushpada, 9 Naga, 10 Kimstughna. */
    fun karanaAt(jdUT: Double) = karanaIndex(floor(elongation(jdUT) / 6.0).toInt())

    fun isBhadra(jdUT: Double) = karanaAt(jdUT) == 6

    /** Time after [jdUT] when [f] reaches the next multiple of [step] degrees. */
    private fun nextBoundary(f: (Double) -> Double, jdUT: Double, step: Double, speed: Double): Double {
        val v = f(jdUT)
        val target = (floor(v / step) + 1) * step
        return solve(f, target, jdUT + wrap(target - v).let { if (it <= 0) it + 360 else it } / speed, jdUT, v, speed)
    }

    /** Time before or at [jdUT] when [f] last crossed a multiple of [step]. */
    private fun prevBoundary(f: (Double) -> Double, jdUT: Double, step: Double, speed: Double): Double {
        val v = f(jdUT)
        val target = floor(v / step) * step
        return solve(f, target, jdUT - (v - target) / speed, jdUT, v, speed)
    }

    /** Secant search for f(t) = target, starting at [t0] with a known point ([tp], [vp]). */
    private fun solve(f: (Double) -> Double, target: Double, t0: Double, tp: Double, vp: Double, speed: Double): Double {
        var t = t0
        var pt = tp; var pv = vp
        repeat(40) {
            val v = f(t)
            val d = wrap(target - v)
            if (abs(d) < 1e-6) return t
            val dt = t - pt
            val rate = if (abs(dt) > 1e-6) wrap(v - pv) / dt else speed
            val r = if (rate > speed * 0.5 && rate < speed * 1.6) rate else speed
            pt = t; pv = v
            t += d / r
        }
        return t
    }

    fun tithiEnd(jdUT: Double) = nextBoundary(::elongation, jdUT, 12.0, 12.19)
    fun tithiStart(jdUT: Double) = prevBoundary(::elongation, jdUT, 12.0, 12.19)
    fun karanaEnd(jdUT: Double) = nextBoundary(::elongation, jdUT, 6.0, 12.19)
    fun nakshatraEnd(jdUT: Double) = nextBoundary(::siderealMoon, jdUT, NAK_ARC, 13.18)
    fun yogaEnd(jdUT: Double) = nextBoundary(::yogaArc, jdUT, NAK_ARC, 14.17)

    /** Moment the Sun enters sidereal sign [sign] (0 Mesha .. 11 Meena), searching forward from [fromJd]. */
    fun sankranti(sign: Int, fromJd: Double): Double {
        val target = sign * 30.0
        var t = fromJd + norm(target - siderealSun(fromJd)) / 0.9856
        repeat(30) {
            val d = wrap(target - siderealSun(t))
            if (abs(d) < 1e-7) return t
            t += d / 0.9856
        }
        return t
    }

    // ------------------------------------------------------------------ lunar months

    private fun newMoonNear(jdUT: Double): Double {
        var t = jdUT
        repeat(40) {
            val d = wrap(0.0 - elongation(t))
            if (abs(d) < 1e-7) return t
            t += d / 12.19
        }
        return t
    }

    /** Last new moon at or before [jdUT]. */
    fun newMoonBefore(jdUT: Double): Double {
        for (i in newMoonCache.indices.reversed()) {
            val nm = newMoonCache[i]
            // Only trust two cached new moons that are neighbours (no lunation missing between them).
            if (nm <= jdUT && i + 1 < newMoonCache.size && newMoonCache[i + 1] > jdUT && newMoonCache[i + 1] - nm < 31.0) return nm
        }
        var nm = newMoonNear(jdUT - elongation(jdUT) / 12.19)
        if (nm > jdUT) nm = newMoonNear(nm - 29.0)
        var next = newMoonNear(nm + 29.53)
        if (next <= jdUT) { nm = next; next = newMoonNear(nm + 29.53) }
        addNewMoon(nm); addNewMoon(next)
        return nm
    }

    private fun addNewMoon(jd: Double) {
        if (newMoonCache.any { abs(it - jd) < 1.0 }) return
        newMoonCache.add(jd); newMoonCache.sort()
    }

    private val monthCache = HashMap<Double, LunarMonth>()

    fun lunarMonthAt(jdUT: Double): LunarMonth {
        val nm0 = newMoonBefore(jdUT)
        monthCache[nm0]?.let { return it }
        val nm1 = newMoonNear(nm0 + 29.53)
        val r0 = floor(siderealSun(nm0) / 30.0).toInt()
        val r1 = floor(siderealSun(nm1) / 30.0).toInt()
        return LunarMonth((r0 + 1) % 12, r0 == r1).also { monthCache[nm0] = it }
    }

    // ------------------------------------------------------------------ the civil day

    /** Sunrise, sunset and the next sunrise around a civil date. */
    class DayFrame(val sunrise: Double, val sunset: Double, val nextSunrise: Double, val prevSunset: Double) {
        val day get() = sunset - sunrise
        val night get() = nextSunrise - sunset
    }

    fun localMidnightJd(date: LocalDate) = date.atStartOfDayIn(zone).toJd()

    /**
     * Frame for [date]. Where the Sun does not rise or set (polar regions) local 06:00 and 18:00
     * are used so that the rest of the Panchang still works.
     */
    fun frame(date: LocalDate): DayFrame = dayCache.getOrPut(date) {
        val m = localMidnightJd(date)
        val sr = riseSet.next(Body.SUN, true, m, place.latitude, place.longitude) ?: (m + 0.25)
        val ss = riseSet.next(Body.SUN, false, sr, place.latitude, place.longitude) ?: (m + 0.75)
        val m2 = localMidnightJd(date.plus(DatePeriod(days = 1)))
        val sr2 = riseSet.next(Body.SUN, true, maxOf(ss, m2 - 0.2), place.latitude, place.longitude) ?: (m2 + 0.25)
        val pss = riseSet.next(Body.SUN, false, m - 1.0 + 0.3, place.latitude, place.longitude) ?: (m - 0.25)
        DayFrame(sr, ss, sr2, pss)
    }

    enum class Kala { ARUNODAYA, SUNRISE, PURVAHNA, MADHYAHNA, APARAHNA, SUNSET, PRADOSH, NISHITA, MOONRISE }

    /** Representative moment of a part of the day, used by festival rules. */
    fun kalaTime(date: LocalDate, kala: Kala): Double? {
        val f = frame(date)
        return when (kala) {
            Kala.ARUNODAYA -> f.sunrise - 96.0 / 1440.0
            Kala.SUNRISE -> f.sunrise + 1.0 / 1440.0
            Kala.PURVAHNA -> f.sunrise + f.day * 0.25
            Kala.MADHYAHNA -> f.sunrise + f.day * 0.5
            Kala.APARAHNA -> f.sunrise + f.day * 0.7
            Kala.SUNSET -> f.sunset - 1.0 / 1440.0
            Kala.PRADOSH -> f.sunset + f.night * 0.05
            Kala.NISHITA -> f.sunset + f.night * 0.5
            Kala.MOONRISE -> moonriseEvening(date)
        }
    }

    /** First moonrise after local noon (the evening moonrise used for Chaturthi and Karwa Chauth). */
    fun moonriseEvening(date: LocalDate): Double? {
        val noon = localMidnightJd(date) + 0.5
        return riseSet.next(Body.MOON, true, noon, place.latitude, place.longitude, 1.0)
    }

    private fun <T> spans(from: Double, to: Double, valueAt: (Double) -> T, endAt: (Double) -> Double, startAt: (Double) -> Double): List<Span<T>> {
        val out = ArrayList<Span<T>>()
        var t = from
        var start = startAt(from)
        while (t < to && out.size < 6) {
            val v = valueAt(t + 1e-6)
            val e = endAt(t + 1e-6)
            out.add(Span(v, jdToInstant(start), jdToInstant(e)))
            start = e
            t = e + 1e-6
        }
        return out
    }

    fun day(date: LocalDate): DayPanchang {
        val f = frame(date)
        val sr = f.sunrise
        val m = localMidnightJd(date)
        val tithis = spans(sr, f.nextSunrise, ::tithiAt, ::tithiEnd, ::tithiStart)
        val naks = spans(sr, f.nextSunrise, ::nakshatraAt, ::nakshatraEnd) { prevBoundary(::siderealMoon, it, NAK_ARC, 13.18) }
        val yogas = spans(sr, f.nextSunrise, ::yogaAt, ::yogaEnd) { prevBoundary(::yogaArc, it, NAK_ARC, 14.17) }
        val karanas = spans(sr, f.nextSunrise, ::karanaAt, ::karanaEnd) { prevBoundary(::elongation, it, 6.0, 12.19) }
        val month = lunarMonthAt(sr)
        val vara = date.dayOfWeek.isoDayNumber % 7
        val (vikram, shaka) = samvat(date, month)
        val moonrise = riseSet.next(Body.MOON, true, m, place.latitude, place.longitude, 1.0)
        val moonset = riseSet.next(Body.MOON, false, m, place.latitude, place.longitude, 1.0)
        return DayPanchang(
            date = date, place = place, vara = vara,
            sunrise = jdToInstant(sr), sunset = jdToInstant(f.sunset),
            moonrise = moonrise?.let(::jdToInstant), moonset = moonset?.let(::jdToInstant),
            tithis = tithis, nakshatras = naks, yogas = yogas, karanas = karanas,
            month = month, vikramSamvat = vikram, shakaSamvat = shaka,
            sunSign = floor(siderealSun(sr) / 30.0).toInt(),
            moonSign = floor(siderealMoon(sr) / 30.0).toInt(),
            muhurats = muhurats(f, date.dayOfWeek),
        )
    }

    /** Vikram Samvat begins on Chaitra Shukla Pratipada; Shaka Samvat = Vikram - 135. */
    private fun samvat(date: LocalDate, month: LunarMonth): Pair<Int, Int> {
        val y = date.year
        val beforeNewYear = date.month.ordinal <= 4 && month.amantaIndex >= 9 // Pausha, Magha, Phalguna
        val vikram = if (beforeNewYear) y + 56 else y + 57
        return vikram to vikram - 135
    }

    private fun muhurats(f: DayFrame, dow: DayOfWeek): List<Muhurat> {
        val w = dow.isoDayNumber % 7 // 0 Sunday
        val eighth = f.day / 8.0
        val dayMuh = f.day / 15.0
        val nightMuh = f.night / 15.0
        val prevNightMuh = (f.sunrise - f.prevSunset) / 15.0
        fun seg(start: Double, len: Double, kind: MuhuratKind, note: String? = null) =
            Muhurat(kind, jdToInstant(start), jdToInstant(start + len), note)
        val out = ArrayList<Muhurat>()
        out += seg(f.sunrise - 2 * prevNightMuh, prevNightMuh, MuhuratKind.BRAHMA_MUHURTA)
        out += seg(f.sunrise + (RAHU[w] - 1) * eighth, eighth, MuhuratKind.RAHU_KAAL)
        out += seg(f.sunrise + (YAMA[w] - 1) * eighth, eighth, MuhuratKind.YAMAGANDA)
        out += seg(f.sunrise + (GULIKA[w] - 1) * eighth, eighth, MuhuratKind.GULIKA)
        out += seg(f.sunrise + 7 * dayMuh, dayMuh, MuhuratKind.ABHIJIT, if (w == 3) "not observed on Wednesday" else null)
        out += seg(f.sunrise + 10 * dayMuh, dayMuh, MuhuratKind.VIJAYA)
        out += seg(f.sunset - 0.5 * dayMuh, dayMuh, MuhuratKind.GODHULI)
        for (n in DUR_DAY[w]) out += seg(f.sunrise + (n - 1) * dayMuh, dayMuh, MuhuratKind.DUR_MUHURTA)
        for (n in DUR_NIGHT[w]) out += seg(f.sunset + (n - 1) * nightMuh, nightMuh, MuhuratKind.DUR_MUHURTA)
        return out.sortedBy { it.start }
    }

    fun localDate(jdUT: Double): LocalDate = jdToInstant(jdUT).toLocalDateTime(zone).date

    companion object {
        const val NAK_ARC = 360.0 / 27.0
        // Eighth of daytime, 1-based, by weekday Sunday..Saturday.
        private val RAHU = intArrayOf(8, 2, 7, 5, 6, 4, 3)
        private val YAMA = intArrayOf(5, 4, 3, 2, 1, 7, 6)
        private val GULIKA = intArrayOf(7, 6, 5, 4, 3, 2, 1)
        // Dur Muhurta: 1-based daytime muhurtas (of 15), and night ones, by weekday. (guess: Drik convention)
        private val DUR_DAY = arrayOf(intArrayOf(14), intArrayOf(9, 12), intArrayOf(4), intArrayOf(8), intArrayOf(6, 12), intArrayOf(4, 9), intArrayOf(1, 2))
        private val DUR_NIGHT = arrayOf(intArrayOf(), intArrayOf(), intArrayOf(7), intArrayOf(), intArrayOf(), intArrayOf(), intArrayOf())

        fun karanaIndex(k: Int): Int = when {
            k == 0 -> 10
            k >= 57 -> 7 + (k - 57)
            else -> (k - 1) % 7
        }

        internal fun norm(x: Double): Double { val y = x % 360.0; return if (y < 0) y + 360.0 else y }
        internal fun wrap(x: Double): Double { var y = (x + 180.0) % 360.0; if (y < 0) y += 360.0; return y - 180.0 }
    }
}
