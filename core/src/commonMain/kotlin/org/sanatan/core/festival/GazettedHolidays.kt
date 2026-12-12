package org.sanatan.core.festival

import kotlinx.datetime.LocalDate

/**
 * Gazetted holidays of Central Government offices in Delhi / New Delhi, copied from Annexure I of the
 * Department of Personnel and Training office memorandum F.No.12/2/2023-JCA dated 16 July 2026.
 * State governments and offices outside Delhi have their own lists. Add each new year from its own memorandum.
 */
object GazettedHolidays {
    /** [moonSighting]: the memorandum says this date may change when the Moon is sighted. */
    data class Holiday(val date: LocalDate, val nameEn: String, val nameHi: String, val moonSighting: Boolean = false)

    private fun h(month: Int, day: Int, en: String, hi: String, moon: Boolean = false) = Holiday(LocalDate(2027, month, day), en, hi, moon)

    private val y2027 = listOf(
        h(1, 26, "Republic Day", "गणतंत्र दिवस"),
        h(3, 10, "Id-ul-Fitr", "ईद-उल-फ़ित्र", moon = true),
        h(3, 23, "Holi", "होली"),
        h(3, 26, "Good Friday", "गुड फ्राइडे"),
        h(4, 15, "Ram Navami", "राम नवमी"),
        h(4, 19, "Mahavir Jayanti", "महावीर जयंती"),
        h(5, 17, "Id-ul-Zuha (Bakrid)", "ईद-उल-ज़ुहा (बकरीद)", moon = true),
        h(5, 20, "Buddha Purnima", "बुद्ध पूर्णिमा"),
        h(6, 16, "Muharram", "मुहर्रम", moon = true),
        h(8, 15, "Independence Day", "स्वतंत्रता दिवस"),
        h(8, 15, "Milad-un-Nabi (Id-e-Milad)", "मिलाद-उन-नबी (ईद-ए-मिलाद)", moon = true),
        h(8, 25, "Janmashtami (Vaishnav)", "जन्माष्टमी (वैष्णव)"),
        h(10, 2, "Mahatma Gandhi's Birthday", "महात्मा गांधी जयंती"),
        h(10, 9, "Dussehra (Vijaya Dashami)", "दशहरा (विजयादशमी)"),
        h(10, 29, "Diwali (Deepavali)", "दीपावली"),
        h(11, 14, "Guru Nanak's Birthday", "गुरु नानक जयंती"),
        h(12, 25, "Christmas Day", "क्रिसमस"),
    )

    /** The full list for [year], or null when that year's memorandum has not been added. */
    fun year(year: Int): List<Holiday>? = if (year == 2027) y2027 else null

    /** Days off from the government list; for years not added yet, only the 3 national holidays. */
    fun dates(year: Int): Set<LocalDate> = year(year)?.map { it.date }?.toSet()
        ?: setOf(LocalDate(year, 1, 26), LocalDate(year, 8, 15), LocalDate(year, 10, 2))

    fun on(date: LocalDate): List<Holiday> = year(date.year).orEmpty().filter { it.date == date }
}
