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

    suspend fun observances(p: Place, year: Int): List<Observance> = withContext(worker) { engines(p).second.year(year) }

    suspend fun observancesOn(p: Place, date: LocalDate): List<Observance> = withContext(worker) { engines(p).second.on(date) }

    suspend fun upcoming(p: Place, from: LocalDate, count: Int): List<Observance> =
        withContext(worker) { engines(p).second.upcoming(from, count) }

    suspend fun month(p: Place, year: Int, month: Int): List<MonthCell> = withContext(worker) {
        val (e, f) = engines(p)
        val first = LocalDate(year, month, 1)
        val obs = f.year(year).map { it.date }.toSet()
        generateSequence(first) { it.plus(DatePeriod(days = 1)) }.takeWhile { it.month.number == month }.map { d ->
            MonthCell(d, e.tithiAt(e.frame(d).sunrise + 1.0 / 1440), d in obs)
        }.toList()
    }
}
