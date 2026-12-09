package org.sanatan.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

enum class Lead { EVENING_BEFORE, MORNING_OF, CUSTOM }

/**
 * A reminder for every occurrence of a festival (catalog id such as "diwali") or of a
 * recurring vrat type (such as "ekadashi").
 */
@Serializable
data class Reminder(
    val targetId: String,
    val nameEn: String,
    val nameHi: String,
    val lead: Lead = Lead.EVENING_BEFORE,
    /** For [Lead.CUSTOM]: minutes after local midnight, and whether it is on the day before. */
    val customMinutes: Int = 19 * 60,
    val customDayBefore: Boolean = true,
    val enabled: Boolean = true,
)

private val Context.reminderStore by preferencesDataStore(name = "reminders")

class ReminderStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val listKey = stringPreferencesKey("list")
    private val lastFiredKey = longPreferencesKey("last_fired")
    private val ser = ListSerializer(Reminder.serializer())

    val reminders: Flow<List<Reminder>> = context.reminderStore.data.map { p ->
        p[listKey]?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()
    }

    suspend fun current() = reminders.first()

    suspend fun upsert(r: Reminder) = context.reminderStore.edit { p ->
        val list = p[listKey]?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()
        p[listKey] = json.encodeToString(ser, list.filter { it.targetId != r.targetId } + r)
    }

    suspend fun remove(targetId: String) = context.reminderStore.edit { p ->
        val list = p[listKey]?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()
        p[listKey] = json.encodeToString(ser, list.filter { it.targetId != targetId })
    }

    suspend fun lastFired(): Long = context.reminderStore.data.first()[lastFiredKey] ?: 0L
    suspend fun setLastFired(t: Long) = context.reminderStore.edit { it[lastFiredKey] = t }

    private val lastEditedKey = longPreferencesKey("last_edited")
    /** When reminders or events last changed: alarms already past at that moment are not caught up. */
    suspend fun lastEdited(): Long = context.reminderStore.data.first()[lastEditedKey] ?: 0L
    suspend fun setLastEdited(t: Long) = context.reminderStore.edit { it[lastEditedKey] = t }
}
