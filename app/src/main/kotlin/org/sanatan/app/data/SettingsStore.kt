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
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.sanatan.core.festival.HolidayRules
import org.sanatan.core.festival.SaturdayRule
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
    /** Automatic notification types the user turned off. */
    val notifyOff: Set<NotifyType> = emptySet(),
    /** On-the-day notification time, minutes after local midnight (default 7 AM). */
    val morningMin: Int = 7 * 60,
    /** Day-before notification time, minutes after local midnight (default 6 PM). */
    val eveningMin: Int = 18 * 60,
    val eveningOn: Boolean = true,
    /** First name for the morning greeting; blank when not given. */
    val name: String = "",
    /** Null when not given. Male hides the cycle feature everywhere. */
    val gender: Gender? = null,
    /** The Name / Language / Gender screen was shown (new installs in onboarding, older installs once after updating). */
    val profileAsked: Boolean = false,
    /** Holiday settings: Sundays count unless turned off; Saturdays and other weekdays only when chosen. */
    val saturdays: SaturdayRule = SaturdayRule.OFF,
    val sundayHoliday: Boolean = true,
    val weeklyOff: Set<DayOfWeek> = emptySet(),
    /** The user's own private holidays, kept on this phone. */
    val customHolidays: List<CustomHoliday> = emptyList(),
) {
    /** The holiday settings, read by the calendars and the leave suggestions alike. */
    val holidayRules get() = HolidayRules(sundayHoliday, saturdays, weeklyOff) { customHolidaysOn(it).isNotEmpty() }
    fun customHolidaysOn(d: LocalDate) = customHolidays.filter { it.occursOn(d) }
    /** A weekly day off, a government holiday or one of the user's own: shown in red on the calendars. */
    fun isHoliday(d: LocalDate) = holidayRules.isHoliday(d)
    /** The cycle feature (setup, filter, dashboard, calendar days, reminders) is never shown to men. */
    val cycleAllowed get() = gender != Gender.MALE
    fun notifies(t: NotifyType) = t !in notifyOff
    /** The on-the-day notification (good morning, today's days and Muhurat). */
    // Always on: the setting to turn it off was removed. "Allow notifications" (the phone's own switch) turns everything off.
    val morningOn get() = true
}

/** A holiday the user added; [date] is ISO (2027-03-05). [yearly] repeats it on that day and month every year. */
@Serializable
data class CustomHoliday(val id: String, val name: String, val date: String, val yearly: Boolean = false) {
    val day: LocalDate get() = LocalDate.parse(date)
    fun occursOn(d: LocalDate): Boolean {
        val own = day
        return if (yearly) own.month == d.month && own.day == d.day else own == d
    }
}

enum class Gender { FEMALE, MALE, OTHER }

/** Kinds of automatic notification, each of which can be turned off in Settings. */
enum class NotifyType(val en: String, val hi: String) {
    /** Stored here for compatibility; shown in Settings as the "On the day" switch, not in the list. */
    MORNING("On the day", "उसी दिन"),
    FESTIVALS("Hindu festivals", "हिंदू त्योहार"),
    EKADASHI("Ekadashi", "एकादशी"),
    PURNIMA("Purnima", "पूर्णिमा"),
    AMAVASYA("Amavasya", "अमावस्या"),
    PRADOSH("Pradosh Vrat", "प्रदोष व्रत"),
    CHATURTHI("Sankashti and Vinayaka Chaturthi", "संकष्टी और विनायक चतुर्थी"),
    SHIVARATRI("Masik Shivaratri", "मासिक शिवरात्रि"),
    SANKRANTI("Sankranti", "संक्रांति"),
    VRATS("Other vrats and jayantis", "अन्य व्रत और जयंती"),
    GREGORIAN("National and Gregorian days", "राष्ट्रीय और अंग्रेज़ी कैलेंडर के दिन"),
    ;

