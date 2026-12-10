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
}

sealed interface Rule

/**
 * A lunar date: [month] is the Amanta month index (0 Chaitra .. 11 Phalguna), [tithi] 1..30
 * (16..30 are the Krishna paksha that ends that Amanta month), observed on the day the tithi
 * prevails at [kala].
 */
data class LunarRule(val month: Int, val tithi: Int, val kala: Kala, val special: Special = Special.NONE) : Rule

/** The day of the Sun's entry into sidereal sign [sign] (0 Mesha .. 11 Meena); next day if after sunset. */
data class SolarRule(val sign: Int) : Rule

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
