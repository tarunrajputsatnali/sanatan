package org.sanatan.app.ui

import org.sanatan.core.i18n.Lang

/** Name of the festivals/vrats/events tab, kept in one place. */
const val OCCASIONS_EN = "Upcoming"
const val OCCASIONS_HI = "आगामी" // Hindi wording to be reviewed

/** UI strings in English and Hindi. Hindi needs native review before release. */
class Strings(val lang: Lang) {
    private fun s(en: String, hi: String) = if (lang == Lang.HI) hi else en

    val appName get() = s("Calendar Uday", "कैलेंडर उदय")
    val today get() = s("Today", "आज")
    val goToday get() = s("Go to today", "आज पर जाएँ")
    val calendar get() = s("Calendar", "पंचांग")
    val festivals get() = s("Festivals", "त्योहार")
    val reminders get() = s("Reminders", "रिमाइंडर")
    val alertsTab get() = s("Alerts", "अलर्ट") // the tab and its screen title: holds both reminders and alarms
    val settings get() = s("Settings", "सेटिंग्स")
    val year get() = s("Year", "वर्ष")
    val sunrise get() = s("Sunrise", "सूर्योदय")
    val sunset get() = s("Sunset", "सूर्यास्त")
    val moonrise get() = s("Moonrise", "चंद्रोदय")
    val moonset get() = s("Moonset", "चंद्रास्त")
    val tithi get() = s("Tithi", "तिथि")
    val nakshatra get() = s("Nakshatra", "नक्षत्र")
    val yoga get() = s("Yoga", "योग")
    val karana get() = s("Karana", "करण")
    val vara get() = s("Vara", "वार")
    val paksha get() = s("Paksha", "पक्ष")
    val month get() = s("Month", "मास")
    val sunSign get() = s("Sun sign", "सूर्य राशि")
    val moonSign get() = s("Moon sign", "चंद्र राशि")
    val upto get() = s("until", "तक")
    val then get() = s("then", "फिर")
    val vikramSamvat get() = s("Vikram Samvat", "विक्रम संवत")
    val shakaSamvat get() = s("Shaka Samvat", "शक संवत")
    val panchang get() = s("Panchang", "पंचांग")
    val muhurat get() = s("Muhurat", "मुहूर्त")
    val auspicious get() = s("Auspicious", "शुभ")
    val inauspicious get() = s("Avoid", "अशुभ")
    val now get() = s("Now", "अभी")
    val allMuhurats get() = s("All muhurats", "सभी मुहूर्त")
    val openPanchang get() = s("Open full Panchang", "पूरा पंचांग देखें")
    val todaysFestivals get() = s("Today", "आज")
    val comingUp get() = s("Coming up", "आगामी")
    val national get() = s("National & global", "राष्ट्रीय व अन्य")
    val sunAndMoon get() = s("Sun & Moon", "सूर्य और चंद्र")
    val dayLength get() = s("Day length", "दिनमान")
    val nightLength get() = s("Night length", "रात्रिमान")
    val moreDetails get() = s("More details", "और विवरण")
    val showMore get() = s("Show more", "और देखें")
    val showLess get() = s("Show less", "कम देखें")
    val keyMuhurats get() = s("Key muhurats", "मुख्य मुहूर्त")
    fun hoursMinutes(h: String, m: String) = s("${h}h ${m}m", "${h} घं ${m} मि")
    val share get() = s("Share", "शेयर करें")
    val remindMe get() = s("Set Alarm", "अलार्म लगाएँ")
    val reminderOn get() = s("Alarm on", "अलार्म चालू")
    val remindEvery get() = s("Remind me every time", "हर बार याद दिलाएँ")
    val loading get() = s("Calculating…", "गणना हो रही है…")
    val search get() = s("Search", "खोजें")
    val searchCity get() = s("Search city", "शहर खोजें")
    val useLocation get() = s("Use my location", "मेरा स्थान इस्तेमाल करें")
    val recent get() = s("Recent", "हाल के")
    val all get() = s("All", "सभी")
    val festivalsFilter get() = s("Festivals", "त्योहार")
    val vrats get() = s("Vrats", "व्रत")
    val jayantis get() = s("Jayantis", "जयंती")
    val periods get() = s("Hindu months", "हिंदू मास")
    val amavasya get() = s("Amavasya", "अमावस्या")
    val purnima get() = s("Purnima", "पूर्णिमा")
    val parana get() = s("Parana (break fast)", "पारण")
    val rule get() = s("How the date is set", "तिथि कैसे तय होती है")
    val tithiTime get() = s("Tithi time", "तिथि का समय")
    val noReminders get() = s("No reminders yet. Tap \"Remind me\" on any festival or vrat.", "अभी कोई रिमाइंडर नहीं। किसी भी त्योहार या व्रत पर \"याद दिलाएँ\" दबाएँ।")
    val quickAdd get() = s("Quick reminders & alarms", "त्वरित रिमाइंडर और अलार्म") // Hindi to be reviewed
    fun quickOn(n: String) = s("$n on", "$n चालू")
    val customView get() = s("Custom view", "अपना व्यू") // Hindi to be reviewed
    val customViewTitle get() = s("Choose what to show", "क्या दिखाना है, चुनें")
    val monthlyVrats get() = s("Monthly vrats", "मासिक व्रत")
    val quickAddNote get() = s("Choose a reminder, an alarm, or both. It repeats for every one.", "रिमाइंडर, अलार्म या दोनों चुनें। यह हर बार दोहराया जाएगा।")
    val collapse get() = s("Collapse", "समेटें")
    val expand get() = s("Expand", "खोलें")
    val done get() = s("Done", "हो गया")
    fun nextOn(d: String) = s("Next: $d", "अगला: $d")
    val customTime get() = s("Custom time", "अपना समय")
    val delete get() = s("Delete", "हटाएँ")
    val next get() = s("Next", "अगला")
    val language get() = s("Language", "भाषा")
    val city get() = s("City", "शहर")
    val monthSystem get() = s("Month system", "मास पद्धति")
    val purnimanta get() = s("Purnimanta (North India)", "पूर्णिमांत (उत्तर भारत)")
    val amanta get() = s("Amanta (South and West India)", "अमांत (दक्षिण और पश्चिम भारत)")
    val timeFormat get() = s("24-hour time", "24 घंटे का समय")
    val devanagariDigits get() = s("Devanagari digits", "देवनागरी अंक")
    val notifications get() = s("Notifications", "सूचनाएँ")
    val about get() = s("About", "परिचय")
    val display get() = s("Display", "प्रदर्शन")
    val permissions get() = s("Permissions", "अनुमतियाँ")
    val permissionsSummary get() = s("Notifications and alarms", "सूचनाएँ और अलार्म")
    val profileSummary get() = s("Name, gender, city, month system and time", "नाम, लिंग, शहर, मास पद्धति और समय")
    val rateApp get() = s("Give feedback or rate the app", "सुझाव या रेटिंग दें")
    val rateAppNote get() = s("Opens the app's Play Store page", "प्ले स्टोर पर ऐप का पेज खुलेगा")
    val allowNotificationsToggle get() = s("Allow notifications", "सूचनाओं की अनुमति")
    val whenToNotify get() = s("When to notify", "कब सूचित करें")
    val whatToNotify get() = s("What to notify", "क्या सूचित करें")
    val onTheDayNote get() = s("Good morning, today's days and Muhurat", "सुप्रभात, आज के पर्व और मुहूर्त")
    val off get() = s("Off", "बंद")
    val onWord get() = s("On", "चालू")
    val selectAll get() = s("Select all", "सभी चुनें")
    val clearAll get() = s("Clear", "हटाएँ")
    val noChange get() = s("No change", "कोई बदलाव नहीं")
    val apply get() = s("Apply", "लागू करें")
    fun applyTo(n: String) = s("Apply to $n", "$n पर लागू करें")
    val quickPickHint get() = s("Tick series above, then set one reminder and/or alarm for all of them. Then pick others for a different setting.", "ऊपर श्रृंखला चुनें, फिर सबके लिए एक रिमाइंडर या अलार्म तय करें। फिर दूसरों के लिए अलग सेटिंग चुनें।")
    val quickNowChoose get() = s("Now choose Reminder or Alarm below, then press Apply.", "अब नीचे रिमाइंडर या अलार्म चुनें, फिर लागू करें दबाएँ।")
    fun quickApplied(n: String) = s("Applied to $n series", "$n श्रृंखलाओं पर लागू किया गया")
    val quickNotApplied get() = s("Not applied. Permission is needed for alerts.", "लागू नहीं हुआ। अलर्ट के लिए अनुमति चाहिए।")
    fun quickForSelected(n: String) = s("Set for $n selected", "चुनी हुई $n के लिए तय करें")
    val ok get() = s("OK", "ठीक है")
    val cancel get() = s("Cancel", "रद्द करें")
    val whatToNotifyNote get() = s("Choose which days are announced", "चुनें किन दिनों की सूचना मिले")
    /** Tagline chosen by lu (Dec 2026). Hindi needs native review. */
    val tagline get() = s("A little more meaning in every day.", "हर दिन में थोड़ा और अर्थ।")
    val aboutTagline get() = s("Free for everyone. No ads, no subscriptions, no paid features.", "सबके लिए निःशुल्क। कोई विज्ञापन नहीं, कोई सदस्यता नहीं, कोई सशुल्क सुविधा नहीं।")
    val aboutFeaturesTitle get() = s("What Calendar Uday gives you", "कैलेंडर उदय में क्या मिलता है")
    val aboutFeatures get() = if (lang == Lang.HI) listOf(
        "हर दिन का पंचांग: तिथि, नक्षत्र, योग, करण, सूर्योदय, सूर्यास्त, चंद्रोदय और चंद्रास्त",
        "मुहूर्त: अभिजित, राहु काल, ब्रह्म मुहूर्त और अन्य",
        "हिंदू और अंग्रेज़ी कैलेंडर के त्योहार, व्रत, जयंती और राष्ट्रीय दिवस, किसी भी वर्ष के लिए",
        "आपके शहर के अनुसार सटीक समय, फ़ोन पर ही गणना",
        "हिंदी और अंग्रेज़ी, बिना इंटरनेट के, बिना पंजीकरण",
    ) else listOf(
        "Daily Panchang: tithi, nakshatra, yoga, karana, sunrise, sunset, moonrise and moonset",
        "Muhurat: Abhijit, Rahu Kaal, Brahma Muhurta and more",
        "Hindu and Gregorian festivals, vrats, jayantis and national days, for any year",
        "Timings for your own city, calculated on your phone",
        "Hindi and English, works offline, no sign-up",
    )
    val aboutTryTitle get() = s("Make it yours", "इसे अपना बनाएँ")
    val aboutTry get() = if (lang == Lang.HI) listOf(
        "त्योहारों और व्रतों के लिए रिमाइंडर या अलार्म लगाएँ",
        "जन्मदिन, सालगिरह और शादी जैसे अपने इवेंट पंचांग में जोड़ें",
        "सेटिंग्स में सुबह की ऐप सूचना का समय चुनें",
        "अपने शहर और मास पद्धति (पूर्णिमांत या अमांत) चुनें",
    ) else listOf(
        "Set reminders or alarms for festivals and vrats",
        "Add your own events, such as birthdays, anniversaries and weddings",
        "Choose when the morning App Notification comes, in Settings",
        "Pick your city and month system (Purnimanta or Amanta)",
    )
    val aboutShareLine get() = s("Know someone who would like it? Share Calendar Uday with family and friends.", "कोई ऐसा जानते हैं जिसे यह पसंद आए? कैलेंडर उदय को परिवार और दोस्तों के साथ साझा करें।")
    val shareApp get() = s("Share app", "ऐप साझा करें")
    val shareAppMessage get() = s(
        "I use Calendar Uday, a free Hindu calendar and Panchang app with no ads. A little more meaning in every day. Get it here: ",
        "मैं कैलेंडर उदय ऐप इस्तेमाल करता/करती हूँ, हिंदू कैलेंडर और पंचांग, निःशुल्क और बिना विज्ञापन। हर दिन में थोड़ा और अर्थ। यहाँ से पाएँ: ",
    )
    val updateTitle get() = s("Please update to continue", "जारी रखने के लिए कृपया अपडेट करें")
    val updateBody get() = s("This version of Calendar Uday is no longer supported. Please install the latest version to keep using the app.", "कैलेंडर उदय का यह संस्करण अब समर्थित नहीं है। ऐप का उपयोग जारी रखने के लिए कृपया नवीनतम संस्करण इंस्टॉल करें।")
    val updateButton get() = s("Update", "अपडेट करें")
    // Personal events
    val addEvent get() = s("+ Add Event", "+ इवेंट जोड़ें")
    val newEvent get() = s("New event", "नया इवेंट")
    val editEvent get() = s("Edit event", "इवेंट बदलें")
    val myEvents get() = s("My Events", "मेरे इवेंट")
    val eventName get() = s("Enter Event Name", "इवेंट का नाम लिखें") // Hindi to be reviewed
    /** Shown one after another in the empty event name box. */
    val eventExamples get() = s(
        "Birthday|Task|Meeting|Anniversary|Doctor visit|Exam|Trip|Bill due|Puja|Wedding|Interview|Medicine|School fees|Housewarming",
        "जन्मदिन|कोई काम|मीटिंग|सालगिरह|डॉक्टर से मिलना|परीक्षा|यात्रा|बिल भरना|पूजा|शादी|इंटरव्यू|दवा लेना|स्कूल फ़ीस|गृह प्रवेश",
    ).split("|")
    val eventNameMissing get() = s("Please enter a name", "कृपया नाम लिखें")
    val eventNotes get() = s("Notes (optional):", "नोट्स (वैकल्पिक):")
    val myEventAlarms get() = s("Alarms for My Events", "मेरे इवेंट के अलार्म")
    val noEventAlarms get() = s("None of your events has an alarm. Open an event to add one.", "किसी इवेंट में अलार्म नहीं है। अलार्म जोड़ने के लिए इवेंट खोलें।")
    val rings get() = s("Rings", "बजेगा")
    val eventOn get() = s("Event on", "इवेंट")
    val noEvents get() = s("No events yet", "अभी कोई इवेंट नहीं")
    val noEventsNote get() = s("Add birthdays, anniversaries and other dates you do not want to miss.", "जन्मदिन, सालगिरह और अन्य ज़रूरी तारीखें जोड़ें।")
    fun eventCount(n: Int) = if (lang == Lang.HI) "$n इवेंट" else if (n == 1) "1 event" else "$n events"
    fun repeatShort(r: org.sanatan.core.events.Repeat) = when (r) {
        org.sanatan.core.events.Repeat.NEVER -> ""
        org.sanatan.core.events.Repeat.WEEKLY -> s("Every week", "हर सप्ताह")
        org.sanatan.core.events.Repeat.MONTHLY -> s("Every month", "हर महीने")
        org.sanatan.core.events.Repeat.YEARLY -> s("Every year", "हर साल")
        org.sanatan.core.events.Repeat.DAILY -> s("Every day", "हर दिन")
        org.sanatan.core.events.Repeat.WEEKDAYS -> s("Weekdays", "सोमवार से शुक्रवार")
        org.sanatan.core.events.Repeat.BIWEEKLY -> s("Every 2 weeks", "हर 2 सप्ताह")
        org.sanatan.core.events.Repeat.QUARTERLY -> s("Every 3 months", "हर 3 महीने")
        org.sanatan.core.events.Repeat.HALF_YEARLY -> s("Every 6 months", "हर 6 महीने")
    }
    /** One line saying exactly when a repeat falls, for the Add Event form. */
    fun repeatDetail(r: org.sanatan.core.events.Repeat, weekday: String, day: String, dayMonth: String) = when (r) {
        org.sanatan.core.events.Repeat.NEVER -> ""
        org.sanatan.core.events.Repeat.DAILY -> s("Every day", "हर दिन")
        org.sanatan.core.events.Repeat.WEEKDAYS -> s("Every Monday to Friday", "हर सोमवार से शुक्रवार")
        org.sanatan.core.events.Repeat.WEEKLY -> repeatWeekly(weekday)
        org.sanatan.core.events.Repeat.BIWEEKLY -> s("Every 2 weeks, on $weekday", "हर 2 सप्ताह, $weekday को")
        org.sanatan.core.events.Repeat.MONTHLY -> repeatMonthly(day)
        org.sanatan.core.events.Repeat.QUARTERLY -> s("Every 3 months, on day $day", "हर 3 महीने, $day तारीख को")
        org.sanatan.core.events.Repeat.HALF_YEARLY -> s("Every 6 months, on day $day", "हर 6 महीने, $day तारीख को")
        org.sanatan.core.events.Repeat.YEARLY -> repeatYearly(dayMonth)
    }
    val eventStarts get() = s("Starts", "शुरू") // Hindi to be reviewed
    val eventEnds get() = s("Ends", "समाप्त")
    fun dayOfSpan(day: String, length: String) = s("Day $day of $length", "$length में से दिन $day")
    val eventTime get() = s("Time", "समय")
    val wholeDay get() = s("Whole day", "पूरा दिन")
    val specificTime get() = s("Specific time", "निश्चित समय")
    val whenToRepeat get() = s("Repeat:", "दोहराएँ:")
    val repeatNever get() = s("Never", "कभी नहीं")
    fun repeatWeekly(weekday: String) = s("Every week, on $weekday", "हर सप्ताह, $weekday को")
    fun repeatMonthly(day: String) = s("Every month, on day $day", "हर महीने, तारीख $day को")
    fun repeatYearly(date: String) = s("Every year, on $date", "हर साल, $date को")
    val reminderRequired get() = s("Reminder required? *", "रिमाइंडर चाहिए? *")
    val yes get() = s("Yes", "हाँ")
    val no get() = s("No", "नहीं")
    val whenToRemind get() = s("When to remind?", "कब याद दिलाएँ?")
    val chooseSpecific get() = s("Choose a specific time", "निश्चित समय चुनें")
    val reminderAlarmNote get() = s("Reminders ring like an alarm.", "रिमाइंडर अलार्म की तरह बजते हैं।")
    val save get() = s("Save", "सहेजें")
    val deleteEventTitle get() = s("Delete this event?", "यह इवेंट हटाएँ?")
    val remindAt get() = s("at", "समय")
    val occasions get() = s(OCCASIONS_EN, OCCASIONS_HI)
    val cycleTitle get() = s("Cycle tracking", "मासिक चक्र")
    val cycleChip get() = s("Cycle", "चक्र")
    val cycleAsk get() = s("Track your menstrual cycle?", "क्या आप अपना मासिक चक्र ट्रैक करना चाहेंगी?")
    val cycleAskNote get() = s(
        "See your expected period days on the calendar and get a quiet reminder before they start. You can change this any time in Settings.",
        "कैलेंडर पर अपेक्षित मासिक दिन देखें और शुरू होने से पहले एक निजी रिमाइंडर पाएँ। इसे कभी भी सेटिंग्स में बदल सकते हैं।")
    val cycleYes get() = s("Yes, set it up", "हाँ, सेट करें")
    val cycleNo get() = s("No, thanks", "नहीं, धन्यवाद")
    val cyclePrivacy get() = s(
        "Stays only on this phone. Never uploaded or shared. Dates are estimates, not medical advice.",
        "यह जानकारी केवल इसी फ़ोन पर रहती है, कभी अपलोड या साझा नहीं होती। तिथियाँ अनुमान हैं, चिकित्सकीय सलाह नहीं।")
    val cycleLastStart get() = s("Last period started on", "पिछला मासिक धर्म शुरू हुआ")
    val cycleLength get() = s("Average cycle length", "औसत चक्र अवधि")
    val periodLength get() = s("Period length", "मासिक धर्म की अवधि")
    fun days(n: String) = s("$n days", "$n दिन")
    val cycleRemind get() = s("Remind me before it starts", "शुरू होने से पहले याद दिलाएँ")
    val cycleSetUp get() = s("Set up", "सेट करें")
    val cycleEntryNote get() = s("Your dashboard, expected dates and history are on one page.", "आपका डैशबोर्ड, अपेक्षित तारीख़ें और इतिहास एक ही पेज पर हैं।")
    val cycleViewData get() = s("View dashboard and data", "डैशबोर्ड और जानकारी देखें")
    val cycleEdit get() = s("Edit details", "विवरण बदलें")
    val cycleTurnOff get() = s("Turn off", "बंद करें")
    val cycleOffTitle get() = s("Turn off cycle tracking?", "मासिक चक्र ट्रैकिंग बंद करें?")
    val cycleOffNote get() = s("You can delete the saved dates, or keep them for later.", "आप सहेजी तिथियाँ हटा सकती हैं या बाद के लिए रख सकती हैं।")
    val cycleOffDelete get() = s("Turn off and delete", "बंद करें और हटाएँ")
    val cycleOffKeep get() = s("Turn off, keep data", "बंद करें, डेटा रखें")
    val cycleOffSummary get() = s("Off", "बंद")
    fun cycleSummary(cl: String, pl: String) = s("Every $cl days · lasts $pl days", "हर $cl दिन · $pl दिन तक")
    val cycleExpected get() = s("Expected period", "अपेक्षित मासिक धर्म")
    val cycleNext get() = s("Next expected", "अगला अपेक्षित")
    val cycleInProgress get() = s("Expected now", "अभी अपेक्षित")
    val cycleStartedToday get() = s("My period started today", "आज मासिक धर्म शुरू हुआ")
    val cycleStartedSaved get() = s("Saved. Future dates updated.", "सहेजा गया। आगे की तिथियाँ अपडेट हुईं।")
    val cycleEstimate get() = s("Estimates based on your average cycle. Not medical advice.", "आपके औसत चक्र पर आधारित अनुमान। चिकित्सकीय सलाह नहीं।")
    val cycleCalendarLine get() = s("Expected period day (estimate)", "अपेक्षित मासिक दिन (अनुमान)")
    val cycleNotifTitle get() = s("Personal reminder", "निजी रिमाइंडर")
    val cycleNotifBody get() = s("Open Calendar Uday to see your calendar.", "अपना कैलेंडर देखने के लिए कैलेंडर उदय खोलें।")
    val cycleNotSet get() = s("Cycle tracking is off. Turn it on in Settings.", "मासिक चक्र ट्रैकिंग बंद है। इसे सेटिंग्स में चालू करें।")
    val cycleCheckBody get() = s("Quick check-in: did it start? Tap to update.", "छोटा सवाल: क्या यह शुरू हुआ? अपडेट करने के लिए टैप करें।")
    val cycleCheckYes get() = s("Yes, today", "हाँ, आज")
    val cycleCheckNotYet get() = s("Not yet", "अभी नहीं")
    val cycleLogTitle get() = s("Log period start", "मासिक धर्म की शुरुआत दर्ज करें")
    val cycleLogAsk get() = s("Did your period start?", "क्या आपका मासिक धर्म शुरू हुआ?")
    val cycleLogOther get() = s("Pick another date", "दूसरी तिथि चुनें")
    val cycleLogged get() = s("Logged. Future dates updated.", "दर्ज हो गया। आगे की तिथियाँ अपडेट हुईं।")
    val cycleLogStart get() = s("Log a period start", "शुरुआत दर्ज करें")
    val cycleInsights get() = s("Cycle insights", "चक्र की जानकारी")
    val cycleAverage get() = s("Average cycle", "औसत चक्र")
    val cycleRecent get() = s("Recent cycles", "हाल के चक्र")
    val cycleRegular get() = s("Regular", "नियमित")
    val cycleVaries get() = s("Varies", "बदलता रहता है")
    val cycleRegularNote get() = s("Your recent cycles stay within about a week of each other.", "आपके हाल के चक्र आपस में लगभग एक सप्ताह के अंदर रहे हैं।")
    val cycleVariesNote get() = s("Your recent cycles differ by more than a week. Some variation is common.", "आपके हाल के चक्रों में एक सप्ताह से ज़्यादा अंतर है। कुछ अंतर होना आम है।")
    fun cycleNeedMore(n: String) = s("Log $n more period starts to see whether your cycle is regular.", "चक्र नियमित है या नहीं, यह देखने के लिए $n और शुरुआत दर्ज करें।")
    val cycleNoHistory get() = s("Log each period start to see your average and trends here.", "हर बार शुरुआत दर्ज करें, यहाँ आपका औसत और रुझान दिखेगा।")
    val cycleDoctor get() = s(
        "Your last few cycles were outside the usual 21 to 35 days. It may be worth talking to a doctor.",
        "आपके पिछले कुछ चक्र सामान्य 21 से 35 दिनों से बाहर रहे। डॉक्टर से बात करना अच्छा रहेगा।")
    val cycleUsingAverage get() = s("Expected dates use your logged average.", "अपेक्षित तिथियाँ आपके दर्ज औसत पर आधारित हैं।")
    val cycleHistory get() = s("Logged starts", "दर्ज शुरुआतें")
    val cycleRemoveTitle get() = s("Remove this date?", "यह तिथि हटाएँ?")
    val remove get() = s("Remove", "हटाएँ")
    val cityData get() = s("City data: GeoNames (CC BY 4.0). Font: Inter (OFL).", "शहर डेटा: GeoNames (CC BY 4.0)। फ़ॉन्ट: Inter (OFL)।")
    val welcome get() = s("Welcome to Calendar Uday", "कैलेंडर उदय में आपका स्वागत है")
    val welcomeSub get() = s("Hindu calendar and Panchang. Free, no ads, works offline.", "हिंदू कैलेंडर और पंचांग। निःशुल्क, विज्ञापन-रहित, बिना इंटरनेट के।")
    val chooseLanguage get() = s("Choose your language", "अपनी भाषा चुनें")
    val chooseCity get() = s("Choose your city", "अपना शहर चुनें")
    val cityWhy get() = s("Sunrise, tithi and muhurat times depend on where you are.", "सूर्योदय, तिथि और मुहूर्त का समय आपके स्थान पर निर्भर करता है।")
    val allowNotifications get() = s("Allow notifications", "सूचनाओं की अनुमति दें")
    val notifWhy get() = s("Get a good morning note each day, and the reminders and alarms you set for festivals and your events.", "हर सुबह एक शुभ संदेश पाएँ, और त्योहारों व अपने इवेंट के लिए लगाए रिमाइंडर और अलार्म।")
    val allow get() = s("Allow", "अनुमति दें")
    val skip get() = s("Skip", "छोड़ें")
    // Permission step in onboarding and the alarm permissions card in Settings.
    val permTitle get() = s("Never miss a sacred day", "कोई पावन दिन न छूटे")
    val permBody get() = s("Allow notifications so your reminders and alarms reach you on time.", "सूचनाओं की अनुमति दें ताकि आपके रिमाइंडर और अलार्म समय पर आप तक पहुँचें।")
    val sampleNow get() = s("Calendar Uday · now", "कैलेंडर उदय · अभी")
    val sample1Title get() = s("Reminder", "रिमाइंडर")
    val sample1Body get() = s("Amavasya tomorrow!", "कल अमावस्या है!")
    val sample2Title get() = s("Alarm", "अलार्म")
    val sample2Body get() = s("Ekadashi vrat today · fast begins at sunrise", "आज एकादशी व्रत · सूर्योदय से व्रत आरंभ")
    val sample3Title get() = s("Your event", "आपका इवेंट")
    val sample3Body get() = s("Meera's birthday · 6:00 PM", "मीरा का जन्मदिन · शाम 6:00")
    val permDeniedTitle get() = s("Notifications stay off", "सूचनाएँ बंद रहेंगी")
    val permDeniedBody get() = s("No problem. You can turn them on any time in Settings, under Permissions.", "कोई बात नहीं। आप कभी भी सेटिंग्स में अनुमतियाँ से इन्हें चालू कर सकते हैं।")
    val openPhoneSettings get() = s("Open phone settings", "फ़ोन की सेटिंग्स खोलें")
    val alarmReadyTitle get() = s("Make alarms ring on time", "अलार्म समय पर बजें")
    val alarmReadyBody get() = s("Some phones delay alarms to save battery. Switch these on so your alarms ring exactly when they should.", "कुछ फ़ोन बैटरी बचाने के लिए अलार्म देर से बजाते हैं। इन्हें चालू करें ताकि अलार्म ठीक समय पर बजे।")
    val alarmReadyLater get() = s("You can change these later in Settings.", "आप इन्हें बाद में सेटिंग्स में बदल सकते हैं।")
    val permExactTitle get() = s("Exact alarms", "सटीक अलार्म")
    val permExactSub get() = s("Ring at the exact minute you chose", "चुने हुए मिनट पर ही बजें")
    val permFullTitle get() = s("Alarm over the lock screen", "लॉक स्क्रीन पर अलार्म")
    val permFullSub get() = s("Shows the alarm screen when the phone is locked", "फ़ोन लॉक होने पर भी अलार्म स्क्रीन दिखे")
    val permBatteryTitle get() = s("Don't restrict battery", "बैटरी पर रोक न लगाएँ")
    val permBatterySub get() = s("Needed on Xiaomi, Oppo, Vivo and Realme phones", "शाओमी, ओप्पो, वीवो और रियलमी फ़ोन पर ज़रूरी")
    val permOn get() = s("On", "चालू")
    val permTurnOn get() = s("Turn on", "चालू करें")
    val alarmPermissionsTitle get() = s("Alarm permissions", "अलार्म अनुमतियाँ")
    val continueLabel get() = s("Continue", "आगे बढ़ें")
    val start get() = s("Start", "शुरू करें")
    val disputedNote get() = s(
        "Panchangs differ on this date in some years. Check with your family's Panchang.",
        "कुछ वर्षों में इस तिथि पर पंचांगों में मतभेद होता है। अपने पारिवारिक पंचांग से मिलान करें।",
    )
    val addMore get() = s("Add more", "और जोड़ें")
    val noneChoice get() = s("None", "कोई नहीं")
    val festivalOrVrat get() = s("Festival or vrat", "त्योहार या व्रत")
    val ksLegend get() = s("K Krishna · S Shukla", "कृ कृष्ण · शु शुक्ल")
    val adhikMaas get() = s("Adhik maas", "अधिक मास")
    val previousDayLabel get() = s("Previous day", "पिछला दिन")
    val nextDayLabel get() = s("Next day", "अगला दिन")
    val nextDay get() = s("next day", "अगले दिन")
    val exactAlarmNote get() = s("Allow exact alarms so reminders and alarms arrive on time.", "रिमाइंडर और अलार्म समय पर आएँ, इसके लिए सटीक अलार्म की अनुमति दें।")
    val openSettings get() = s("Open settings", "सेटिंग्स खोलें")
    val weekdaysShort get() = if (lang == Lang.HI) listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि") else listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val weekdaysLong get() = if (lang == Lang.HI) listOf("रविवार", "सोमवार", "मंगलवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार") else listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val monthsGregorian get() = if (lang == Lang.HI) listOf("जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर")
        else listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    fun reminderCount(n: Int) = s("$n active", "$n सक्रिय")
    fun everyLabel(name: String) = s("Every $name", "हर $name")

