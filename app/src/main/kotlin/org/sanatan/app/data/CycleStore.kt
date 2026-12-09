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
import org.sanatan.core.cycle.CycleRange

/** Optional menstrual cycle tracking. Kept only on this phone: never sent, shared or backed up in share cards. */
data class CycleSettings(
    val enabled: Boolean = false,
    val lastStart: LocalDate? = null,
    val cycleLength: Int = Cycle.DEFAULT_CYCLE,
    val periodLength: Int = Cycle.DEFAULT_PERIOD,
    val remind: Boolean = true,
    val remindDaysBefore: Int = 2,
) {
    val active get() = enabled && lastStart != null

    /** Expected periods touching [from]..[to]; empty when tracking is off. */
    fun periods(from: LocalDate, to: LocalDate): List<CycleRange> {
        val last = lastStart ?: return emptyList()
        if (!enabled) return emptyList()
        return Cycle.periods(last, cycleLength, periodLength, from, to)
    }
}

private val Context.cycleStore by preferencesDataStore(name = "cycle")

class CycleStore(private val context: Context) {
    private object K {
        val enabled = booleanPreferencesKey("enabled")
        val lastStart = stringPreferencesKey("last_start")
        val cycle = intPreferencesKey("cycle_length")
        val period = intPreferencesKey("period_length")
        val remind = booleanPreferencesKey("remind")
        val daysBefore = intPreferencesKey("remind_days_before")
    }

    private fun read(p: Preferences) = CycleSettings(
        enabled = p[K.enabled] ?: false,
        lastStart = p[K.lastStart]?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        cycleLength = Cycle.clampCycle(p[K.cycle] ?: Cycle.DEFAULT_CYCLE),
        periodLength = Cycle.clampPeriod(p[K.period] ?: Cycle.DEFAULT_PERIOD),
        remind = p[K.remind] ?: true,
        remindDaysBefore = (p[K.daysBefore] ?: 2).coerceIn(1, 7),
    )

    val settings: Flow<CycleSettings> = context.cycleStore.data.map(::read)

    suspend fun current() = settings.first()

    suspend fun save(c: CycleSettings) = context.cycleStore.edit { p ->
        p[K.enabled] = c.enabled
        c.lastStart?.let { p[K.lastStart] = it.toString() }
        p[K.cycle] = Cycle.clampCycle(c.cycleLength)
        p[K.period] = Cycle.clampPeriod(c.periodLength)
        p[K.remind] = c.remind
        p[K.daysBefore] = c.remindDaysBefore.coerceIn(1, 7)
    }

    suspend fun setLastStart(d: LocalDate) = context.cycleStore.edit { it[K.lastStart] = d.toString() }

    /** Turns tracking off; with [deleteData] every saved value is erased. */
    suspend fun turnOff(deleteData: Boolean) = context.cycleStore.edit { p ->
        if (deleteData) p.clear()
        p[K.enabled] = false
    }
}
