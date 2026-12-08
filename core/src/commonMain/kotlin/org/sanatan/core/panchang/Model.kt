package org.sanatan.core.panchang

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** A place for which timings are computed. [timeZone] is an IANA id such as "Asia/Kolkata". */
data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZone: String,
    val nameHi: String? = null,
    val country: String = "",
)

enum class Paksha { SHUKLA, KRISHNA }

/** Month naming. North Indian (Purnimanta) is the default. */
enum class MonthSystem { PURNIMANTA, AMANTA }

/**
 * Tithi number 1..30: 1..15 Shukla Pratipada..Purnima, 16..30 Krishna Pratipada..Amavasya.
 */
data class Tithi(val number: Int) {
    init { require(number in 1..30) }
    val paksha get() = if (number <= 15) Paksha.SHUKLA else Paksha.KRISHNA
    /** 1..15 within the paksha (15 = Purnima in Shukla, Amavasya in Krishna). */
    val inPaksha get() = if (number <= 15) number else number - 15
}

/** One limb value with its time span. [start] or [end] can lie outside the civil day. */
data class Span<T>(val value: T, val start: Instant, val end: Instant)

/**
 * Lunar month. [amantaIndex] 0 = Chaitra .. 11 = Phalguna, for the month that ends at new moon.
 * [adhik] marks an intercalary month (no solar ingress during it).
 */
data class LunarMonth(val amantaIndex: Int, val adhik: Boolean) {
    /**
     * North Indian month name index for a moment in the given paksha. Krishna paksha takes the
     * next month's name, except in an Adhik lunation, which keeps its name for both halves
     * (e.g. Adhik Jyeshtha 2026 runs May 17 to June 15).
     */
    fun purnimantaIndex(paksha: Paksha) = if (paksha == Paksha.KRISHNA && !adhik) (amantaIndex + 1) % 12 else amantaIndex
    fun index(system: MonthSystem, paksha: Paksha) =
        if (system == MonthSystem.PURNIMANTA) purnimantaIndex(paksha) else amantaIndex
}

enum class MuhuratKind(val auspicious: Boolean) {
    BRAHMA_MUHURTA(true), ABHIJIT(true), VIJAYA(true), GODHULI(true),
    RAHU_KAAL(false), YAMAGANDA(false), GULIKA(false), DUR_MUHURTA(false), VARJYAM(false),
}

data class Muhurat(val kind: MuhuratKind, val start: Instant, val end: Instant, val note: String? = null)

/** Everything shown for one civil date in one place. Times are instants; format them in [place]'s zone. */
data class DayPanchang(
    val date: LocalDate,
    val place: Place,
    /** 0 = Sunday .. 6 = Saturday. */
    val vara: Int,
    val sunrise: Instant?,
    val sunset: Instant?,
    val moonrise: Instant?,
    val moonset: Instant?,
    val tithis: List<Span<Tithi>>,
    val nakshatras: List<Span<Int>>,
    val yogas: List<Span<Int>>,
    val karanas: List<Span<Int>>,
    val month: LunarMonth,
    val vikramSamvat: Int,
    val shakaSamvat: Int,
    /** Sidereal sign 0 = Mesha .. 11 = Meena, at sunrise. */
    val sunSign: Int,
    val moonSign: Int,
    val muhurats: List<Muhurat>,
) {
    /** The tithi current at sunrise, which names the Hindu day. */
    val tithi get() = tithis.first().value
    val paksha get() = tithi.paksha
}
