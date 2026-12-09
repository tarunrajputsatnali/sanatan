package org.sanatan.app.data

import android.content.Context
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.sanatan.core.festival.Category
import org.sanatan.core.festival.FestivalEngine
import org.sanatan.core.festival.Gregorian
import org.sanatan.core.festival.Observance
import org.sanatan.core.festival.RecurringType
import org.sanatan.core.panchang.DayPanchang
import org.sanatan.core.panchang.MonthSystem
import org.sanatan.core.panchang.Paksha
import org.sanatan.core.panchang.PanchangEngine
import org.sanatan.core.panchang.Place
import org.sanatan.core.panchang.Tithi
import java.io.File
import kotlin.time.Instant

/** A run of days that share one Hindu month and paksha (named at sunrise). */
data class HinduSpan(val monthIndex: Int, val adhik: Boolean, val paksha: Paksha, val start: LocalDate, val end: LocalDate)

/** A cell of the month grid. [tithi] is null until worked out. */
data class MonthCell(val date: LocalDate, val tithi: Tithi?, val hasObservance: Boolean)

/**
 * All Panchang work runs on one background thread, because the engines keep caches and
 * are not thread safe. One engine pair is kept per place.
 *
 * Festival years, month grids and Hindu month spans are also kept on disk, per city and
 * [ENGINE_VERSION], so screens open instantly after the first run (and after the background
 * precompute, see [PrecomputeWorker]).
 */
class PanchangRepository(context: Context) {
    @OptIn(ExperimentalCoroutinesApi::class)
    private val worker = Dispatchers.Default.limitedParallelism(1)
    private val engines = LinkedHashMap<String, Pair<PanchangEngine, FestivalEngine>>()
    private val memYears = HashMap<String, List<Observance>>()
    private val memMonths = HashMap<String, List<Int>>()
    private val root = File(context.filesDir, "panchang-cache/$ENGINE_VERSION")
    private val json = Json { ignoreUnknownKeys = true }

    private fun key(p: Place) = "${p.latitude},${p.longitude},${p.timeZone}"
    private fun dir(p: Place) = File(root, key(p).hashCode().toUInt().toString(16)).apply { mkdirs() }

    private fun engines(p: Place): Pair<PanchangEngine, FestivalEngine> = engines.getOrPut(key(p)) {
        if (engines.size >= 3) engines.remove(engines.keys.first())
        val e = PanchangEngine(p)
        e to FestivalEngine(e)
    }

    private inline fun <T> timed(what: String, block: () -> T): T {
        val t0 = SystemClock.elapsedRealtime()
        return block().also { Log.i(TAG, "$what ${SystemClock.elapsedRealtime() - t0} ms") }
    }

    /**
     * The day view has its own thread and engine, so Today never waits behind a festival year
     * or the background precompute (engines are not thread safe, so they are not shared).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val dayWorker = Dispatchers.Default.limitedParallelism(1)
    private val dayEngines = LinkedHashMap<String, PanchangEngine>()

    suspend fun day(p: Place, date: LocalDate): DayPanchang = withContext(dayWorker) {
        val e = dayEngines.getOrPut(key(p)) { if (dayEngines.size >= 3) dayEngines.remove(dayEngines.keys.first()); PanchangEngine(p) }
        timed("day $date") { e.day(date) }
    }

    // ---------------------------------------------------------------- festival years

    /** True when [year] is already worked out for [p] (memory or disk): no waiting. */
    fun hasYear(p: Place, year: Int) = "${key(p)}|$year" in memYears || File(dir(p), "obs-$year.json").exists()

    /** Every observance of [year] from both calendars: Hindu ones and well-known Gregorian days. */
    suspend fun observances(p: Place, year: Int): List<Observance> = withContext(worker) {
        val k = "${key(p)}|$year"
        memYears[k]?.let { return@withContext it }
        val file = File(dir(p), "obs-$year.json")
        val fromDisk = if (file.exists()) timed("year $year from disk") {
            runCatching { json.decodeFromString(ListSerializer(ObsDto.serializer()), file.readText()).map { it.toObservance() } }.getOrNull()
        } else null
        val list = fromDisk ?: timed("year $year computed") {
            (engines(p).second.year(year) + Gregorian.year(year)).sortedBy { it.date }
        }.also { l -> runCatching { file.writeText(json.encodeToString(ListSerializer(ObsDto.serializer()), l.map(ObsDto::of))) } }
        memYears[k] = list
        list
    }

    /** Observances on [date], both calendars; periods count on every day they cover. */
    suspend fun allOn(p: Place, date: LocalDate): List<Observance> = observances(p, date.year).filter {
        it.date == date || (it.category == Category.PERIOD && it.endDate != null && it.date <= date && date <= it.endDate!!)
    }

    /** Upcoming observances of both calendars from [from], in date order. */
    suspend fun upcomingAll(p: Place, from: LocalDate, count: Int): List<Observance> {
        val first = observances(p, from.year).filter { it.date >= from && !it.minor }
        val list = if (first.size >= count * 3) first else org.sanatan.core.festival.mergeYears(first, observances(p, from.year + 1).filter { !it.minor })
        return list.take(count * 3)
    }

    // ---------------------------------------------------------------- month grids

