package org.sanatan.core.festival

import kotlinx.datetime.LocalDate

/**
 * Gazetted holidays of Central Government offices in Delhi / New Delhi, copied from Annexure I of the
 * Department of Personnel and Training office memorandum F.No.12/2/2023-JCA for each year:
 * 2025 dated 9 July 2024, 2026 dated 3 July 2025, 2027 dated 16 July 2026.
 * State governments and offices outside Delhi have their own lists.
 *
 * To add a year: append it to [YEARS] and give every row one more column, taken from that year's memorandum.
 */
object GazettedHolidays {
    /** [moonSighting]: the memorandum says this date may change when the Moon is sighted. */
    data class Holiday(val date: LocalDate, val nameEn: String, val nameHi: String, val moonSighting: Boolean = false)

    /** One holiday across the years of [YEARS], each as month to day; null where that year's list does not have it. */
    private class Row(val en: String, val hi: String, val y2025: Pair<Int, Int>?, val y2026: Pair<Int, Int>?, val y2027: Pair<Int, Int>?, val moon: Boolean = false) {
        val days get() = listOf(y2025, y2026, y2027)
    }

    private val YEARS = listOf(2025, 2026, 2027)

    private val TABLE = listOf(
        Row("Republic Day", "गणतंत्र दिवस", 1 to 26, 1 to 26, 1 to 26),
        Row("Maha Shivaratri", "महाशिवरात्रि", 2 to 26, null, null),
        Row("Holi", "होली", 3 to 14, 3 to 4, 3 to 23),
        Row("Id-ul-Fitr", "ईद-उल-फ़ित्र", 3 to 31, 3 to 21, 3 to 10, moon = true),
        Row("Ram Navami", "राम नवमी", null, 3 to 26, 4 to 15),
        Row("Mahavir Jayanti", "महावीर जयंती", 4 to 10, 3 to 31, 4 to 19),
        Row("Good Friday", "गुड फ्राइडे", 4 to 18, 4 to 3, 3 to 26),
        // Added for 2026 by a later memorandum, dated 9 April 2026.
        Row("Dr. B.R. Ambedkar Jayanti", "डॉ. अंबेडकर जयंती", null, 4 to 14, null),
        Row("Buddha Purnima", "बुद्ध पूर्णिमा", 5 to 12, 5 to 1, 5 to 20),
        Row("Id-ul-Zuha (Bakrid)", "ईद-उल-ज़ुहा (बकरीद)", 6 to 7, 5 to 27, 5 to 17, moon = true),
        Row("Muharram", "मुहर्रम", 7 to 6, 6 to 26, 6 to 16, moon = true),
        Row("Independence Day", "स्वतंत्रता दिवस", 8 to 15, 8 to 15, 8 to 15),
        Row("Milad-un-Nabi (Id-e-Milad)", "मिलाद-उन-नबी (ईद-ए-मिलाद)", 9 to 5, 8 to 26, 8 to 15, moon = true),
        Row("Janmashtami", "जन्माष्टमी", 8 to 16, 9 to 4, 8 to 25),
        Row("Mahatma Gandhi's Birthday", "महात्मा गांधी जयंती", 10 to 2, 10 to 2, 10 to 2),
        Row("Dussehra (Vijaya Dashami)", "दशहरा (विजयादशमी)", 10 to 2, 10 to 20, 10 to 9),
        Row("Diwali (Deepavali)", "दीपावली", 10 to 20, 11 to 8, 10 to 29),
        Row("Guru Nanak's Birthday", "गुरु नानक जयंती", 11 to 5, 11 to 24, 11 to 14),
        Row("Christmas Day", "क्रिसमस", 12 to 25, 12 to 25, 12 to 25),
    )

    private val byYear: Map<Int, List<Holiday>> = YEARS.mapIndexed { i, y ->
        y to TABLE.mapNotNull { r -> r.days[i]?.let { (m, d) -> Holiday(LocalDate(y, m, d), r.en, r.hi, r.moon) } }.sortedBy { it.date }
    }.toMap()

    /** The full list for [year], or null when that year's memorandum has not been added. */
    fun year(year: Int): List<Holiday>? = byYear[year]

    /** Days off from the government list; for years not added yet, only the 3 national holidays. */
    fun dates(year: Int): Set<LocalDate> = year(year)?.map { it.date }?.toSet()
        ?: setOf(LocalDate(year, 1, 26), LocalDate(year, 8, 15), LocalDate(year, 10, 2))

    fun on(date: LocalDate): List<Holiday> = year(date.year).orEmpty().filter { it.date == date }
}
