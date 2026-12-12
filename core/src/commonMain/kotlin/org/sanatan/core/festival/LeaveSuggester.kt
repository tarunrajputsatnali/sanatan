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

/** [best] is the longest break around a holiday; [quick] is a one-day alternative when [best] needs more. */
data class LeaveSuggestion(val best: LeaveBreak, val quick: LeaveBreak?)

/**
 * Finds working days to take off so that holidays and weekly days off join into long breaks.
 * Only holidays that are not already a weekly day off start a suggestion, so ordinary weekends
 * do not fill the list.
 */
object LeaveSuggester {
    /** A break shorter than this is not worth suggesting. */
    private const val MIN_DAYS = 4

    /** Guards against a calendar with (nearly) every day off. */
    private const val MAX_RUN = 30

    /**
     * Suggestions whose leave days fall on or between [from] and [to], in date order.
     * [isWeeklyOff] is the user's weekly pattern; [isHoliday] is a government or personal holiday.
     */
    fun suggest(
        from: LocalDate, to: LocalDate, maxLeaves: Int,
        isWeeklyOff: (LocalDate) -> Boolean, isHoliday: (LocalDate) -> Boolean,
    ): List<LeaveSuggestion> {
        fun off(d: LocalDate) = isWeeklyOff(d) || isHoliday(d)
        val out = mutableListOf<LeaveSuggestion>()
        var d = from.minus(DatePeriod(days = MAX_RUN))
        val last = to.plus(DatePeriod(days = MAX_RUN))
        while (d <= last) {
            if (!off(d)) { d = d.next(); continue }
            // The run of days off starting here.
            var end = d
            var real = isHoliday(d) && !isWeeklyOff(d)
            while (off(end.next()) && d.daysUntil(end) < MAX_RUN) {
                end = end.next()
                if (isHoliday(end) && !isWeeklyOff(end)) real = true
            }
            if (real) {
                val options = options(d, end, maxLeaves, ::off).filter { o ->
                    o.days >= MIN_DAYS && o.days >= 2 * o.leave.size && o.leave.first() >= from && o.leave.last() <= to &&
                        // Never offer the same leave day twice.
                        out.none { s -> o.leave.any { it in s.best.leave } || (o.start <= s.best.end && s.best.start <= o.end) }
                }
                // Longest first, then fewest leaves, then leave split evenly on both sides of the holiday.
                val order = compareByDescending<Pair<LeaveBreak, Int>> { it.first.days }.thenBy { it.first.leave.size }.thenBy { it.second }
                    .thenBy { it.first.start }
                val ranked = options.map { it to uneven(it, d) }.sortedWith(order).map { it.first }
                val best = ranked.firstOrNull()
                if (best != null) out += LeaveSuggestion(best, ranked.firstOrNull { it.leave.size == 1 && best.leave.size > 1 && it.leave[0] in best.leave })
            }
            d = end.next()
        }
        return out
    }

    /** Every break that contains the run [start]..[end] and costs one to [maxLeaves] leave days. */
    private fun options(start: LocalDate, end: LocalDate, maxLeaves: Int, off: (LocalDate) -> Boolean): List<LeaveBreak> {
        val result = mutableListOf<LeaveBreak>()
        for (before in 0..maxLeaves) for (after in 0..maxLeaves - before) {
            if (before + after == 0) continue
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
