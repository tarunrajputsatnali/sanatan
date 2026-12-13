package org.sanatan.core.events

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** One day of an event that runs from a start date to an end date: day [day] of [length]. */
data class SpanDay(val date: LocalDate, val start: LocalDate, val day: Int, val length: Int) {
    val end: LocalDate get() = start.plus(DatePeriod(days = length - 1))
}

/** Start and end dates of a personal event. A repeating event keeps its length every time. */
object EventSpan {
    /** The longest an event can run. */
    const val MAX_DAYS = 366

    /** Days from [start] to [end], both counted; 1 when the end is missing or before the start. */
    fun length(start: LocalDate, end: LocalDate?): Int = if (end == null) 1 else (start.daysUntil(end) + 1).coerceIn(1, MAX_DAYS)

    /** The end date after the start moves: a one-day event follows it, a longer one moves only if it would end too early. */
    fun endAfterStartMoves(oldStart: LocalDate, oldEnd: LocalDate, newStart: LocalDate): LocalDate = when {
        oldEnd <= oldStart -> newStart
        newStart > oldEnd -> newStart.plus(DatePeriod(days = length(oldStart, oldEnd) - 1))
        else -> newStart.plus(DatePeriod(days = length(newStart, oldEnd) - 1))
    }

    /** Every day in [from]..[to] that the event covers, by date. Where repeats overlap, the newest one counts. */
    fun days(start: LocalDate, end: LocalDate?, repeat: Repeat, from: LocalDate, to: LocalDate): List<SpanDay> {
        val length = length(start, end)
        val out = LinkedHashMap<LocalDate, SpanDay>()
        // An occurrence that began before the window can still reach into it.
        for (first in Occurrence.dates(start, repeat, from.minus(DatePeriod(days = length - 1)), to)) {
            for (i in 0 until length) {
                val d = first.plus(DatePeriod(days = i))
                if (d in from..to) out[d] = SpanDay(d, first, i + 1, length)
            }
        }
        return out.values.sortedBy { it.date }
    }

    /** The day of the event that falls on [date], or null. */
    fun on(start: LocalDate, end: LocalDate?, repeat: Repeat, date: LocalDate): SpanDay? = days(start, end, repeat, date, date).firstOrNull()
}