    companion object {
        /** Which setting covers an observance; null for ones never announced (periods, Panchak). */
        fun of(o: org.sanatan.core.festival.Observance): NotifyType? = if (o.minor) null else when (o.recurring?.name) {
            "EKADASHI" -> EKADASHI
            "PURNIMA" -> PURNIMA
            "AMAVASYA" -> AMAVASYA
            "PRADOSH" -> PRADOSH
            "SANKASHTI", "VINAYAKA" -> CHATURTHI
            "MASIK_SHIVARATRI" -> SHIVARATRI
            "SANKRANTI" -> SANKRANTI
            "PANCHAK" -> null
            else -> when (o.category.name) {
                "FESTIVAL" -> FESTIVALS
                "SANKRANTI" -> FESTIVALS
                "VRAT", "JAYANTI" -> VRATS
                "GREGORIAN" -> GREGORIAN
                else -> null
            }
        }
    }
}

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {
    /** The saved preferences as they are, for backup and restore. */
    internal val raw get() = context.dataStore

    private val json = Json { ignoreUnknownKeys = true }

    private object K {
        val lang = stringPreferencesKey("lang")
        val place = stringPreferencesKey("place")
        val recent = stringPreferencesKey("recent")
        val month = stringPreferencesKey("month_system")
        val use24h = booleanPreferencesKey("use24h")
        val digits = booleanPreferencesKey("devanagari_digits")
        val onboarded = booleanPreferencesKey("onboarded")
        val notifyOff = stringPreferencesKey("notify_off")
        val morningMin = intPreferencesKey("morning_min")
        val eveningMin = intPreferencesKey("evening_min")
        val eveningOn = booleanPreferencesKey("evening_on")
        val name = stringPreferencesKey("name")
        val gender = stringPreferencesKey("gender")
        val profileAsked = booleanPreferencesKey("profile_asked")
        /** The on/off switch older installs saved; read only until [saturdays] is written. */
        val saturdayHoliday = booleanPreferencesKey("saturday_holiday")
        val saturdays = stringPreferencesKey("saturday_rule")
        val sundayHoliday = booleanPreferencesKey("sunday_holiday")
        val weeklyOff = stringPreferencesKey("weekly_off")
        val customHolidays = stringPreferencesKey("custom_holidays")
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
        notifyOff = p[K.notifyOff].orEmpty().split(',').mapNotNull { n -> runCatching { NotifyType.valueOf(n) }.getOrNull() }.toSet(),
        morningMin = p[K.morningMin] ?: (7 * 60),
        eveningMin = p[K.eveningMin] ?: (18 * 60),
        eveningOn = p[K.eveningOn] ?: true,
        name = p[K.name].orEmpty(),
        gender = p[K.gender]?.let { runCatching { Gender.valueOf(it) }.getOrNull() },
        // Anyone who finished onboarding before this screen existed is asked once.
        profileAsked = p[K.profileAsked] ?: false,
        saturdays = p[K.saturdays]?.let { runCatching { SaturdayRule.valueOf(it) }.getOrNull() }
            ?: if (p[K.saturdayHoliday] == true) SaturdayRule.ALL else SaturdayRule.OFF,
        sundayHoliday = p[K.sundayHoliday] ?: true,
        weeklyOff = p[K.weeklyOff].orEmpty().split(',').mapNotNull { n -> runCatching { DayOfWeek.valueOf(n) }.getOrNull() }.toSet(),
        customHolidays = p[K.customHolidays]?.let { runCatching { json.decodeFromString(ListSerializer(CustomHoliday.serializer()), it) }.getOrNull() }
            .orEmpty().filter { runCatching { it.day }.isSuccess },
    )

    val settings: Flow<AppSettings> = context.dataStore.data.map(::read)

    suspend fun current(): AppSettings = settings.first()

    suspend fun setLang(l: Lang) = context.dataStore.edit { it[K.lang] = l.name }
    suspend fun setMonthSystem(m: MonthSystem) = context.dataStore.edit { it[K.month] = m.name }
    suspend fun setSaturdays(r: SaturdayRule) { context.dataStore.edit { it[K.saturdays] = r.name } }
    suspend fun setSundayHoliday(v: Boolean) { context.dataStore.edit { it[K.sundayHoliday] = v } }
    suspend fun setWeeklyOff(day: DayOfWeek, on: Boolean) {
        context.dataStore.edit { prefs ->
            val days = read(prefs).weeklyOff.let { if (on) it + day else it - day }
            prefs[K.weeklyOff] = days.joinToString(",") { it.name }
        }
    }
    /** Adds the holiday, or replaces the one with the same id. */
    suspend fun saveHoliday(h: CustomHoliday) = editHolidays { list -> list.filter { it.id != h.id } + h }
    suspend fun deleteHoliday(id: String) = editHolidays { list -> list.filter { it.id != id } }
    private suspend fun editHolidays(change: (List<CustomHoliday>) -> List<CustomHoliday>) {
        context.dataStore.edit { prefs ->
            prefs[K.customHolidays] = json.encodeToString(ListSerializer(CustomHoliday.serializer()), change(read(prefs).customHolidays))
        }
    }
    suspend fun setUse24h(v: Boolean) = context.dataStore.edit { it[K.use24h] = v }
    suspend fun setDevanagariDigits(v: Boolean) = context.dataStore.edit { it[K.digits] = v }
    suspend fun setNotify(t: NotifyType, on: Boolean) = context.dataStore.edit { prefs ->
        val off = read(prefs).notifyOff.let { if (on) it - t else it + t }
        prefs[K.notifyOff] = off.joinToString(",") { it.name }
    }
    suspend fun setMorningMin(m: Int) = context.dataStore.edit { it[K.morningMin] = m }
    suspend fun setEveningMin(m: Int) = context.dataStore.edit { it[K.eveningMin] = m }
    suspend fun setEveningOn(v: Boolean) = context.dataStore.edit { it[K.eveningOn] = v }
    suspend fun setProfile(name: String, gender: Gender?) = context.dataStore.edit {
        it[K.name] = name.trim().take(40)
        if (gender != null) it[K.gender] = gender.name else it.remove(K.gender)
        it[K.profileAsked] = true
    }
    suspend fun setOnboarded() = context.dataStore.edit { it[K.onboarded] = true }

    suspend fun setPlace(p: Place) = context.dataStore.edit { prefs ->
        val old = read(prefs)
        prefs[K.place] = json.encodeToString(SavedPlace.serializer(), SavedPlace.of(p))
        val recent = (listOf(p) + old.recent).distinctBy { it.name + it.latitude }.take(6)
        prefs[K.recent] = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(SavedPlace.serializer()), recent.map(SavedPlace::of))
    }
}
