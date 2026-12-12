package org.sanatan.core.festival

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Take [leave] off to be free from [start] to [end] without a break. */
data class LeaveBreak(val leave: List<LocalDate>, val start: LocalDate, val end: LocalDate) {
    val days: Int get() = start.daysUntil(end) + 1
}

/**
 * Finds working days to take off so that holidays and weekly days off join into long breaks.
 * Only holidays that are not already a weekly day off start a suggestion, so ordinary weekends
 * do not fill the list.
 */
object LeaveSuggester {
    /** The shortest break worth suggesting: 4 days off, and at least two days off for each leave day. */
    fun minDays(leaves: Int) = maxOf(4, 2 * leaves)

    /** Guards against a calendar with (nearly) every day off. */
    private const val MAX_RUN = 30

    /**
     * Breaks costing exactly [leaves] leave days, all on or between [from] and [to], in date order.
     * What counts as a day off comes only from [rules], the user's holiday settings.
     */
    fun suggest(from: LocalDate, to: LocalDate, leaves: Int, rules: HolidayRules): List<LeaveBreak> {
        fun off(d: LocalDate) = rules.isHoliday(d)
        fun extra(d: LocalDate) = rules.isDatedHoliday(d) && !rules.isWeeklyOff(d)
        val out = mutableListOf<LeaveBreak>()
        var d = from.minus(DatePeriod(days = MAX_RUN))
        val last = to.plus(DatePeriod(days = MAX_RUN))
        while (d <= last) {
            if (!off(d)) { d = d.next(); continue }
            // The run of days off starting here.
            var end = d
            var real = extra(d)
            while (off(end.next()) && d.daysUntil(end) < MAX_RUN) {
                end = end.next()
                if (extra(end)) real = true
            }
            if (real) {
                val options = options(d, end, leaves, ::off).filter { o ->
                    o.days >= minDays(leaves) && o.leave.first() >= from && o.leave.last() <= to &&
                        // Never offer the same leave day twice.
                        out.none { s -> o.leave.any { it in s.leave } || (o.start <= s.end && s.start <= o.end) }
                }
                // Longest first, then leave split evenly on both sides of the holiday.
                val order = compareByDescending<Pair<LeaveBreak, Int>> { it.first.days }.thenBy { it.second }.thenBy { it.first.start }
                options.map { it to uneven(it, d) }.sortedWith(order).firstOrNull()?.let { out += it.first }
            }
            d = end.next()
        }
        return out
    }

    /** Choices of Saturdays that add days off to the current one, smallest addition first. */
    private fun wider(s: SaturdayRule) = when (s) {
        SaturdayRule.OFF -> listOf(SaturdayRule.SECOND_ONLY, SaturdayRule.SECOND_AND_FOURTH, SaturdayRule.ALL)
        SaturdayRule.SECOND_ONLY -> listOf(SaturdayRule.SECOND_AND_FOURTH, SaturdayRule.ALL)
        SaturdayRule.SECOND_AND_FOURTH -> listOf(SaturdayRule.ALL)
        SaturdayRule.ALL -> emptyList()
    }

    /**
     * When [suggest] finds nothing: the smallest change of the Saturday setting that would give breaks,
     * with those breaks. Null if no Saturday setting would.
     */
    fun unlock(from: LocalDate, to: LocalDate, leaves: Int, rules: HolidayRules): Pair<SaturdayRule, List<LeaveBreak>>? {
        for (saturdays in wider(rules.saturdays)) {
            val found = suggest(from, to, leaves, rules.with(saturdays))
            if (found.isNotEmpty()) return saturdays to found
        }
        return null
    }

    /** Every break that contains the run [start]..[end] and costs exactly [leaves] leave days. */
    private fun options(start: LocalDate, end: LocalDate, leaves: Int, off: (LocalDate) -> Boolean): List<LeaveBreak> {
        val result = mutableListOf<LeaveBreak>()
        for (before in 0..leaves) {
            val after = leaves - before
            val leave = mutableListOf<LocalDate>()
            var first = start
            repeat(before) {
                val work = first.minus(DatePeriod(days = 1))
                leave += work
                first = work
                var n = 0
                while (n++ < MAX_RUN && off(first.minus(DatePeriod(days = 1)))) first = first.minus(DatePeriod(days = 1))
            }
            var lastDay = end
            repeat(after) {
                val work = lastDay.next()
                leave += work
                lastDay = work
                var n = 0
                while (n++ < MAX_RUN && off(lastDay.next())) lastDay = lastDay.next()
            }
            result += LeaveBreak(leave.sorted(), first, lastDay)
        }
        return result
    }

    /** How far the leave is from being split equally before and after the holiday. */
    private fun uneven(o: LeaveBreak, holiday: LocalDate): Int {
        val before = o.leave.count { it < holiday }
        return kotlin.math.abs(before - (o.leave.size - before))
    }

    private fun LocalDate.next() = plus(DatePeriod(days = 1))
}
