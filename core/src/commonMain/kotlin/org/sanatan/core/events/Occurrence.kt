package org.sanatan.core.events

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** How a personal event repeats. */
enum class Repeat {
    NEVER, WEEKLY, MONTHLY, YEARLY,
    /** Added later; saved by name, so older events are unaffected. */
    DAILY, WEEKDAYS, BIWEEKLY, QUARTERLY, HALF_YEARLY,
}

/** Dates of a personal event, from its first date and how it repeats. Never before the first date. */
object Occurrence {
    private fun isLeap(y: Int) = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)

    private fun monthLength(y: Int, m: Int) = when (m) {
        2 -> if (isLeap(y)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    /** The event's date in [year] (yearly): 29 February falls on 28 February in other years. */
    fun inYear(start: LocalDate, year: Int): LocalDate =
        LocalDate(year, start.monthNumber, minOf(start.dayOfMonth, monthLength(year, start.monthNumber)))

    /** The event's date in a month (monthly): the 31st falls on the last day of shorter months. */
    fun inMonth(start: LocalDate, year: Int, month: Int): LocalDate =
        LocalDate(year, month, minOf(start.dayOfMonth, monthLength(year, month)))

    /** Every [step] days from [start], within [from]..[to]. */
    private fun everyDays(start: LocalDate, step: Int, from: LocalDate, to: LocalDate): List<LocalDate> {
        val skip = if (start >= from) 0 else (start.daysUntil(from) + step - 1) / step
        return generateSequence(start.plus(DatePeriod(days = step * skip))) { it.plus(DatePeriod(days = step)) }
            .takeWhile { it <= to }.filter { it >= from }.toList()
    }

    /** Every [step] months from [start] (the 31st falls on the last day of shorter months), within [from]..[to]. */
    private fun everyMonths(start: LocalDate, step: Int, from: LocalDate, to: LocalDate): List<LocalDate> {
        val s = start.year * 12 + start.monthNumber - 1
        val first = maxOf(from.year * 12 + from.monthNumber - 1, s)
        val last = to.year * 12 + to.monthNumber - 1
        return (first..last).filter { (it - s) % step == 0 }.map { inMonth(start, it / 12, it % 12 + 1) }.filter { it in from..to && it >= start }
    }

    /** Every date of the event in [from]..[to]. */
    fun dates(start: LocalDate, repeat: Repeat, from: LocalDate, to: LocalDate): List<LocalDate> = when (repeat) {
        Repeat.NEVER -> if (start in from..to) listOf(start) else emptyList()
        Repeat.WEEKLY -> everyDays(start, 7, from, to)
        Repeat.BIWEEKLY -> everyDays(start, 14, from, to)
        Repeat.DAILY -> everyDays(start, 1, from, to)
        Repeat.WEEKDAYS -> everyDays(start, 1, from, to).filter { it.dayOfWeek.ordinal < 5 }
        Repeat.MONTHLY -> everyMonths(start, 1, from, to)
        Repeat.QUARTERLY -> everyMonths(start, 3, from, to)
        Repeat.HALF_YEARLY -> everyMonths(start, 6, from, to)
        Repeat.YEARLY -> (maxOf(from.year, start.year)..to.year).map { inYear(start, it) }.filter { it in from..to && it >= start }
    }

    fun occursOn(start: LocalDate, repeat: Repeat, date: LocalDate): Boolean = dates(start, repeat, date, date).isNotEmpty()
}
