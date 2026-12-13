package org.sanatan.core.events

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * When a "Notify me" or "Remind me" goes off for something on [date]:
 * [dayOffset] days from it (negative = before, 0 = on the day, positive = after), at [minutes] after
 * local midnight in [zone]. On a day that skips midnight for daylight saving, the start of that day is used.
 */
object AlertTime {
    /** How far from its day an alert can be set: a year either way, as any date can be picked. */
    val OFFSETS = -366..366

    /** The offset that puts an alert for something on [anchor] on the date [picked]. */
    fun offsetFor(anchor: LocalDate, picked: LocalDate): Int = anchor.daysUntil(picked).coerceIn(OFFSETS)

    /** The date an alert with [dayOffset] falls on, for something on [anchor]. */
    fun dayFor(anchor: LocalDate, dayOffset: Int): LocalDate = anchor.plus(DatePeriod(days = dayOffset.coerceIn(OFFSETS)))

    fun at(date: LocalDate, dayOffset: Int, minutes: Int, zone: TimeZone): Instant =
        date.plus(DatePeriod(days = dayOffset.coerceIn(OFFSETS))).atStartOfDayIn(zone) + minutes.coerceIn(0, 24 * 60 - 1).minutes
}