    // Added in the release audit (Dec 2026).
    val back get() = s("Back", "वापस")
    val previousMonth get() = s("Previous month", "पिछला महीना")
    val nextMonth get() = s("Next month", "अगला महीना")
    val previousYear get() = s("Previous year", "पिछला वर्ष")
    val nextYear get() = s("Next year", "अगला वर्ष")
    val locationDenied get() = s("Location permission was not given. Search for your city.", "स्थान की अनुमति नहीं मिली। शहर खोजें।")
    val notNow get() = s("Not now", "अभी नहीं")
    val alarmNeedsNotifications get() = s("Notifications are off, so reminders and alarms cannot reach you. Turn them on for Calendar Uday.",
        "सूचनाएँ बंद हैं, इसलिए रिमाइंडर और अलार्म आप तक नहीं पहुँच सकते। कैलेंडर उदय के लिए सूचनाएँ चालू करें।")
    val alarmNeedsFullScreen get() = s("Allow full-screen alarms so alarms show over the lock screen.",
        "पूरी स्क्रीन वाले अलार्म की अनुमति दें, ताकि अलार्म लॉक स्क्रीन पर दिखें।")
    val alarmBatteryNote get() = s("Your phone's battery saver can delay or stop reminders and alarms. Set Calendar Uday's battery use to Unrestricted. On Xiaomi, Oppo, Vivo, Realme and some other phones, also turn on Autostart for Calendar Uday.",
        "फ़ोन का बैटरी सेवर रिमाइंडर और अलार्म को देर से या बंद कर सकता है। कैलेंडर उदय का बैटरी उपयोग \"अप्रतिबंधित\" करें। शाओमी, ओप्पो, वीवो, रियलमी जैसे फ़ोन पर कैलेंडर उदय के लिए ऑटोस्टार्ट भी चालू करें।")

