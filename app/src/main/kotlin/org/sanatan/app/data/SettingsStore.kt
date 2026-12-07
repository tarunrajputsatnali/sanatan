package org.sanatan.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.sanatan.core.i18n.Lang
import org.sanatan.core.panchang.MonthSystem
import org.sanatan.core.panchang.Place

@Serializable
data class SavedPlace(
    val name: String,
    val nameHi: String? = null,
    val latitude: Double,
    val longitude: Double,
    val timeZone: String,
    val country: String = "",
) {
    fun toPlace() = Place(name, latitude, longitude, timeZone, nameHi, country)
    companion object {
        fun of(p: Place) = SavedPlace(p.name, p.nameHi, p.latitude, p.longitude, p.timeZone, p.country)
        /** Default before the user picks: New Delhi, with the coordinates Drik Panchang uses. (guess) */
        val NEW_DELHI = SavedPlace("New Delhi", "नई दिल्ली", 28.6356, 77.2244, "Asia/Kolkata", "IN")
    }
}

data class AppSettings(
    val lang: Lang = Lang.EN,
    val place: Place = SavedPlace.NEW_DELHI.toPlace(),
    val recent: List<Place> = emptyList(),
    val monthSystem: MonthSystem = MonthSystem.PURNIMANTA,
    val use24h: Boolean = false,
    val devanagariDigits: Boolean = false,
    val onboarded: Boolean = false,
)

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object K {
        val lang = stringPreferencesKey("lang")
        val place = stringPreferencesKey("place")
        val recent = stringPreferencesKey("recent")
        val month = stringPreferencesKey("month_system")
        val use24h = booleanPreferencesKey("use24h")
        val digits = booleanPreferencesKey("devanagari_digits")
        val onboarded = booleanPreferencesKey("onboarded")
    }

    private fun read(p: Preferences) = AppSettings(
        lang = p[K.lang]?.let { runCatching { Lang.valueOf(it) }.getOrNull() } ?: Lang.EN,
        place = p[K.place]?.let { runCatching { json.decodeFromString<SavedPlace>(it).toPlace() }.getOrNull() }
            ?: SavedPlace.NEW_DELHI.toPlace(),
        recent = p[K.recent]?.let { runCatching { json.decodeFromString<List<SavedPlace>>(it).map { s -> s.toPlace() } }.getOrNull() }
            ?: emptyList(),
        monthSystem = p[K.month]?.let { runCatching { MonthSystem.valueOf(it) }.getOrNull() } ?: MonthSystem.PURNIMANTA,
        use24h = p[K.use24h] ?: false,
        devanagariDigits = p[K.digits] ?: false,
        onboarded = p[K.onboarded] ?: false,
    )

    val settings: Flow<AppSettings> = context.dataStore.data.map(::read)

    suspend fun current(): AppSettings = settings.first()

    suspend fun setLang(l: Lang) = context.dataStore.edit { it[K.lang] = l.name }
    suspend fun setMonthSystem(m: MonthSystem) = context.dataStore.edit { it[K.month] = m.name }
    suspend fun setUse24h(v: Boolean) = context.dataStore.edit { it[K.use24h] = v }
    suspend fun setDevanagariDigits(v: Boolean) = context.dataStore.edit { it[K.digits] = v }
    suspend fun setOnboarded() = context.dataStore.edit { it[K.onboarded] = true }

    suspend fun setPlace(p: Place) = context.dataStore.edit { prefs ->
        val old = read(prefs)
        prefs[K.place] = json.encodeToString(SavedPlace.serializer(), SavedPlace.of(p))
        val recent = (listOf(p) + old.recent).distinctBy { it.name + it.latitude }.take(6)
        prefs[K.recent] = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(SavedPlace.serializer()), recent.map(SavedPlace::of))
    }
}
