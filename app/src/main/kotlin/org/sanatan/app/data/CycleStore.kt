package org.sanatan.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import org.sanatan.core.cycle.Cycle
import org.sanatan.core.cycle.CycleHistory
import org.sanatan.core.cycle.CycleRange

/** Optional menstrual cycle tracking. Kept only on this phone: never sent, shared or backed up in share cards. */
data class CycleSettings(
    val enabled: Boolean = false,
    val lastStart: LocalDate? = null,
    val cycleLength: Int = Cycle.DEFAULT_CYCLE,
    val periodLength: Int = Cycle.DEFAULT_PERIOD,
    val remind: Boolean = true,
    val remindDaysBefore: Int = 2,
    /** Notification (default, discreet) or an alarm. */
    val remindStyle: AlertStyle = AlertStyle.NOTIFY,
    /** Time of the reminder, minutes after local midnight. */
    val remindMinutes: Int = 9 * 60,
    /** Every logged period start, oldest first. */
    val history: List<LocalDate> = emptyList(),
) {
    val active get() = enabled && lastStart != null

    /** Length used for predictions: the logged average once there is history, else what the user entered. */
    val effectiveCycle get() = CycleHistory.effectiveCycle(history, cycleLength)

    val insights get() = CycleHistory.insights(history)

    /** Expected periods touching [from]..[to]; empty when tracking is off. */
    fun periods(from: LocalDate, to: LocalDate): List<CycleRange> {
        val last = lastStart ?: return emptyList()
        if (!enabled) return emptyList()
        return Cycle.periods(last, effectiveCycle, periodLength, from, to)
    }

    /** Days to ask "Did it start?" after the next expected start. */
    fun checkDays(): List<LocalDate> = if (!active) emptyList() else CycleHistory.checkDays(lastStart!!, effectiveCycle)
}

private val Context.cycleStore by preferencesDataStore(name = "cycle")

class CycleStore(private val context: Context) {
    /** The saved preferences as they are, for backup and restore. */
    internal val raw get() = context.cycleStore

    private object K {
        val enabled = booleanPreferencesKey("enabled")
        val lastStart = stringPreferencesKey("last_start")
        val cycle = intPreferencesKey("cycle_length")
        val period = intPreferencesKey("period_length")
        val remind = booleanPreferencesKey("remind")
        val daysBefore = intPreferencesKey("remind_days_before")
        val history = stringPreferencesKey("history")
        val style = stringPreferencesKey("remind_style")
        val minutes = intPreferencesKey("remind_minutes")
    }

    private fun parseHistory(p: Preferences): List<LocalDate> =
        (p[K.history] ?: "").split(',').mapNotNull { s -> s.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() } }

    private fun read(p: Preferences): CycleSettings {
        val entered = p[K.lastStart]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        // The setup date counts as the first log; older installs had no history yet.
        val history = parseHistory(p).let { h -> if (entered != null && entered !in h) CycleHistory.add(h, entered) else h.sorted() }
        return CycleSettings(
        enabled = p[K.enabled] ?: false,
        lastStart = history.maxOrNull() ?: entered,
        history = history,
        cycleLength = Cycle.clampCycle(p[K.cycle] ?: Cycle.DEFAULT_CYCLE),
        periodLength = Cycle.clampPeriod(p[K.period] ?: Cycle.DEFAULT_PERIOD),
        remind = p[K.remind] ?: true,
        remindDaysBefore = (p[K.daysBefore] ?: 2).coerceIn(0, 366),
        remindStyle = p[K.style]?.let { runCatching { AlertStyle.valueOf(it) }.getOrNull() } ?: AlertStyle.NOTIFY,
        remindMinutes = (p[K.minutes] ?: (9 * 60)).coerceIn(0, 24 * 60 - 1),
        )
    }

    val settings: Flow<CycleSettings> = context.cycleStore.data.map(::read)

    suspend fun current() = settings.first()

    suspend fun save(c: CycleSettings) = context.cycleStore.edit { p ->
        p[K.enabled] = c.enabled
        c.lastStart?.let {
            p[K.lastStart] = it.toString()
            p[K.history] = CycleHistory.add(parseHistory(p), it).joinToString(",")
        }
        p[K.cycle] = Cycle.clampCycle(c.cycleLength)
        p[K.period] = Cycle.clampPeriod(c.periodLength)
        p[K.remind] = c.remind
        p[K.daysBefore] = c.remindDaysBefore.coerceIn(0, 366)
        p[K.style] = c.remindStyle.name
        p[K.minutes] = c.remindMinutes.coerceIn(0, 24 * 60 - 1)
    }

    /** Changes only the reminder (from the Reminders tab). */
    suspend fun setReminder(on: Boolean, style: AlertStyle, daysBefore: Int, minutes: Int) = context.cycleStore.edit { p ->
        p[K.remind] = on
        p[K.style] = style.name
        p[K.daysBefore] = daysBefore.coerceIn(0, 366)
        p[K.minutes] = minutes.coerceIn(0, 24 * 60 - 1)
    }

    /** Saves the setup and the earlier starts entered with it (at most [CycleHistory.SETUP_LOGS] in all). */
    suspend fun saveWithLogs(c: CycleSettings, earlier: List<LocalDate>) {
        save(c)
        for (d in earlier.take(CycleHistory.SETUP_LOGS - 1)) logStart(d)
    }

    /** Logs a period start (today or any past day). A log close to an existing one corrects it. */
    suspend fun logStart(d: LocalDate) = context.cycleStore.edit { p ->
        val h = CycleHistory.add(parseHistory(p), d)
        p[K.history] = h.joinToString(",")
        p[K.lastStart] = h.max().toString()
    }

    /** Removes one logged start, for a mistaken entry. */
    suspend fun removeStart(d: LocalDate) = context.cycleStore.edit { p ->
        val h = parseHistory(p).filter { it != d }
        p[K.history] = h.joinToString(",")
        if (h.isEmpty()) p.remove(K.lastStart) else p[K.lastStart] = h.max().toString()
    }

    /** Turns tracking off; with [deleteData] every saved value is erased. */
    suspend fun turnOff(deleteData: Boolean) = context.cycleStore.edit { p ->
        if (deleteData) p.clear()
        p[K.enabled] = false
    }
}
