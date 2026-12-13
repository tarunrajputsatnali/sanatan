package org.sanatan.core.cycle

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.roundToInt

/** What the logged history says. Estimates for the user's own interest; not medical advice. */
data class CycleInsights(
    /** Recent cycle lengths in days, oldest first (at most [CycleHistory.RECENT]). */
    val lengths: List<Int>,
    /** Rounded average of [lengths], or null with no complete cycle logged yet. */
    val average: Int?,
    /** True when recent cycles stay within [CycleHistory.REGULAR_SPREAD] days of each other; null until 3 are logged. */
    val regular: Boolean?,
    /** True when the last 3 cycles all fall outside the typical 21 to 35 days. */
    val outsideTypical: Boolean,
)

object CycleHistory {
    const val RECENT = 6
    const val MIN_FOR_REGULARITY = 3
    const val MIN_FOR_AVERAGE = 2
    const val REGULAR_SPREAD = 7
    /** Two logs closer than this are one period: the newer one corrects the older. */
    const val SAME_PERIOD_DAYS = 10
    /** A gap longer than this most likely means a missed log, so it is not counted as a cycle. */
    const val MAX_COUNTED_GAP = 90
    val TYPICAL = 21..35
    /** "Did it start?" is asked on these days after the expected start, then no more. */
    val CHECK_DAYS_AFTER = 1..3

    /** Adds a logged start; a log within [SAME_PERIOD_DAYS] of an existing one replaces it. Sorted, oldest first. */
    fun add(starts: List<LocalDate>, d: LocalDate): List<LocalDate> =
        (starts.filter { kotlin.math.abs(it.daysUntil(d)) >= SAME_PERIOD_DAYS } + d).distinct().sorted()

    /** Lengths between consecutive logged starts, skipping implausible gaps. */
    fun lengths(starts: List<LocalDate>): List<Int> =
        starts.distinct().sorted().zipWithNext { a, b -> a.daysUntil(b) }.filter { it in SAME_PERIOD_DAYS..MAX_COUNTED_GAP }

    fun insights(starts: List<LocalDate>): CycleInsights {
        val recent = lengths(starts).takeLast(RECENT)
        val avg = if (recent.isEmpty()) null else recent.average().roundToInt()
        val regular = if (recent.size < MIN_FOR_REGULARITY) null else recent.max() - recent.min() <= REGULAR_SPREAD
        val last3 = recent.takeLast(3)
        val outside = last3.size == 3 && last3.all { it !in TYPICAL }
        return CycleInsights(recent, avg, regular, outside)
    }

    /** Cycle length for predictions: the logged average once [MIN_FOR_AVERAGE] cycles exist, else what the user entered. */
    fun effectiveCycle(starts: List<LocalDate>, entered: Int): Int {
        val recent = lengths(starts).takeLast(RECENT)
        return if (recent.size >= MIN_FOR_AVERAGE) Cycle.clampCycle(recent.average().roundToInt()) else Cycle.clampCycle(entered)
    }

    /** Days to ask "Did it start?": the days just after the next expected start, while nothing newer is logged. */
    fun checkDays(lastStart: LocalDate, cycleLength: Int): List<LocalDate> {
        val expected = lastStart.plus(DatePeriod(days = Cycle.clampCycle(cycleLength)))
        return CHECK_DAYS_AFTER.map { expected.plus(DatePeriod(days = it)) }
    }

    /** The dashboard opens after this many months of logs (from the first logged start to today). */
    const val DASHBOARD_MONTHS = 6
    /** At setup the user may enter this many past period starts in all (the last one and up to 11 earlier ones). */
    const val SETUP_LOGS = 12

    /** Whole months from the first logged start to [today], 0 with no logs. */
    fun monthsLogged(starts: List<LocalDate>, today: LocalDate): Int {
        val first = starts.minOrNull() ?: return 0
        if (first > today) return 0
        var m = (today.year - first.year) * 12 + (today.month.ordinal - first.month.ordinal)
        if (today.day < first.day) m--
        return maxOf(0, m)
    }

    /** True once logs cover [DASHBOARD_MONTHS] months and hold at least two cycles. */
    fun dashboardUnlocked(starts: List<LocalDate>, today: LocalDate): Boolean =
        monthsLogged(starts, today) >= DASHBOARD_MONTHS && lengths(starts).size >= MIN_FOR_AVERAGE
}