    // Notifications and reminders (Dec 2026): "Notify me" = notification, "Remind me" = alarm.
    val notifyMe get() = s("Set Reminder", "रिमाइंडर लगाएँ")
    val notifyOn get() = s("Reminder on", "रिमाइंडर चालू")
    val notifyMeNote get() = s("Arrives quietly as a notification, like a message.", "संदेश की तरह एक सामान्य सूचना आएगी।")
    val remindMeNote get() = s("Rings like an alarm until you stop or snooze it.", "अलार्म की तरह बजेगा, जब तक आप बंद या स्नूज़ न करें।")
    val alertBefore get() = s("Before", "पहले")
    val alertOnDay get() = s("On the day", "उसी दिन")
    val alertAfter get() = s("After", "बाद में")
    val alertAt get() = s("At", "समय")
    val alertWhen get() = s("When", "कब")
    fun daysBefore(n: Int, num: String) = if (n == 1) s("1 day before", "1 दिन पहले").replace("1", num) else s("$num days before", "$num दिन पहले")
    fun daysAfter(n: Int, num: String) = if (n == 1) s("1 day after", "1 दिन बाद").replace("1", num) else s("$num days after", "$num दिन बाद")
    fun cycleAlertWhen(days: Int, num: String) = if (days == 0) s("On the expected day", "अपेक्षित दिन") else s("$num days before the expected day", "अपेक्षित दिन से $num दिन पहले")
    fun cycleDaysBeforeUnit(n: Int) = if (n == 0) s("on the expected day", "अपेक्षित दिन पर") else s("days before", "दिन पहले")
    val alertTime get() = s("Time", "समय")
    val pickTime get() = s("Pick a time", "समय चुनें")
    val pickTimeNote get() = s("Pick a time to set it.", "लगाने के लिए समय चुनें।")
    val alertPassed get() = s("This time has passed, so it will not ring.", "यह समय बीत चुका है, इसलिए नहीं बजेगा।")
    val pickAlertToSave get() = s("Pick a time for a reminder or alarm to save.", "सहेजने के लिए रिमाइंडर या अलार्म का समय चुनें।")
    val notificationsIntro get() = s("Notifications arrive quietly, like a message. Choose them for any festival, vrat, your own events or your cycle.",
        "सूचनाएँ संदेश की तरह चुपचाप आती हैं। इन्हें किसी भी त्योहार, व्रत, अपने इवेंट या चक्र के लिए चुनें।")
    val remindersIntro get() = s("Reminders ring like an alarm, full screen, until you stop or snooze them.",
        "रिमाइंडर अलार्म की तरह पूरी स्क्रीन पर बजते हैं, जब तक आप बंद या स्नूज़ न करें।")
    val automaticNotifications get() = s("Daily notifications", "दैनिक सूचनाएँ")
    val yourNotifications get() = s("Your notifications", "आपकी सूचनाएँ")
    val yourReminders get() = s("Your reminders", "आपके रिमाइंडर")
    val noNotificationsYet get() = s("None yet. Open any festival in $OCCASIONS_EN and tap Notify me, or use Quick add.",
        "अभी कोई नहीं। $OCCASIONS_HI में कोई भी त्योहार खोलें और \"सूचना दें\" दबाएँ, या झटपट जोड़ें।")
    val noRemindersYet get() = s("None yet. Open any festival in $OCCASIONS_EN and tap Remind me, or use Quick add.",
        "अभी कोई नहीं। $OCCASIONS_HI में कोई भी त्योहार खोलें और \"याद दिलाएँ\" दबाएँ, या झटपट जोड़ें।")
    val cycleAlertName get() = s("Cycle reminder", "चक्र रिमाइंडर")
    val notificationsAndReminders get() = s("Notifications & reminders", "सूचनाएँ और रिमाइंडर")
    val notificationsAndRemindersNote get() = s("Daily notifications, festival alerts and alarms", "दैनिक सूचनाएँ, त्योहार अलर्ट और अलार्म")
    val eventAlert get() = s("Reminder & Alarm:", "रिमाइंडर और अलार्म:")
    val alertFor get() = s("Alert for", "किसके लिए")
    val festivalLabel get() = s("Festival or vrat", "त्योहार या व्रत")
    val eventLabel get() = s("My Event", "मेरा इवेंट")
    val tapToChange get() = s("Tap to change", "बदलने के लिए टैप करें")

