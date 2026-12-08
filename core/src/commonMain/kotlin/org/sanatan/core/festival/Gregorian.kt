package org.sanatan.core.festival

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * Well-known days of the Gregorian calendar: Indian national days, international days and a few
 * widely observed festivals with fixed or computed Gregorian dates. Shown on Today and in
 * notifications, not in the Hindu festival lists.
 */
object Gregorian {
    sealed interface When
    /** Same date every year. */
    data class Fixed(val month: Int, val day: Int) : When
    /** The [n]th [weekday] of [month] (n = 1..4). */
    data class NthWeekday(val month: Int, val weekday: DayOfWeek, val n: Int) : When
    /** [days] after Western Easter Sunday. */
    data class Easter(val days: Int) : When

    data class Day(val id: String, val nameEn: String, val nameHi: String, val rule: When, val aboutEn: String, val aboutHi: String)

    val days: List<Day> = listOf(
        Day("new_year", "New Year's Day", "नव वर्ष", Fixed(1, 1), "The first day of the Gregorian year.", "ग्रेगोरियन वर्ष का पहला दिन।"),
        Day("youth_day", "National Youth Day", "राष्ट्रीय युवा दिवस", Fixed(1, 12), "Birth anniversary of Swami Vivekananda.", "स्वामी विवेकानंद की जयंती।"),
        Day("netaji_jayanti", "Netaji Subhas Chandra Bose Jayanti", "नेताजी सुभाष चंद्र बोस जयंती", Fixed(1, 23), "Parakram Diwas, birth anniversary of Netaji.", "पराक्रम दिवस, नेताजी की जयंती।"),
        Day("republic_day", "Republic Day", "गणतंत्र दिवस", Fixed(1, 26), "India's Constitution came into force on this day in 1950.", "1950 में इसी दिन भारत का संविधान लागू हुआ।"),
        Day("valentines_day", "Valentine's Day", "वैलेंटाइन डे", Fixed(2, 14), "A day to celebrate love.", "प्रेम का दिन।"),
        Day("shivaji_jayanti", "Chhatrapati Shivaji Maharaj Jayanti", "छत्रपति शिवाजी महाराज जयंती", Fixed(2, 19), "Birth anniversary of Chhatrapati Shivaji Maharaj (by the Gregorian date).", "छत्रपति शिवाजी महाराज की जयंती (ग्रेगोरियन तिथि से)।"),
        Day("womens_day", "International Women's Day", "अंतरराष्ट्रीय महिला दिवस", Fixed(3, 8), "Celebrating women's achievements and equality.", "महिलाओं की उपलब्धियों और समानता का दिन।"),
        Day("good_friday", "Good Friday", "गुड फ्राइडे", Easter(-2), "Christian observance of the crucifixion of Jesus.", "ईसा मसीह के बलिदान का स्मरण।"),
        Day("easter", "Easter", "ईस्टर", Easter(0), "Christian festival of the resurrection of Jesus.", "ईसा मसीह के पुनरुत्थान का पर्व।"),
        Day("ambedkar_jayanti", "Ambedkar Jayanti", "अंबेडकर जयंती", Fixed(4, 14), "Birth anniversary of Dr B. R. Ambedkar.", "डॉ. भीमराव अंबेडकर की जयंती।"),
        Day("earth_day", "Earth Day", "पृथ्वी दिवस", Fixed(4, 22), "A day for the environment.", "पर्यावरण संरक्षण का दिन।"),
        Day("labour_day", "Labour Day", "मज़दूर दिवस", Fixed(5, 1), "International Workers' Day.", "अंतरराष्ट्रीय श्रमिक दिवस।"),
        Day("mothers_day", "Mother's Day", "मातृ दिवस", NthWeekday(5, DayOfWeek.SUNDAY, 2), "A day to honour mothers.", "माताओं के सम्मान का दिन।"),
        Day("environment_day", "World Environment Day", "विश्व पर्यावरण दिवस", Fixed(6, 5), "UN day for the environment.", "पर्यावरण के लिए संयुक्त राष्ट्र दिवस।"),
        Day("fathers_day", "Father's Day", "पितृ दिवस", NthWeekday(6, DayOfWeek.SUNDAY, 3), "A day to honour fathers.", "पिताओं के सम्मान का दिन।"),
        Day("yoga_day", "International Yoga Day", "अंतरराष्ट्रीय योग दिवस", Fixed(6, 21), "A day for yoga, on the summer solstice.", "योग का दिन, ग्रीष्म संक्रांति पर।"),
        Day("friendship_day", "Friendship Day", "मित्रता दिवस", NthWeekday(8, DayOfWeek.SUNDAY, 1), "A day for friends (first Sunday of August in India).", "मित्रों का दिन (भारत में अगस्त का पहला रविवार)।"),
        Day("independence_day", "Independence Day", "स्वतंत्रता दिवस", Fixed(8, 15), "India became independent on this day in 1947.", "1947 में इसी दिन भारत स्वतंत्र हुआ।"),
        Day("teachers_day", "Teachers' Day", "शिक्षक दिवस", Fixed(9, 5), "Birth anniversary of Dr Sarvepalli Radhakrishnan.", "डॉ. सर्वपल्ली राधाकृष्णन की जयंती।"),
        Day("hindi_diwas", "Hindi Diwas", "हिंदी दिवस", Fixed(9, 14), "Hindi was adopted as an official language on this day in 1949.", "1949 में इसी दिन हिंदी को राजभाषा अपनाया गया।"),
        Day("gandhi_jayanti", "Gandhi Jayanti", "गांधी जयंती", Fixed(10, 2), "Birth anniversary of Mahatma Gandhi; also Lal Bahadur Shastri Jayanti.", "महात्मा गांधी और लाल बहादुर शास्त्री की जयंती।"),
        Day("unity_day", "National Unity Day", "राष्ट्रीय एकता दिवस", Fixed(10, 31), "Birth anniversary of Sardar Vallabhbhai Patel.", "सरदार वल्लभभाई पटेल की जयंती।"),
        Day("halloween", "Halloween", "हैलोवीन", Fixed(10, 31), "Western autumn festival.", "पश्चिमी शरद पर्व।"),
        Day("childrens_day", "Children's Day", "बाल दिवस", Fixed(11, 14), "Birth anniversary of Jawaharlal Nehru.", "पंडित जवाहरलाल नेहरू की जयंती।"),
        Day("constitution_day", "Constitution Day", "संविधान दिवस", Fixed(11, 26), "India adopted its Constitution on this day in 1949.", "1949 में इसी दिन भारत ने संविधान अपनाया।"),
        Day("christmas", "Christmas", "क्रिसमस", Fixed(12, 25), "Christian festival of the birth of Jesus.", "ईसा मसीह के जन्म का पर्व।"),
        Day("new_years_eve", "New Year's Eve", "नव वर्ष की पूर्व संध्या", Fixed(12, 31), "The last day of the Gregorian year.", "ग्रेगोरियन वर्ष का अंतिम दिन।"),
    )

    fun date(rule: When, year: Int): LocalDate = when (rule) {
        is Fixed -> LocalDate(year, rule.month, rule.day)
        is NthWeekday -> {
            var d = LocalDate(year, rule.month, 1)
            while (d.dayOfWeek != rule.weekday) d = d.plus(DatePeriod(days = 1))
            d.plus(DatePeriod(days = 7 * (rule.n - 1)))
        }
        is Easter -> easter(year).plus(DatePeriod(days = rule.days))
    }

    /** Western Easter Sunday (anonymous Gregorian algorithm). */
    fun easter(y: Int): LocalDate {
        val a = y % 19; val b = y / 100; val c = y % 100
        val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30; val i = c / 4; val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7; val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31; val day = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate(y, month, day)
    }

    fun year(year: Int): List<Observance> = days.map { g ->
        val d = date(g.rule, year)
        Observance(
            key = "${g.id}@$d", id = g.id, recurring = null, category = Category.GREGORIAN,
            nameEn = g.nameEn, nameHi = g.nameHi, aboutEn = g.aboutEn, aboutHi = g.aboutHi, ruleEn = "", date = d,
        )
    }.sortedBy { it.date }

    fun on(date: LocalDate): List<Observance> = year(date.year).filter { it.date == date }
}
