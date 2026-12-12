package org.sanatan.core.festival

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** Which Saturdays of a month are days off. */
enum class SaturdayRule {
    OFF, ALL, SECOND_AND_FOURTH, SECOND_ONLY;

    /** Whether the Saturday [d] is a day off. */
    fun covers(d: LocalDate): Boolean {
        val nth = (d.dayOfMonth - 1) / 7 + 1
        return when (this) {
            OFF -> false
            ALL -> true
            SECOND_AND_FOURTH -> nth == 2 || nth == 4
            SECOND_ONLY -> nth == 2
        }
    }
}

/**
 * The user's holiday choices. The calendar and the leave suggestions both read days off from here:
 * the weekly pattern, the government list and the user's own holidays ([isOwn]).
 */
class HolidayRules(
    val sundays: Boolean,
    val saturdays: SaturdayRule,
    val weekdays: Set<DayOfWeek>,
    private val isOwn: (LocalDate) -> Boolean,
) {
    /** The same choices with a different rule for Saturdays. */
    fun with(saturdays: SaturdayRule) = HolidayRules(sundays, saturdays, weekdays, isOwn)

    /** A day off because of the weekly pattern. */
    fun isWeeklyOff(d: LocalDate) = when (d.dayOfWeek) {
        DayOfWeek.SUNDAY -> sundays
        DayOfWeek.SATURDAY -> saturdays.covers(d)
        else -> d.dayOfWeek in weekdays
    }

    /** Whether every [day] of every week is off. */
    fun isEvery(day: DayOfWeek) = when (day) {
        DayOfWeek.SUNDAY -> sundays
        DayOfWeek.SATURDAY -> saturdays == SaturdayRule.ALL
        else -> day in weekdays
    }

    /** A government holiday or one of the user's own. */
    fun isDatedHoliday(d: LocalDate) = d in GazettedHolidays.dates(d.year) || isOwn(d)

    fun isHoliday(d: LocalDate) = isWeeklyOff(d) || isDatedHoliday(d)
}
