package org.sanatan.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.plus
import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.festival.Observance
import org.sanatan.core.panchang.DayPanchang
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import org.sanatan.core.panchang.Tithi

/** A run of days that share one Hindu month and paksha (named at sunrise). */
data class HinduSpan(val monthIndex: Int, val adhik: Boolean, val paksha: org.sanatan.core.panchang.Paksha, val start: LocalDate, val end: LocalDate)

/** A cell of the month grid. */
data class MonthCell(val date: LocalDate, val tithi: Tithi, val hasObservance: Boolean)

/**
 * All Panchang work runs on one background thread, because the engines keep caches and
 * are not thread safe. One engine pair is kept per place.
 */
class PanchangRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    private val worker = Dispatchers.Default.limitedParallelism(1)
    private val engines = LinkedHashMap<String, Pair<PanchangEngine, FestivalEngine>>()

    private fun key(p: Place) = "${p.latitude},${p.longitude},${p.timeZone}"

    private fun engines(p: Place): Pair<PanchangEngine, FestivalEngine> = engines.getOrPut(key(p)) {
        if (engines.size >= 3) engines.remove(engines.keys.first())
        val e = PanchangEngine(p)
        e to FestivalEngine(e)
    }

    suspend fun day(p: Place, date: LocalDate): DayPanchang = withContext(worker) { engines(p).first.day(date) }

    /** Every observance of [year] from both calendars: Hindu ones and well-known Gregorian days. */
    suspend fun observances(p: Place, year: Int): List<Observance> = withContext(worker) {
        (engines(p).second.year(year) + org.sanatan.core.festival.Gregorian.year(year)).sortedBy { it.date }
    }

    suspend fun observancesOn(p: Place, date: LocalDate): List<Observance> = withContext(worker) { engines(p).second.on(date) }

    /** Hindu observances plus well-known Gregorian days on [date], for Today and notifications. */
    suspend fun allOn(p: Place, date: LocalDate): List<Observance> =
        observancesOn(p, date) + org.sanatan.core.festival.Gregorian.on(date)

    /** Upcoming Hindu observances and Gregorian days from [from], in date order. */
    suspend fun upcomingAll(p: Place, from: LocalDate, count: Int): List<Observance> {
        val hindu = upcoming(p, from, count * 3)
        val greg = (org.sanatan.core.festival.Gregorian.year(from.year) + org.sanatan.core.festival.Gregorian.year(from.year + 1)).filter { it.date >= from }
        return (hindu + greg).sortedBy { it.date }.take(count * 3)
    }

    suspend fun upcoming(p: Place, from: LocalDate, count: Int): List<Observance> =
        withContext(worker) { engines(p).second.upcoming(from, count) }

    /** Hindu month and paksha runs covering [year], split at Gregorian month ends. */
    suspend fun hinduSpans(p: Place, year: Int, system: org.sanatan.core.panchang.MonthSystem): List<HinduSpan> = withContext(worker) {
        val (e, _) = engines(p)
        val out = ArrayList<HinduSpan>()
        var d = LocalDate(year, 1, 1)
        while (d.year == year) {
            val t = e.frame(d).sunrise + 1.0 / 1440
            val paksha = e.tithiAt(t).paksha
            val m = e.lunarMonthAt(t)
            val idx = m.index(system, paksha)
            val adhik = m.adhik
            val last = out.lastOrNull()
            if (last != null && last.monthIndex == idx && last.adhik == adhik && last.paksha == paksha && last.end.month == d.month) {
                out[out.size - 1] = last.copy(end = d)
            } else out += HinduSpan(idx, adhik, paksha, d, d)
            d = d.plus(DatePeriod(days = 1))
        }
        out
    }

    suspend fun month(p: Place, year: Int, month: Int): List<MonthCell> = withContext(worker) {
        val (e, f) = engines(p)
        val first = LocalDate(year, month, 1)
        val obs = (f.year(year) + org.sanatan.core.festival.Gregorian.year(year)).map { it.date }.toSet()
        generateSequence(first) { it.plus(DatePeriod(days = 1)) }.takeWhile { it.month.number == month }.map { d ->
            MonthCell(d, e.tithiAt(e.frame(d).sunrise + 1.0 / 1440), d in obs)
        }.toList()
    }
}
