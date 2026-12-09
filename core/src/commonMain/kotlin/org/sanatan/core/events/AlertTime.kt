package org.sanatan.core.events

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * When a "Notify me" or "Remind me" goes off for something on [date]:
 * [dayOffset] days from it (negative = before, 0 = on the day, positive = after), at [minutes] after
 * local midnight in [zone]. On a day that skips midnight for daylight saving, the start of that day is used.
 */
object AlertTime {
    val OFFSETS = -30..30

    fun at(date: LocalDate, dayOffset: Int, minutes: Int, zone: TimeZone): Instant =
        date.plus(DatePeriod(days = dayOffset.coerceIn(OFFSETS))).atStartOfDayIn(zone) + minutes.coerceIn(0, 24 * 60 - 1).minutes
}
