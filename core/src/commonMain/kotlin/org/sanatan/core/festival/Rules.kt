package org.sanatan.core.festival

import org.sanatan.core.panchang.PanchangEngine.Kala

enum class Category { FESTIVAL, VRAT, JAYANTI, PERIOD, SANKRANTI, GREGORIAN }

/** Extra tie-break rules some festivals need beyond "tithi prevails at kala". */
enum class Special {
    NONE,
    /** Holika Dahan: avoid Bhadra at pradosh if Purnima still prevails at the next day's pradosh. */
    HOLIKA,
    /** Raksha Bandhan: avoid Bhadra at aparahna if Purnima lasts 3 muhurtas past the next sunrise. */
    RAKHI,
    /** Janmashtami (Smarta): prefer the next day when it has Ashtami at sunrise and Rohini at midnight. */
    JANMASHTAMI,
    /** Akshaya Tritiya: the day before when Tritiya does not last 3 muhurtas after sunrise. */
    AKSHAYA,
    /** Kept in the Adhik (extra) month in years that have one for this month, such as Ganga Dussehra. */
    ADHIK,
}

sealed interface Rule

/**
 * A lunar date: [month] is the Amanta month index (0 Chaitra .. 11 Phalguna), [tithi] 1..30
 * (16..30 are the Krishna paksha that ends that Amanta month), observed on the day the tithi
 * prevails at [kala].
 */
data class LunarRule(val month: Int, val tithi: Int, val kala: Kala, val special: Special = Special.NONE) : Rule

/** Which day keeps a sankranti: the day of entry, or the next one when the entry is after sunset or after sunrise. */
enum class SolarDay { ENTRY, AFTER_SUNSET, AFTER_SUNRISE }

/**
 * The day of the Sun's entry into sidereal sign [sign] (0 Mesha .. 11 Meena). North Indian calendars
 * keep it on the day of entry, except Makara Sankranti, which moves to the next day after sunset.
 */
data class SolarRule(val sign: Int, val day: SolarDay = if (sign == 9) SolarDay.AFTER_SUNSET else SolarDay.ENTRY) : Rule

/** [days] after (or before, if negative) another festival. */
data class OffsetRule(val baseId: String, val days: Int) : Rule

/** A span of days from one rule to another. */
data class PeriodRule(val start: Rule, val end: Rule) : Rule

data class Festival(
    val id: String,
    val nameEn: String,
    val nameHi: String,
    val category: Category,
    val rule: Rule,
    val aboutEn: String,
    val aboutHi: String,
    /** Plain-language statement of the rule, shown on the detail screen. */
    val ruleEn: String = "",
)
