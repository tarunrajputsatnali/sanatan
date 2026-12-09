package org.sanatan.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.sanatan.core.events.Occurrence
import org.sanatan.core.events.Repeat
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** When a personal event's alarm rings. */
enum class EventLead { DAY_BEFORE, ON_DAY, SPECIFIC }

/** A personal event (marriage, birthday, anniversary ...), kept only on this phone. */
@Serializable
data class PersonalEvent(
    val id: String,
    val name: String,
    
    val date: String,
    val allDay: Boolean = true,
    /** Start time, minutes after local midnight, when not all day. */
    val minutes: Int = 0,
    val repeat: Repeat = Repeat.NEVER,
    /** Optional free text shown with the event and in its alarm. */
    val notes: String = "",
    val remind: Boolean = true,
    val lead: EventLead = EventLead.ON_DAY,
    /** Alarm time, minutes after local midnight. */
    val remindMinutes: Int = 8 * 60,
    /** Alert day: this many days before the event (0 on the day, 1 the day before, -1 the day after). */
    val remindOffsetDays: Int = 0,
    /** Notification or alarm. Older saves were all alarms. */
    val style: AlertStyle = AlertStyle.REMIND,
) {
    val start: LocalDate get() = LocalDate.parse(date)

    fun occursOn(d: LocalDate) = Occurrence.occursOn(start, repeat, d)

    fun occurrences(from: LocalDate, to: LocalDate) = Occurrence.dates(start, repeat, from, to)

    /** When the alarm rings for the occurrence on [occurrence]. */
    fun alarmAt(occurrence: LocalDate, zone: TimeZone): Instant =
        occurrence.minus(DatePeriod(days = remindOffsetDays)).atStartOfDayIn(zone) + remindMinutes.minutes
}

private val Context.eventStore by preferencesDataStore(name = "events")

class EventStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val listKey = stringPreferencesKey("list")
    private val ser = ListSerializer(PersonalEvent.serializer())

    private fun decode(s: String?): List<PersonalEvent> =
        s?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()

    val events: Flow<List<PersonalEvent>> = context.eventStore.data.map { decode(it[listKey]) }

    suspend fun current() = events.first()

    suspend fun upsert(e: PersonalEvent) = context.eventStore.edit { p ->
        p[listKey] = json.encodeToString(ser, decode(p[listKey]).filter { it.id != e.id } + e)
    }

    suspend fun remove(id: String) = context.eventStore.edit { p ->
        p[listKey] = json.encodeToString(ser, decode(p[listKey]).filter { it.id != id })
    }
}
