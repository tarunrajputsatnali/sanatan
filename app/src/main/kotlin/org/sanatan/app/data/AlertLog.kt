package org.sanatan.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * One thing a reminder or alarm told the user about, kept until long past so it can be marked complete.
 * A reminder and an alarm for the same day of the same event share one [key], so they are completed once.
 */
@Serializable
data class AlertEntry(
    val key: String,
    val title: String,
    /** The day of the event or festival, ISO form. */
    val date: String,
    /** The screen that shows it. */
    val route: String,
    /** When it last went off. */
    val firedAt: Long,
    val alarm: Boolean,
    /** When it was marked complete; 0 while it is not. */
    val doneAt: Long = 0,
    /** Notifications still showing for it, cancelled when it is completed. */
    val notificationIds: List<Int> = emptyList(),
) {
    val done get() = doneAt > 0
    val eventId: String? get() = if (key.startsWith(EVENT)) key.removePrefix(EVENT).substringBeforeLast('@') else null

    companion object {
        private const val EVENT = "event:"
        fun eventKey(id: String, date: String) = "$EVENT$id@$date"
        fun festivalKey(observanceKey: String) = "fest:$observanceKey"
    }
}

private val Context.alertStore by preferencesDataStore(name = "alerts")

class AlertLog(private val context: Context) {
    /** The saved preferences as they are, for backup and restore. */
    internal val raw get() = context.alertStore

    private val json = Json { ignoreUnknownKeys = true }
    private val listKey = stringPreferencesKey("list")
    private val ser = ListSerializer(AlertEntry.serializer())

    private fun decode(s: String?): List<AlertEntry> =
        s?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()

    val entries: Flow<List<AlertEntry>> = context.alertStore.data.map { decode(it[listKey]) }

    suspend fun current() = entries.first()

    /** Records that [e] just went off with notification [id]. Something already completed stays completed. */
    suspend fun fired(e: AlertEntry, id: Int) = context.alertStore.edit { p ->
        val all = decode(p[listKey])
        val old = all.firstOrNull { it.key == e.key }
        val merged = e.copy(doneAt = old?.doneAt ?: 0, notificationIds = (old?.notificationIds.orEmpty() + id).distinct())
        val keepFrom = e.firedAt - KEEP_MILLIS
        p[listKey] = json.encodeToString(ser, all.filter { it.key != e.key && it.firedAt > keepFrom } + merged)
    }

    /** Marks [key] complete and returns the entry as it was, or null if there is none. */
    suspend fun complete(key: String, now: Long): AlertEntry? {
        var found: AlertEntry? = null
        context.alertStore.edit { p ->
            p[listKey] = json.encodeToString(ser, decode(p[listKey]).map {
                if (it.key != key) it else { found = it; it.copy(doneAt = now, notificationIds = emptyList()) }
            })
        }
        return found
    }

    private companion object {
        const val KEEP_MILLIS = 400L * 24 * 60 * 60 * 1000
    }
}
