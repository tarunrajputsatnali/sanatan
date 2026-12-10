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

    data class Day(val id: String, val nameEn: String, val nameHi: String, val rule: When, val aboutEn: String, val aboutHi: String,
                   val minor: Boolean = false)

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
        Day("earth_day", "Earth Day", "पृथ्वी दिवस", Fixed(4, 22), "A day for the environment.", "पर्यावरण संरक्षण का दिन।", minor = true),
        Day("labour_day", "Labour Day", "मज़दूर दिवस", Fixed(5, 1), "International Workers' Day.", "अंतरराष्ट्रीय श्रमिक दिवस।"),
        Day("mothers_day", "Mother's Day", "मातृ दिवस", NthWeekday(5, DayOfWeek.SUNDAY, 2), "A day to honour mothers.", "माताओं के सम्मान का दिन।"),
        Day("environment_day", "World Environment Day", "विश्व पर्यावरण दिवस", Fixed(6, 5), "UN day for the environment.", "पर्यावरण के लिए संयुक्त राष्ट्र दिवस।", minor = true),
        Day("fathers_day", "Father's Day", "पितृ दिवस", NthWeekday(6, DayOfWeek.SUNDAY, 3), "A day to honour fathers.", "पिताओं के सम्मान का दिन।"),
        Day("yoga_day", "International Yoga Day", "अंतरराष्ट्रीय योग दिवस", Fixed(6, 21), "A day for yoga, on the summer solstice.", "योग का दिन, ग्रीष्म संक्रांति पर।"),
        Day("friendship_day", "Friendship Day", "मित्रता दिवस", NthWeekday(8, DayOfWeek.SUNDAY, 1), "A day for friends (first Sunday of August in India).", "मित्रों का दिन (भारत में अगस्त का पहला रविवार)।", minor = true),
        Day("independence_day", "Independence Day", "स्वतंत्रता दिवस", Fixed(8, 15), "India became independent on this day in 1947.", "1947 में इसी दिन भारत स्वतंत्र हुआ।"),
        Day("teachers_day", "Teachers' Day", "शिक्षक दिवस", Fixed(9, 5), "Birth anniversary of Dr Sarvepalli Radhakrishnan.", "डॉ. सर्वपल्ली राधाकृष्णन की जयंती।"),
        Day("hindi_diwas", "Hindi Diwas", "हिंदी दिवस", Fixed(9, 14), "Hindi was adopted as an official language on this day in 1949.", "1949 में इसी दिन हिंदी को राजभाषा अपनाया गया।", minor = true),
        Day("gandhi_jayanti", "Gandhi Jayanti", "गांधी जयंती", Fixed(10, 2), "Birth anniversary of Mahatma Gandhi; also Lal Bahadur Shastri Jayanti.", "महात्मा गांधी और लाल बहादुर शास्त्री की जयंती।"),
        Day("unity_day", "National Unity Day", "राष्ट्रीय एकता दिवस", Fixed(10, 31), "Birth anniversary of Sardar Vallabhbhai Patel.", "सरदार वल्लभभाई पटेल की जयंती।"),
        Day("halloween", "Halloween", "हैलोवीन", Fixed(10, 31), "Western autumn festival.", "पश्चिमी शरद पर्व।", minor = true),
        Day("childrens_day", "Children's Day", "बाल दिवस", Fixed(11, 14), "Birth anniversary of Jawaharlal Nehru.", "पंडित जवाहरलाल नेहरू की जयंती।"),
        Day("constitution_day", "Constitution Day", "संविधान दिवस", Fixed(11, 26), "India adopted its Constitution on this day in 1949.", "1949 में इसी दिन भारत ने संविधान अपनाया।"),
        Day("christmas", "Christmas", "क्रिसमस", Fixed(12, 25), "Christian festival of the birth of Jesus.", "ईसा मसीह के जन्म का पर्व।"),
        Day("new_years_eve", "New Year's Eve", "नव वर्ष की पूर्व संध्या", Fixed(12, 31), "The last day of the Gregorian year.", "ग्रेगोरियन वर्ष का अंतिम दिन।", minor = true),
        Day("world_hindi_day", "World Hindi Day", "विश्व हिंदी दिवस", Fixed(1, 10), "Promoting Hindi around the world.", "विश्व भर में हिंदी के प्रचार का दिन।", minor = true),
        Day("army_day", "Army Day", "थल सेना दिवस", Fixed(1, 15), "Honouring the Indian Army.", "भारतीय थल सेना के सम्मान का दिन।"),
        Day("girl_child_day", "National Girl Child Day", "राष्ट्रीय बालिका दिवस", Fixed(1, 24), "For the rights and education of girls.", "बालिकाओं के अधिकार और शिक्षा का दिन।", minor = true),
        Day("voters_day", "National Voters' Day", "राष्ट्रीय मतदाता दिवस", Fixed(1, 25), "Founding day of the Election Commission of India.", "भारत निर्वाचन आयोग का स्थापना दिवस।", minor = true),
        Day("martyrs_day", "Martyrs' Day (Shaheed Diwas)", "शहीद दिवस", Fixed(1, 30), "Death anniversary of Mahatma Gandhi; tribute to the nation's martyrs.", "महात्मा गांधी की पुण्यतिथि; देश के शहीदों को श्रद्धांजलि।"),
        Day("cancer_day", "World Cancer Day", "विश्व कैंसर दिवस", Fixed(2, 4), "Awareness for the prevention and treatment of cancer.", "कैंसर से बचाव और इलाज के लिए जागरूकता।", minor = true),
        Day("mother_language_day", "International Mother Language Day", "अंतरराष्ट्रीय मातृभाषा दिवस", Fixed(2, 21), "Celebrating every mother tongue.", "हर मातृभाषा के सम्मान का दिन।", minor = true),
        Day("science_day", "National Science Day", "राष्ट्रीय विज्ञान दिवस", Fixed(2, 28), "Marks C. V. Raman's discovery of the Raman effect.", "सी. वी. रमन की रमन प्रभाव की खोज की स्मृति।", minor = true),
        Day("water_day", "World Water Day", "विश्व जल दिवस", Fixed(3, 22), "Saving fresh water.", "जल संरक्षण का दिन।", minor = true),
        Day("bhagat_singh_shaheed_diwas", "Shaheed Diwas (Bhagat Singh, Rajguru, Sukhdev)", "शहीद दिवस (भगत सिंह, राजगुरु, सुखदेव)", Fixed(3, 23), "Martyrdom of Bhagat Singh, Rajguru and Sukhdev in 1931.", "1931 में भगत सिंह, राजगुरु और सुखदेव का बलिदान।"),
        Day("health_day", "World Health Day", "विश्व स्वास्थ्य दिवस", Fixed(4, 7), "WHO day for health for all.", "सबके स्वास्थ्य के लिए WHO दिवस।", minor = true),
        Day("technology_day", "National Technology Day", "राष्ट्रीय प्रौद्योगिकी दिवस", Fixed(5, 11), "Marks the Pokhran tests of 1998.", "1998 के पोखरण परीक्षणों की स्मृति।", minor = true),
        Day("doctors_day", "National Doctors' Day", "राष्ट्रीय चिकित्सक दिवस", Fixed(7, 1), "Thanking doctors; birth and death anniversary of Dr B. C. Roy.", "डॉक्टरों का आभार; डॉ. बी. सी. रॉय की जयंती और पुण्यतिथि।", minor = true),
        Day("kargil_vijay_diwas", "Kargil Vijay Diwas", "कारगिल विजय दिवस", Fixed(7, 26), "Victory in the Kargil war of 1999.", "1999 के कारगिल युद्ध में विजय।"),
        Day("quit_india_day", "Quit India Movement Day", "भारत छोड़ो आंदोलन दिवस", Fixed(8, 9), "The Quit India Movement began on this day in 1942.", "1942 में इसी दिन भारत छोड़ो आंदोलन शुरू हुआ।", minor = true),
        Day("sports_day", "National Sports Day", "राष्ट्रीय खेल दिवस", Fixed(8, 29), "Birth anniversary of hockey legend Major Dhyan Chand.", "हॉकी के जादूगर मेजर ध्यानचंद की जयंती।", minor = true),
        Day("engineers_day", "Engineers' Day", "अभियंता दिवस", Fixed(9, 15), "Birth anniversary of Sir M. Visvesvaraya.", "सर एम. विश्वेश्वरैया की जयंती।", minor = true),
        Day("air_force_day", "Air Force Day", "वायु सेना दिवस", Fixed(10, 8), "Founding day of the Indian Air Force.", "भारतीय वायु सेना का स्थापना दिवस।"),
        Day("navy_day", "Navy Day", "नौसेना दिवस", Fixed(12, 4), "Honouring the Indian Navy.", "भारतीय नौसेना के सम्मान का दिन।"),
        Day("flag_day", "Armed Forces Flag Day", "सशस्त्र सेना झंडा दिवस", Fixed(12, 7), "Raising funds for the welfare of soldiers and veterans.", "सैनिकों और पूर्व सैनिकों के कल्याण के लिए धन संग्रह।", minor = true),
        Day("human_rights_day", "Human Rights Day", "मानवाधिकार दिवस", Fixed(12, 10), "The Universal Declaration of Human Rights was adopted in 1948.", "1948 में मानवाधिकारों की सार्वभौमिक घोषणा अपनाई गई।", minor = true),
        Day("vijay_diwas", "Vijay Diwas", "विजय दिवस", Fixed(12, 16), "Victory in the 1971 war.", "1971 के युद्ध में विजय।"),
        Day("mathematics_day", "National Mathematics Day", "राष्ट्रीय गणित दिवस", Fixed(12, 22), "Birth anniversary of Srinivasa Ramanujan.", "श्रीनिवास रामानुजन की जयंती।", minor = true),
        Day("kisan_diwas", "Kisan Diwas", "किसान दिवस", Fixed(12, 23), "Farmers' Day, birth anniversary of Chaudhary Charan Singh.", "चौधरी चरण सिंह की जयंती पर किसान दिवस।", minor = true),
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
            nameEn = g.nameEn, nameHi = g.nameHi, aboutEn = g.aboutEn, aboutHi = g.aboutHi, ruleEn = "", date = d, minor = g.minor,
        )
    }.sortedBy { it.date }

    fun on(date: LocalDate): List<Observance> = year(date.year).filter { it.date == date }
}

/** Joins observance lists of several years. A period that runs over New Year (such as Panchak) is listed in both years; it is kept once. */
fun mergeYears(vararg years: List<Observance>): List<Observance> = years.asList().flatten().distinctBy { it.key }.sortedBy { it.date }
