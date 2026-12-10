package org.sanatan.core.festival

import kotlinx.datetime.LocalDate

/**
 * The festivals the morning App Notification wishes "Happy ...!" for: only the widely celebrated ones,
 * with the short name used in the wish (for example "Diwali", not "Diwali (Lakshmi Puja)").
 * Every other day gets a plain good morning.
 */
object Greetings {
    class Wish(val id: String, val en: String, val hi: String)

    /** In order of preference when two fall on one day. */
    val FAMOUS: List<Wish> = listOf(
        Wish("diwali", "Diwali", "दीपावली"),
        Wish("holi", "Holi", "होली"),
        Wish("raksha_bandhan", "Raksha Bandhan", "रक्षाबंधन"),
        Wish("janmashtami", "Janmashtami", "जन्माष्टमी"),
        Wish("ganesh_chaturthi", "Ganesh Chaturthi", "गणेश चतुर्थी"),
        Wish("vijayadashami", "Dussehra", "दशहरा"),
        Wish("maha_shivaratri", "Maha Shivaratri", "महाशिवरात्रि"),
        Wish("ram_navami", "Ram Navami", "राम नवमी"),
        Wish("hanuman_jayanti", "Hanuman Jayanti", "हनुमान जयंती"),
        Wish("makar_sankranti", "Makar Sankranti", "मकर संक्रांति"),
        Wish("lohri", "Lohri", "लोहड़ी"),
        Wish("pongal", "Pongal", "पोंगल"),
        Wish("baisakhi", "Baisakhi", "बैसाखी"),
        Wish("vasant_panchami", "Vasant Panchami", "वसंत पंचमी"),
        Wish("hindu_new_year", "Hindu New Year", "हिंदू नव वर्ष"),
        Wish("chaitra_navratri", "Chaitra Navratri", "चैत्र नवरात्रि"),
        Wish("sharad_navratri", "Navratri", "नवरात्रि"),
        Wish("durga_ashtami", "Durga Ashtami", "दुर्गा अष्टमी"),
        Wish("akshaya_tritiya", "Akshaya Tritiya", "अक्षय तृतीया"),
        Wish("buddha_purnima", "Buddha Purnima", "बुद्ध पूर्णिमा"),
        Wish("guru_purnima", "Guru Purnima", "गुरु पूर्णिमा"),
        Wish("karwa_chauth", "Karwa Chauth", "करवा चौथ"),
        Wish("dhanteras", "Dhanteras", "धनतेरस"),
        Wish("govardhan_puja", "Govardhan Puja", "गोवर्धन पूजा"),
        Wish("bhai_dooj", "Bhai Dooj", "भाई दूज"),
        Wish("chhath", "Chhath Puja", "छठ पूजा"),
    )

    private val byId = FAMOUS.associateBy { it.id }

    /**
     * The festival to wish for on [date], or null for a plain good morning. A festival that runs for
     * several days (Navratri) is wished on its first day only.
     */
    fun forDay(observances: List<Observance>, date: LocalDate): Wish? =
        observances.filter { it.date == date }.mapNotNull { byId[it.id] }.minByOrNull { FAMOUS.indexOf(it) }
}