    /** Tithi at sunrise for each day of the month (fast, cached). */
    suspend fun monthTithis(p: Place, year: Int, month: Int): List<MonthCell> = withContext(worker) {
        val days = generateSequence(LocalDate(year, month, 1)) { it.plus(DatePeriod(days = 1)) }.takeWhile { it.month.number == month }.toList()
        val k = "${key(p)}|$year-$month"
        val nums = memMonths[k] ?: run {
            val file = File(dir(p), "month-$year-$month.txt")
            val disk = if (file.exists()) file.readText().split(',').mapNotNull { it.toIntOrNull() }.takeIf { it.size == days.size } else null
            disk ?: timed("month $year-$month computed") {
                val e = engines(p).first
                days.map { d -> e.tithiAt(e.frame(d).sunrise + 1.0 / 1440).number }
            }.also { runCatching { file.writeText(it.joinToString(",")) } }
        }
        memMonths[k] = nums
        days.mapIndexed { i, d -> MonthCell(d, Tithi(nums[i]), false) }
    }

    /** Month grid with festival dots (needs the year's observances). */
    suspend fun month(p: Place, year: Int, month: Int): List<MonthCell> {
        val cells = monthTithis(p, year, month)
        val obs = observances(p, year).filter { !it.minor }.map { it.date }.toSet()
        return cells.map { it.copy(hasObservance = it.date in obs) }
    }

    // ---------------------------------------------------------------- Hindu month spans

    /** Hindu month and paksha runs covering [year], split at Gregorian month ends. */
    suspend fun hinduSpans(p: Place, year: Int, system: MonthSystem): List<HinduSpan> = withContext(worker) {
        val file = File(dir(p), "spans-$year-${system.name}.json")
        if (file.exists()) runCatching {
            return@withContext json.decodeFromString(ListSerializer(SpanDto.serializer()), file.readText()).map { it.toSpan() }
        }
        val (e, _) = engines(p)
        val out = ArrayList<HinduSpan>()
        var d = LocalDate(year, 1, 1)
        timed("spans $year computed") {
            while (d.year == year) {
                val t = e.frame(d).sunrise + 1.0 / 1440
                val paksha = e.tithiAt(t).paksha
                val m = e.lunarMonthAt(t)
                val idx = m.index(system, paksha)
                val last = out.lastOrNull()
                if (last != null && last.monthIndex == idx && last.adhik == m.adhik && last.paksha == paksha && last.end.month == d.month) {
                    out[out.size - 1] = last.copy(end = d)
                } else out += HinduSpan(idx, m.adhik, paksha, d, d)
                d = d.plus(DatePeriod(days = 1))
            }
        }
        runCatching { file.writeText(json.encodeToString(ListSerializer(SpanDto.serializer()), out.map(SpanDto::of))) }
        out
    }

    /** Removes cached data of older engine versions. */
    fun pruneOldVersions() {
        root.parentFile?.listFiles()?.filter { it.name != ENGINE_VERSION }?.forEach { it.deleteRecursively() }
    }

    companion object {
        /** Bump whenever the core's results can change, so stale cached dates are not shown. */
        const val ENGINE_VERSION = "core-2026-12-08d"
        const val TAG = "SanatanTiming"
    }
}

@Serializable
private data class ObsDto(
    val key: String, val id: String, val recurring: String? = null, val category: String,
    val nameEn: String, val nameHi: String, val aboutEn: String, val aboutHi: String, val ruleEn: String,
    val date: String, val endDate: String? = null,
    val start: Long? = null, val end: Long? = null, val paranaStart: Long? = null, val paranaEnd: Long? = null,
    val minor: Boolean = false, val ruleHi: String = "",
) {
    fun toObservance() = Observance(
        key, id, recurring?.let { RecurringType.valueOf(it) }, Category.valueOf(category), nameEn, nameHi, aboutEn, aboutHi, ruleEn,
        LocalDate.parse(date), endDate?.let { LocalDate.parse(it) },
        start?.let { Instant.fromEpochMilliseconds(it) }, end?.let { Instant.fromEpochMilliseconds(it) },
        paranaStart?.let { Instant.fromEpochMilliseconds(it) }, paranaEnd?.let { Instant.fromEpochMilliseconds(it) }, minor, ruleHi,
    )
    companion object {
        fun of(o: Observance) = ObsDto(
            o.key, o.id, o.recurring?.name, o.category.name, o.nameEn, o.nameHi, o.aboutEn, o.aboutHi, o.ruleEn,
            o.date.toString(), o.endDate?.toString(), o.start?.toEpochMilliseconds(), o.end?.toEpochMilliseconds(),
            o.paranaStart?.toEpochMilliseconds(), o.paranaEnd?.toEpochMilliseconds(), o.minor, o.ruleHi,
        )
    }
}

@Serializable
private data class SpanDto(val m: Int, val adhik: Boolean, val paksha: String, val start: String, val end: String) {
    fun toSpan() = HinduSpan(m, adhik, Paksha.valueOf(paksha), LocalDate.parse(start), LocalDate.parse(end))
    companion object { fun of(s: HinduSpan) = SpanDto(s.monthIndex, s.adhik, s.paksha.name, s.start.toString(), s.end.toString()) }
}
