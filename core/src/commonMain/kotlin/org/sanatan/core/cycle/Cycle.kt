package org.sanatan.core.cycle

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** An expected period: first and last day, both included. */
data class CycleRange(val start: LocalDate, val end: LocalDate) {
    operator fun contains(d: LocalDate) = d >= start && d <= end
    val days: Int get() = start.daysUntil(end) + 1
}

/**
 * Expected dates from the last period start, the average cycle length and the period length.
 * An estimate from what the user entered; not medical advice.
 */
object Cycle {
    const val DEFAULT_CYCLE = 28
    const val DEFAULT_PERIOD = 5
    val CYCLE_RANGE = 21..45
    val PERIOD_RANGE = 2..10

    fun clampCycle(n: Int) = n.coerceIn(CYCLE_RANGE)
    fun clampPeriod(n: Int) = n.coerceIn(PERIOD_RANGE)

    /** Expected periods that touch [from]..[to]: the logged one, then one every cycle length. */
    fun periods(lastStart: LocalDate, cycleLength: Int, periodLength: Int, from: LocalDate, to: LocalDate): List<CycleRange> {
        val cl = clampCycle(cycleLength)
        val pl = clampPeriod(periodLength)
        if (to < lastStart) return emptyList()
        var k = if (from <= lastStart) 0 else maxOf(0, (lastStart.daysUntil(from) - (pl - 1)) / cl)
        val out = ArrayList<CycleRange>()
        while (true) {
            val start = lastStart.plus(DatePeriod(days = k * cl))
            if (start > to) break
            val r = CycleRange(start, start.plus(DatePeriod(days = pl - 1)))
            if (r.end >= from) out += r
            k++
        }
        return out
    }

    /** The first expected start on or after [from]. */
    fun nextStart(lastStart: LocalDate, cycleLength: Int, from: LocalDate): LocalDate {
        val cl = clampCycle(cycleLength)
        if (lastStart >= from) return lastStart
        val k = (lastStart.daysUntil(from) + cl - 1) / cl
        return lastStart.plus(DatePeriod(days = k * cl))
    }
}
