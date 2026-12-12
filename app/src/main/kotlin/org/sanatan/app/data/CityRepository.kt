package org.sanatan.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.sanatan.core.panchang.Place
import org.sanatan.core.text.SoundKey
import kotlin.math.cos
import kotlin.math.sqrt

/** Offline list of about 34,000 cities (GeoNames, population over 15,000), sorted by population. */
class CityRepository(private val context: Context) {
    private class Row(val place: Place, val key: String, val keyHi: String) {
        /** Sound of the English name, for Hindi searches of towns with no Hindi name in the list. */
        val sound: String by lazy { SoundKey.ofLatin(place.name) }
    }

    @Volatile private var rows: List<Row>? = null
    @Volatile private var countries: Map<String, String> = emptyMap()

    private fun load(): List<Row> {
        rows?.let { return it }
        synchronized(this) {
            rows?.let { return it }
            countries = context.assets.open("countries.tsv").bufferedReader().readLines()
                .mapNotNull { l -> l.split('\t').takeIf { it.size >= 2 }?.let { it[0] to it[1] } }.toMap()
            val out = ArrayList<Row>(35000)
            context.assets.open("cities.tsv").bufferedReader().useLines { lines ->
                for (l in lines) {
                    if (l.startsWith("#")) continue
                    val p = l.split('\t')
                    if (p.size < 7) continue
                    val place = Place(
                        name = p[0], nameHi = p[1].ifBlank { null },
                        latitude = p[2].toDouble(), longitude = p[3].toDouble(),
                        timeZone = p[5], country = p[4],
                    )
                    out += Row(place, p[0].lowercase(), p[1])
                }
            }
            rows = out
            return out
        }
    }

    fun countryName(code: String): String = countries[code] ?: code

    suspend fun search(query: String, limit: Int = 50): List<Place> = withContext(Dispatchers.IO) {
        val all = load()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@withContext all.filter { it.place.country == "IN" }.take(limit).map { it.place }
        val starts = all.filter { it.key.startsWith(q) || it.keyHi.startsWith(query.trim()) }
        val contains = if (starts.size < limit) all.filter { (it.key.contains(q) || it.keyHi.contains(query.trim())) && it !in starts } else emptyList()
        var found = starts + contains
        // Typed in Hindi: most towns have only an English name in the list, so also match by sound
        // (सतना finds Satna). Same sound first, then names that start with it; bigger towns first within each.
        if (found.size < limit && SoundKey.isDevanagari(query)) {
            val key = SoundKey.ofHindi(query)
            if (key.isNotEmpty()) {
                val seen = found.toHashSet()
                val prefix = all.filter { it !in seen && it.sound.startsWith(key) }
                found = found + prefix.filter { it.sound == key } + prefix.filter { it.sound != key }
            }
        }
        found.take(limit).map { it.place }
    }

    suspend fun nearest(lat: Double, lon: Double): Place? = withContext(Dispatchers.IO) {
        val k = cos(Math.toRadians(lat))
        load().minByOrNull {
            val dy = it.place.latitude - lat
            val dx = (it.place.longitude - lon) * k
            sqrt(dx * dx + dy * dy)
        }?.place
    }
}
