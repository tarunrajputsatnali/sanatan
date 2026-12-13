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

/** How an alert reaches the user: NOTIFY is a normal notification, REMIND rings like an alarm. */
enum class AlertStyle { NOTIFY, REMIND }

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
    val style: AlertStyle = AlertStyle.REMIND,
    /** Days from the occasion (negative before, 0 on the day, positive after). Null on older saves: see [lead]. */
    val dayOffset: Int? = null,
    /** Minutes after local midnight. Null on older saves: see [lead]. */
    val atMinutes: Int? = null,
) {
    /** One festival or vrat can have one notification and one reminder. */
    val key get() = "$targetId#$style"

    val offset: Int get() = dayOffset ?: when (lead) {
        Lead.EVENING_BEFORE -> -1
        Lead.MORNING_OF -> 0
        Lead.CUSTOM -> if (customDayBefore) -1 else 0
    }

    val minutes: Int get() = atMinutes ?: when (lead) {
        Lead.EVENING_BEFORE -> 19 * 60
        Lead.MORNING_OF -> 6 * 60
        Lead.CUSTOM -> customMinutes
    }

    companion object {
        /** A new alert at the usual time: a notification the evening before, a reminder on the morning of the day. */
        fun new(targetId: String, en: String, hi: String, style: AlertStyle) = Reminder(
            targetId, en, hi, style = style,
            dayOffset = if (style == AlertStyle.NOTIFY) -1 else 0,
            atMinutes = if (style == AlertStyle.NOTIFY) 19 * 60 else 6 * 60,
        )
    }
}

private val Context.reminderStore by preferencesDataStore(name = "reminders")

class ReminderStore(private val context: Context) {
    /** The saved preferences as they are, for backup and restore. */
    internal val raw get() = context.reminderStore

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
        p[listKey] = json.encodeToString(ser, list.filter { it.key != r.key } + r)
    }

    /** Replaces [old] with [new] (style may change, so the key may too), keeping the list order. */
    suspend fun replace(old: Reminder, new: Reminder) = context.reminderStore.edit { p ->
        val list = p[listKey]?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()
        val kept = list.filter { it.key != new.key }
        val i = kept.indexOfFirst { it.key == old.key }
        p[listKey] = json.encodeToString(ser, if (i < 0) kept + new else kept.toMutableList().also { it[i] = new })
    }

    /** Removes one alert (the notification or the reminder of a festival). */
    suspend fun remove(r: Reminder) = context.reminderStore.edit { p ->
        val list = p[listKey]?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()
        p[listKey] = json.encodeToString(ser, list.filter { it.key != r.key })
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