    // Cycle feature for women (onboarding, setup, dashboard).
    val forWomen get() = s("For women", "महिलाओं के लिए")
    val cycleExclusive get() = s("Exclusive for women", "सिर्फ़ महिलाओं के लिए")
    val cycleFeatureTitle get() = s("Your private cycle companion", "आपकी निजी चक्र साथी")
    val cycleFeatureBody get() = s("Made only for women. Everything stays on this phone.", "सिर्फ़ महिलाओं के लिए बना। सब कुछ इसी फ़ोन पर रहता है।")
    /** Title and one line each, in the order of the icons in the feature card. */
    val cycleFeatures: List<Pair<String, String>> get() = if (lang == Lang.HI) listOf(
        "कैलेंडर पर अपेक्षित तिथियाँ" to "अगला मासिक धर्म कब अपेक्षित है, हल्के रंग के दिनों में दिखता है।",
        "पहले से हल्का रिमाइंडर" to "कुछ दिन पहले एक निजी सूचना, चुने हुए समय पर।",
        "छोटा चेक-इन" to "शुरू हुआ या नहीं, सूचना में एक टैप से बताएँ।",
        "हर शुरुआत दर्ज करें" to "तारीख़ें सहेजें, अनुमान और सटीक होते जाते हैं।",
        "चक्र डैशबोर्ड" to "औसत, सबसे छोटा और सबसे लंबा चक्र, नियमित या बदलता, और हाल के चक्र।",
        "निजी और आपके हाथ में" to "सिर्फ़ इस फ़ोन पर, कभी साझा नहीं। निजी शब्दों में सूचनाएँ। कभी भी बंद करें।",
    ) else listOf(
        "Expected dates on your calendar" to "Softly marked days show when your next period is expected.",
        "A gentle reminder before" to "A discreet heads-up a few days earlier, at the time you choose.",
        "Quick check-in" to "Tell us if it started with one tap on the notification.",
        "Log every start" to "Save the dates and the estimates keep getting better.",
        "Cycle dashboard" to "Average, shortest and longest cycle, regular or varying, and recent cycles.",
        "Private and in your hands" to "Only on this phone, never shared. Discreet wording. Turn it off any time.",
    )
    fun cycleStepOf(n: String, total: String) = s("Step $n of $total", "चरण $n / $total")
    val cycleYesterday get() = s("Yesterday", "कल")
    val cycleLastStartHint get() = s("Roughly is fine. Tap a quick choice or pick a date.", "मोटा अंदाज़ा भी ठीक है। एक विकल्प चुनें या तारीख़ चुनें।")
    val cycleLengthsTitle get() = s("Your usual cycle", "आपका सामान्य चक्र")
    val cycleLengthsHint get() = s("We start with common values. Change them if yours differ.", "हम आम मान से शुरू करते हैं। अलग हों तो बदलें।")
    val daysUnit get() = s("days", "दिन")
    val cycleRemindHint get() = s("A discreet heads-up before it is expected.", "अपेक्षित दिन से पहले एक निजी सूचना।")
    val cycleSummaryTitle get() = s("All set?", "सब ठीक है?")
    val cycleSummaryHint get() = s("Tap any line to change it.", "बदलने के लिए किसी भी पंक्ति पर टैप करें।")
    fun cycleAccuracyTitle(n: Int, unlocked: Boolean) = when {
        unlocked -> s("Dashboard unlocked", "डैशबोर्ड खुल गया")
        n <= 1 -> s("Basic estimate", "सामान्य अनुमान")
        n == 2 -> s("Getting sharper", "अनुमान सटीक हो रहे हैं")
        else -> s("Your personal average", "आपका अपना औसत")
    }
    fun cycleAccuracyBody(n: Int, months: String, unlocked: Boolean) = when {
        unlocked -> s("Great! Your dashboard is ready with your average, regularity and history.", "बहुत बढ़िया! आपके औसत, नियमितता और इतिहास के साथ डैशबोर्ड तैयार है।")
        n <= 1 -> s("Based on your usual cycle. Add one more date to start learning your pattern.", "आपके सामान्य चक्र पर आधारित। आपका पैटर्न समझने के लिए एक और तारीख़ जोड़ें।")
        else -> s("Dates covering 6 months open your dashboard. Yours cover $months so far. Keep going!", "6 महीने की तारीख़ें डैशबोर्ड खोलती हैं। आपकी अब तक $months महीने की हैं। जारी रखें!")
    }
    fun cycleDatesAdded(n: String) = s(if (n == "1") "1 date added" else "$n dates added", "$n तारीख़ें जोड़ी गईं")
    val checkPanchang get() = s("Check Panchang", "पंचांग देखें")
    val yearTapHint get() = s("Tap a month to open it.", "किसी महीने को खोलने के लिए टैप करें।")
    val holidays get() = s("Holidays", "छुट्टियाँ")
    val govtHoliday get() = s("Govt holiday", "सरकारी अवकाश")
    val moonSighting get() = s("date may change", "तारीख बदल सकती है")
    val saturdayHoliday get() = s("Count Saturdays as holidays", "शनिवार को भी अवकाश गिनें")
    val otherWeeklyOffNote get() = s("Tap a day to mark it off", "अवकाश वाले दिन चुनें")
    val bestBreak get() = s("Best break", "सबसे बढ़िया अवकाश")
    val leaveChip get() = s("Leave", "छुट्टी")
    val keyLeave get() = s("Leave to take", "लेनी है")
    val keyHoliday get() = s("Holiday", "अवकाश")
    val keyWeeklyOff get() = s("Weekly off", "साप्ताहिक अवकाश")
    val allSaturdays get() = s("All Saturdays", "सभी शनिवार")
    val secondFourthSaturdays get() = s("2nd and 4th Saturdays only", "केवल दूसरा और चौथा शनिवार")
    val secondSaturday get() = s("2nd Saturday only", "केवल दूसरा शनिवार")
    val sundayHoliday get() = s("Count Sundays as holidays", "रविवार को अवकाश गिनें")
    val holidaySettings get() = s("Holiday settings", "अवकाश सेटिंग")
    val suggestedLeaves get() = s("Suggested leaves", "छुट्टी के सुझाव")
    val suggestedLeavesNote get() = s("Take a day or two off, get a long break", "एक-दो दिन की छुट्टी लें, लंबा अवकाश पाएँ")
    val suggestedLeavesBasis get() = s("Based on the government holiday list, your weekly days off and your own holidays. Government dates can change.",
        "सरकारी अवकाश सूची, आपकी साप्ताहिक छुट्टी और आपकी अपनी छुट्टियों पर आधारित। सरकारी तारीख़ें बदल सकती हैं।")
    fun noOfficialList(year: String) = s("The government list for $year is not out yet, so only the 3 national holidays and your own holidays are used for it.",
        "$year की सरकारी सूची अभी नहीं आई है, इसलिए उसके लिए केवल 3 राष्ट्रीय अवकाश और आपकी छुट्टियाँ ली गई हैं।")
    val maxLeaveDays get() = s("Leave days you can take", "आप कितने दिन की छुट्टी ले सकते हैं")
    fun takeLeaveOn(dates: String) = s("Take leave on $dates", "$dates को छुट्टी लें")
    fun daysForLeaves(days: String, leaves: String, one: Boolean) =
        s("$days days off for $leaves ${if (one) "leave" else "leaves"}", "$leaves दिन की छुट्टी में $days दिन का अवकाश")
    fun includesDays(names: String) = s("Includes $names", "शामिल: $names")
    val leaveKey get() = s("Blue: leave to take. Red: already off.", "नीला: छुट्टी लेनी है। लाल: पहले से अवकाश।")
    val addLeaveReminder get() = s("Add reminder", "रिमाइंडर जोड़ें")
    val leaveReminderAdded get() = s("Reminder added", "रिमाइंडर जुड़ गया")
    fun leaveEventName(dates: String) = s("Leave: $dates", "छुट्टी: $dates")
    fun noLeaveSuggestions(n: String, days: String, one: Boolean) = s(
        "No break of $days days or more uses exactly $n leave ${if (one) "day" else "days"} with your holiday settings.",
        "आपकी अवकाश सेटिंग में ठीक $n दिन की छुट्टी से $days या उससे ज़्यादा दिन का अवकाश नहीं बनता।")
    fun isWorkingSaturday(date: String) = s("$date is a working Saturday in your settings.", "आपकी सेटिंग में $date वाला शनिवार कार्य दिवस है।")
    fun saturdaysWouldGive(rule: org.sanatan.core.festival.SaturdayRule, count: String, one: Boolean): String {
        val which = when (rule) {
            org.sanatan.core.festival.SaturdayRule.ALL -> s("all Saturdays", "सभी शनिवार")
            org.sanatan.core.festival.SaturdayRule.SECOND_AND_FOURTH -> s("2nd and 4th Saturdays", "दूसरे और चौथे शनिवार")
            else -> s("the 2nd Saturday", "दूसरे शनिवार")
        }
        return s("Counting $which as holidays would give $count ${if (one) "break" else "breaks"}.", "$which को अवकाश गिनने पर $count अवकाश मिलेंगे।")
    }
    fun forExample(range: String, leave: String) = s("For example, $range with leave on $leave.", "जैसे $leave को छुट्टी लेकर $range।")
    val changeInHolidaySettings get() = s("You can change this in Holiday settings.", "इसे अवकाश सेटिंग में बदल सकते हैं।")
    val weeklyHolidays get() = s("Weekly holidays", "साप्ताहिक अवकाश")
    val otherWeeklyOff get() = s("Other weekly days off", "अन्य साप्ताहिक छुट्टी")
    val myHolidays get() = s("My holidays", "मेरी छुट्टियाँ")
    val myHoliday get() = s("Holiday", "अवकाश")
    val addHoliday get() = s("Add holiday", "छुट्टी जोड़ें")
    val editHoliday get() = s("Edit holiday", "छुट्टी बदलें")
    val deleteHoliday get() = s("Delete holiday?", "छुट्टी हटाएँ?")
    val holidayName get() = s("Name", "नाम")
    val holidayNameHint get() = s("For example, Office anniversary", "जैसे, कार्यालय स्थापना दिवस")
    val repeatYearly get() = s("Repeat every year", "हर साल दोहराएँ")
    val everyYear get() = s("Every year", "हर साल")
    val noHolidaysYet get() = s("No holidays of your own yet. Added days show in red on the calendar.", "अभी आपकी कोई छुट्टी नहीं है। जोड़े गए दिन कैलेंडर में लाल दिखेंगे।")
    val holidayNote get() = s("Government holidays are always included. Your holidays stay in this app on your phone.", "सरकारी अवकाश हमेशा शामिल रहते हैं। आपकी छुट्टियाँ आपके फ़ोन के इसी ऐप में रहती हैं।")
    val holidayLegend get() = s("Holiday", "अवकाश")
    /** [weekly] are the weekly days off, 0 = Sunday. */
    fun yearLegendHolidays(weekly: List<Int>, saturdays: org.sanatan.core.festival.SaturdayRule, own: Boolean, fullList: Boolean, year: String): String {
        val off = weekly.map { if (lang == Lang.HI) weekdaysLong[it] else weekdaysLong[it] + "s" }
        val days = if (fullList) s("government holidays (Central Government, Delhi, $year)", "सरकारी अवकाश (केंद्र सरकार, दिल्ली, $year)")
            else s("the 3 national holidays (no full government list for $year)", "3 राष्ट्रीय अवकाश ($year की पूरी सरकारी सूची उपलब्ध नहीं)")
        val some = when (saturdays) {
            org.sanatan.core.festival.SaturdayRule.SECOND_AND_FOURTH -> s("2nd and 4th Saturdays", "दूसरे और चौथे शनिवार")
            org.sanatan.core.festival.SaturdayRule.SECOND_ONLY -> s("2nd Saturdays", "दूसरे शनिवार")
            else -> null
        }
        val parts = off + listOfNotNull(some) + days + listOfNotNull(if (own) s("your own holidays", "आपकी अपनी छुट्टियाँ") else null)
        val list = if (parts.size == 1) parts[0] else parts.dropLast(1).joinToString(", ") + s(" and ", " और ") + parts.last()
        return s("Shaded: $list.", "रंगे हुए दिन: $list।")
    }
    val yearLegendCycle get() = s("Shaded: expected period days (estimates).", "रंगीन दिन: पीरियड के अनुमानित दिन।")
    val yearLegendEvents get() = s("Shaded: days with your events.", "रंगीन दिन: आपके इवेंट वाले दिन।")
    val yearLegendNoEvents get() = s("You have no events in this year.", "इस वर्ष आपका कोई इवेंट नहीं है।")
    val cycleEstimateNote get() = s("Dates are estimates, not medical advice.", "तिथियाँ अनुमान हैं, चिकित्सकीय सलाह नहीं।")
    val cycleSetUpForMe get() = s("Set it up for me", "मेरे लिए सेट करें")
    val notForMe get() = s("Not for me", "मेरे लिए नहीं")
    val cycleLaterNote get() = s("You can turn it on later in Settings.", "आप इसे बाद में सेटिंग्स में चालू कर सकती हैं।")
    val cycleEarlier get() = s("Add past periods", "पिछले मासिक धर्म जोड़ें")
    val cycleEarlierNote get() = s("The more dates you add, the sharper your predictions. Go back as far as you remember.", "जितनी ज़्यादा तारीख़ें जोड़ेंगी, अनुमान उतने सटीक होंगे। जितना याद हो, उतना पीछे जाएँ।")
    val cycleAddEarlier get() = s("Add another date", "एक और तारीख़ जोड़ें")
    val cycleEarlierMustBeBefore get() = s("Pick a date before the one above.", "ऊपर वाली तिथि से पहले की तिथि चुनें।")
    val dashTitle get() = s("Your cycle dashboard", "आपका चक्र डैशबोर्ड")
    val dashLockedTitle get() = s("Your dashboard is on its way", "आपका डैशबोर्ड तैयार हो रहा है")
    val dashLockedBody get() = s(
        "A clear picture needs a few cycles. Keep logging each period start, and after 6 months of records your dashboard opens with your average cycle, how regular it is and your recent pattern.",
        "साफ़ तस्वीर के लिए कुछ चक्र चाहिए। हर बार शुरुआत दर्ज करती रहें, 6 महीने के रिकॉर्ड के बाद आपका डैशबोर्ड खुलेगा: औसत चक्र, नियमितता और हाल का पैटर्न।")
    fun dashProgress(done: String, total: String) = s("$done of $total months", "$total में से $done महीने")
    val dashNeedLogs get() = s("Log at least 3 period starts in that time.", "इस दौरान कम से कम 3 शुरुआतें दर्ज करें।")
    val dashLongest get() = s("Longest", "सबसे लंबा")
    val dashShortest get() = s("Shortest", "सबसे छोटा")
    val dashCycles get() = s("Cycles logged", "दर्ज चक्र")
    val notifOffTitle get() = s("Allow notifications", "सूचनाओं की अनुमति दें")
    val notifOffBody get() = s("Notifications for Calendar Uday are turned off on this phone, so this alert cannot reach you. Turn them on in settings, then come back.",
        "इस फ़ोन पर कैलेंडर उदय की सूचनाएँ बंद हैं, इसलिए यह अलर्ट आप तक नहीं पहुँच सकता। सेटिंग्स में इन्हें चालू करें, फिर वापस आएँ।")
    val alarmSettingsTitle get() = s("Make alarms ring on time", "अलार्म समय पर बजें")

