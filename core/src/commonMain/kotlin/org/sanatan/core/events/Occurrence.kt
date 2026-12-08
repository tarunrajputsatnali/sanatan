package org.sanatan.core.events

import kotlinx.datetime.LocalDate

/** Dates of a personal event: one date, or the same day every year (birthdays, anniversaries). */
object Occurrence {
    private fun isLeap(y: Int) = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)

    /** The event's date in [year]; 29 February falls on 28 February in other years. */
    fun inYear(start: LocalDate, year: Int): LocalDate =
        if (start.monthNumber == 2 && start.day == 29 && !isLeap(year)) LocalDate(year, 2, 28)
        else LocalDate(year, start.monthNumber, start.day)

    /** Every date of the event in [from]..[to]. A yearly event starts in its first year and never before. */
    fun dates(start: LocalDate, yearly: Boolean, from: LocalDate, to: LocalDate): List<LocalDate> {
        if (!yearly) return if (start in from..to) listOf(start) else emptyList()
        return (maxOf(from.year, start.year)..to.year).map { inYear(start, it) }.filter { it in from..to && it >= start }
    }

    fun occursOn(start: LocalDate, yearly: Boolean, date: LocalDate): Boolean =
        dates(start, yearly, date, date).isNotEmpty()
}