    // Reminders & Alarms, App Notifications, profile and the + button (Dec 2026). Hindi needs native review.
    val reminderLabel get() = s("Reminder", "रिमाइंडर")
    val alarmLabel get() = s("Alarm", "अलार्म")
    val alarmsLabel get() = s("Alarms", "अलार्म")
    val setReminder get() = s("Set Reminder", "रिमाइंडर लगाएँ")
    val setAlarm get() = s("Set Alarm", "अलार्म लगाएँ")
    val clear get() = s("Clear", "हटाएँ")
    val pleaseSetAlert get() = s("Please set a reminder/alarm.", "कृपया रिमाइंडर या अलार्म लगाएँ।")
    val remindersTabIntro get() = s("Everything you have set, by date. Reminders arrive like a message; alarms ring until you stop them.",
        "आपके सभी रिमाइंडर और अलार्म, तारीख के क्रम में। रिमाइंडर संदेश की तरह आते हैं; अलार्म तब तक बजते हैं जब तक आप बंद न करें।")
    val remindersEmpty get() = s("Nothing set yet. Tap + to add an event, or open any festival in $OCCASIONS_EN and set a reminder or alarm.",
        "अभी कुछ नहीं लगाया। इवेंट जोड़ने के लिए + दबाएँ, या $OCCASIONS_HI में कोई भी त्योहार खोलकर रिमाइंडर या अलार्म लगाएँ।")
    val alertOff get() = s("Off", "बंद")
    val turnOn get() = s("Turn on", "चालू करें")
    val appNotifications get() = s("App Notifications", "ऐप सूचनाएँ")
    val appNotificationsNote get() = s("A good morning note each day, with a wish on big festivals.", "हर सुबह एक शुभ संदेश, बड़े त्योहारों पर शुभकामना के साथ।")
    fun everyDayAt(t: String) = s("Every day at $t", "हर दिन $t")
    val notifyTime get() = s("Time", "समय")
    val addEventShort get() = s("Add Event", "इवेंट जोड़ें")
    val profile get() = s("Profile", "प्रोफ़ाइल")
    val aboutYou get() = s("A little about you", "अपने बारे में थोड़ा")
    val yourName get() = s("Your name", "आपका नाम")
    val yourNameHint get() = s("Used only to greet you", "सिर्फ़ आपको शुभकामना देने के लिए")
    val gender get() = s("Gender", "लिंग")
    val female get() = s("Female", "महिला")
    val male get() = s("Male", "पुरुष")
    val otherGender get() = s("Other", "अन्य")
    val profilePrivacy get() = s("Stays on this phone.", "यह जानकारी केवल इसी फ़ोन पर रहती है।")
    val edit get() = s("Edit", "बदलें")
    val fullPanchang get() = s("Full Panchang", "पूरा पंचांग")
    fun forDate(d: String) = s("For $d", "$d के लिए")
    val moonNew get() = s("New moon", "अमावस्या")
    val moonFull get() = s("Full moon", "पूर्णिमा")
}
