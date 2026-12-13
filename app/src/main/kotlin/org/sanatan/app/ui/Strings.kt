package org.sanatan.app.ui

import org.sanatan.core.i18n.Lang

/** Name of the festivals/vrats/events tab, kept in one place. */
const val OCCASIONS_EN = "Timeline"
const val OCCASIONS_HI = "समयरेखा" // Hindi wording to be reviewed

/** UI strings in English and Hindi. Hindi needs native review before release. */
class Strings(val lang: Lang) {
    private fun s(en: String, hi: String) = if (lang == Lang.HI) hi else en

    val appName get() = s("Calendar Chrono", "Calendar Chrono")
    val today get() = s("Today", "आज")
    val goToday get() = s("Go to today", "आज पर जाएँ")
    val calendar get() = s("Calendar", "पंचांग")
    val festivals get() = s("Festivals", "त्योहार")
    val reminders get() = s("Reminders", "रिमाइंडर")
    val pending get() = s("Pending", "बाकी")
    val markComplete get() = s("Mark complete", "पूरा हुआ")
    val completed get() = s("Completed", "पूरा हुआ")
    val pullForPast get() = s("Pull down to see past", "पिछले देखने के लिए नीचे खींचें")
    val upcomingHeading get() = s("Upcoming", "आने वाले")
    val alertsTab get() = s("Alerts", "अलर्ट") // the tab and its screen title: holds both reminders and alarms
    val settings get() = s("Settings", "सेटिंग्स")
    val more get() = s("More", "अधिक")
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
    val moreDetails get() = s("More details", "और विवरण")
    val showLess get() = s("Show less", "कम देखें")
    val keyMuhurats get() = s("Key muhurats", "मुख्य मुहूर्त")
    val share get() = s("Share", "शेयर करें")
    val remindMe get() = s("Set alarm", "अलार्म लगाएँ")
    val reminderOn get() = s("Alarm on", "अलार्म चालू")
    val search get() = s("Search", "खोजें")
    val suggestedLeaveKey get() = s("Suggested leave", "सुझाई गई छुट्टी")
    val nothingFound get() = s("Nothing found.", "कुछ नहीं मिला।")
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
    val parana get() = s("Parana (breaking the fast)", "पारण")
    val rule get() = s("How the date is set", "तिथि कैसे तय होती है")
    val tithiTime get() = s("Tithi time", "तिथि का समय")
    val quickAdd get() = s("Quick reminders & alarms", "त्वरित रिमाइंडर और अलार्म") // Hindi to be reviewed
    fun quickOn(n: String) = s("$n on", "$n चालू")
    val customView get() = s("Custom view", "अपना व्यू") // Hindi to be reviewed
    val customViewTitle get() = s("Choose what to show", "क्या दिखाना है, चुनें")
    val monthlyVrats get() = s("Monthly vrats", "मासिक व्रत")
    val expand get() = s("Expand", "खोलें")
    val done get() = s("Done", "हो गया")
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
    val profileSummary get() = s("Name, city, month system and time", "नाम, शहर, मास पद्धति और समय")
    val rateApp get() = s("Give feedback or rate the app", "सुझाव या रेटिंग दें")
    val rateAppNote get() = s("Opens the app's Play Store page", "प्ले स्टोर पर ऐप का पेज खुलेगा")
    val allowNotificationsToggle get() = s("Allow notifications", "सूचनाओं की अनुमति")
    val off get() = s("Off", "बंद")
    val selectAll get() = s("Select all", "सभी चुनें")
    val clearAll get() = s("Clear", "हटाएँ")
    val noChange get() = s("No change", "कोई बदलाव नहीं")
    val apply get() = s("Apply", "लागू करें")
    fun applyTo(n: String) = s("Apply to $n", "$n पर लागू करें")
    val quickPickHint get() = s("Tick the ones you want, then set a reminder or alarm.", "जिन्हें चाहें चुनें, फिर रिमाइंडर या अलार्म लगाएँ।")
    val quickNowChoose get() = s("Now choose Reminder or Alarm below, then press Apply.", "अब नीचे रिमाइंडर या अलार्म चुनें, फिर लागू करें दबाएँ।")
    fun quickApplied(n: String) = s("Applied to $n series", "$n श्रृंखलाओं पर लागू किया गया")
    val quickNotApplied get() = s("Not applied. Permission is needed for alerts.", "लागू नहीं हुआ। अलर्ट के लिए अनुमति चाहिए।")
    fun quickForSelected(n: String) = s("Set for $n selected", "चुनी हुई $n के लिए तय करें")
    val ok get() = s("OK", "ठीक है")
    val cancel get() = s("Cancel", "रद्द करें")
    /** Tagline chosen by lu (Dec 2026). Hindi needs native review. */
    val tagline get() = s("A little more meaning in every day.", "हर दिन में थोड़ा और अर्थ।")
    val aboutTagline get() = s("Free for everyone. No ads, no subscriptions, no paid features.", "सबके लिए निःशुल्क। कोई विज्ञापन नहीं, कोई सदस्यता नहीं, कोई सशुल्क सुविधा नहीं।")
    val aboutFeaturesTitle get() = s("What Calendar Chrono gives you", "Calendar Chrono में क्या मिलता है")
    val aboutFeatures get() = if (lang == Lang.HI) listOf(
        "हर दिन का पंचांग और मुहूर्त", "त्योहार, व्रत, जयंती और राष्ट्रीय दिवस", "आपके शहर के अनुसार समय", "हिंदी और अंग्रेज़ी, बिना इंटरनेट और पंजीकरण के",
    ) else listOf(
        "Daily Panchang and Muhurat", "Festivals, vrats, jayantis and national days", "Timings for your city", "Hindi and English, offline, no sign-up",
    )
    val aboutTryTitle get() = s("Make it yours", "इसे अपना बनाएँ")
    val aboutTry get() = if (lang == Lang.HI) listOf(
        "त्योहारों और व्रतों के रिमाइंडर या अलार्म लगाएँ", "जन्मदिन और सालगिरह जोड़ें", "अपना शहर और मास पद्धति चुनें",
    ) else listOf(
        "Set reminders or alarms for festivals", "Add birthdays and anniversaries", "Choose your city and month system",
    )
    val aboutShareLine get() = s("Know someone who would like it? Share Calendar Chrono with family and friends.", "कोई ऐसा जानते हैं जिसे यह पसंद आए? Calendar Chrono को परिवार और दोस्तों के साथ साझा करें।")
    val shareApp get() = s("Share app", "ऐप साझा करें")
    val shareAppMessage get() = s(
        "I use Calendar Chrono, a free Hindu calendar and Panchang app with no ads. A little more meaning in every day. Get it here: ",
        "मैं Calendar Chrono इस्तेमाल करता/करती हूँ। यह बिना विज्ञापन वाला निःशुल्क हिंदू कैलेंडर और पंचांग ऐप है। हर दिन में थोड़ा और अर्थ। यहाँ से पाएँ: ",
    )
    // Personal events
    val addEvent get() = s("+ Add event", "+ इवेंट जोड़ें")
    val editEvent get() = s("Edit event", "इवेंट बदलें")
    val myEvents get() = s("My Events", "मेरे इवेंट")
    val eventName get() = s("Event name", "इवेंट का नाम") // Hindi to be reviewed
    /** Shown one after another in the empty event name box. */
    val eventExamples get() = s(
        "Birthday|Task|Meeting|Anniversary|Doctor visit|Exam|Trip|Bill due|Puja|Wedding|Interview|Medicine|School fees|Housewarming",
        "जन्मदिन|कोई काम|मीटिंग|सालगिरह|डॉक्टर से मिलना|परीक्षा|यात्रा|बिल भरना|पूजा|शादी|इंटरव्यू|दवा लेना|स्कूल फ़ीस|गृह प्रवेश",
    ).split("|")
    val eventNameMissing get() = s("Please enter a name", "कृपया नाम लिखें")
    val eventNotes get() = s("Notes (optional)", "नोट्स (वैकल्पिक)")
    val noEvents get() = s("No events yet", "अभी कोई इवेंट नहीं")
    val noEventsNote get() = s("Add birthdays, anniversaries and other dates you do not want to miss.", "जन्मदिन, सालगिरह और अन्य ज़रूरी तारीख़ें जोड़ें।")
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
        org.sanatan.core.events.Repeat.QUARTERLY -> s("Every 3 months, on day $day", "हर 3 महीने, $day तारीख़ को")
        org.sanatan.core.events.Repeat.HALF_YEARLY -> s("Every 6 months, on day $day", "हर 6 महीने, $day तारीख़ को")
        org.sanatan.core.events.Repeat.YEARLY -> repeatYearly(dayMonth)
    }
    val eventStarts get() = s("Starts", "शुरू") // Hindi to be reviewed
    val eventEnds get() = s("Ends", "समाप्त")
    fun dayOfSpan(day: String, length: String) = s("Day $day of $length", "$length में से दिन $day")
    val whenToRepeat get() = s("Repeat", "दोहराएँ")
    val repeatNever get() = s("Never", "कभी नहीं")
    fun repeatWeekly(weekday: String) = s("Every week, on $weekday", "हर सप्ताह, $weekday को")
    fun repeatMonthly(day: String) = s("Every month, on day $day", "हर महीने, तारीख़ $day को")
    fun repeatYearly(date: String) = s("Every year, on $date", "हर साल, $date को")
    val no get() = s("No", "नहीं")
    val save get() = s("Save", "सहेजें")
    val deleteEventTitle get() = s("Delete this event?", "यह इवेंट हटाएँ?")
    val occasions get() = s(OCCASIONS_EN, OCCASIONS_HI)
    val cycleTitle get() = s("Cycle tracking", "मासिक चक्र")
    val cycleChip get() = s("Cycle", "चक्र")
    val cyclePrivacy get() = s(
        "Stays on this phone unless you add it to your Google backup. Dates are estimates, not medical advice.",
        "यह जानकारी इसी फ़ोन पर रहती है, जब तक आप इसे अपने Google बैकअप में न जोड़ें। तिथियाँ अनुमान हैं, चिकित्सकीय सलाह नहीं।")
    val cycleLastStart get() = s("Last period started on", "पिछला मासिक धर्म शुरू हुआ")
    val cycleLength get() = s("Average cycle length", "औसत चक्र अवधि")
    val periodLength get() = s("Period length", "मासिक धर्म की अवधि")
    fun days(n: String) = s(if (n == "1" || n == "१") "1 day".replace("1", n) else "$n days", "$n दिन")
    val cycleRemind get() = s("Remind me before it starts", "शुरू होने से पहले याद दिलाएँ")
    val cycleSetUp get() = s("Set up", "सेट करें")
    val cycleTurnOn get() = s("Turn on cycle tracking", "मासिक चक्र ट्रैकिंग चालू करें")
    val cycleViewData get() = s("View dashboard and data", "डैशबोर्ड और जानकारी देखें")
    val cycleEdit get() = s("Edit details", "विवरण बदलें")
    val cycleTurnOff get() = s("Turn off", "बंद करें")
    val cycleOffTitle get() = s("Turn off cycle tracking?", "मासिक चक्र ट्रैकिंग बंद करें?")
    val cycleOffNote get() = s("You can delete the saved dates, or keep them for later.", "आप सहेजी तिथियाँ हटा सकते हैं या बाद के लिए रख सकती हैं।")
    val cycleOffDelete get() = s("Turn off and delete", "बंद करें और हटाएँ")
    val cycleOffKeep get() = s("Turn off, keep data", "बंद करें, डेटा रखें")
    val cycleOffSummary get() = s("Off", "बंद")
    fun cycleSummary(cl: String, pl: String) = s("Every $cl days · lasts $pl days", "हर $cl दिन · $pl दिन तक")
    val cycleExpected get() = s("Expected period", "अपेक्षित मासिक धर्म")
    val cycleNext get() = s("Next expected", "अगला अपेक्षित")
    val cycleInProgress get() = s("Expected now", "अभी अपेक्षित")
    val cycleStartedToday get() = s("My period started today", "आज मासिक धर्म शुरू हुआ")
    val cycleStartedSaved get() = s("Saved. Future dates updated.", "सहेजा गया। आगे की तिथियाँ अपडेट हुईं।")
    val cycleEstimate get() = s("Estimates from your average cycle. Not a medical device or medical advice; ask a doctor.", "आपके औसत चक्र से अनुमान। यह चिकित्सा उपकरण या सलाह नहीं है; डॉक्टर से पूछें।")
    val cycleCalendarLine get() = s("Expected period day (estimate)", "अपेक्षित मासिक दिन (अनुमान)")
    val cycleNotifTitle get() = s("Personal reminder", "निजी रिमाइंडर")
    val cycleNotifBody get() = s("Open Calendar Chrono to see your calendar.", "अपना कैलेंडर देखने के लिए Calendar Chrono खोलें।")
    val cycleNotSet get() = s("Cycle tracking is off. Turn it on under More.", "मासिक चक्र ट्रैकिंग बंद है। इसे \"अधिक\" में चालू करें।")
    val cycleCheckBody get() = s("Quick check-in: did it start? Tap to update.", "छोटा सवाल: क्या यह शुरू हुआ? अपडेट करने के लिए टैप करें।")
    val cycleCheckYes get() = s("Yes, today", "हाँ, आज")
    val cycleCheckNotYet get() = s("Not yet", "अभी नहीं")
    val cycleLogTitle get() = s("Log period start", "मासिक धर्म की शुरुआत दर्ज करें")
    val cycleLogAsk get() = s("Did your period start?", "क्या आपका मासिक धर्म शुरू हुआ?")
    val cycleLogOther get() = s("Pick another date", "दूसरी तिथि चुनें")
    val cycleLogged get() = s("Logged. Future dates updated.", "दर्ज हो गया। आगे की तिथियाँ अपडेट हुईं।")
    val cycleLogStart get() = s("Log a period start", "शुरुआत दर्ज करें")
    val cycleAverage get() = s("Average cycle", "औसत चक्र")
    val cycleRecent get() = s("Recent cycles", "हाल के चक्र")
    val cycleRegular get() = s("Regular", "नियमित")
    val cycleVaries get() = s("Varies", "बदलता रहता है")
    val cycleRegularNote get() = s("Your recent cycles stay within about a week of each other.", "आपके हाल के चक्र आपस में लगभग एक सप्ताह के अंदर रहे हैं।")
    val cycleVariesNote get() = s("Your recent cycles differ by more than a week. Some variation is common.", "आपके हाल के चक्रों में एक सप्ताह से ज़्यादा अंतर है। कुछ अंतर होना आम है।")
    fun cycleNeedMore(n: String) = s("Log $n more period ${if (n == "1" || n == "१") "start" else "starts"} to see whether your cycle is regular.", "चक्र नियमित है या नहीं, यह देखने के लिए $n और शुरुआत दर्ज करें।")
    val cycleDoctor get() = s(
        "Your last few cycles were outside the usual 21 to 35 days. It may be worth talking to a doctor.",
        "आपके पिछले कुछ चक्र सामान्य 21 से 35 दिनों से बाहर रहे। डॉक्टर से बात करना अच्छा रहेगा।")
    val cycleUsingAverage get() = s("Expected dates use your logged average.", "अपेक्षित तिथियाँ आपके दर्ज औसत पर आधारित हैं।")
    val cycleHistory get() = s("Logged starts", "दर्ज शुरुआतें")
    val cycleRemoveTitle get() = s("Remove this date?", "यह तिथि हटाएँ?")
    val remove get() = s("Remove", "हटाएँ")
    val privacyPolicy get() = s("Privacy policy", "गोपनीयता नीति")
    val close get() = s("Close", "बंद करें")
    val privacyText get() = s(
        "Calendar Chrono has no ads, no tracking and no server of its own. You do not need an account.\n\n" +
            "On your phone: your name, city, settings, events, reminders, holidays and cycle data stay on this phone.\n\n" +
            "Location: only if you tap \"Use my location\". It is used on the phone to pick the nearest city and is not sent anywhere.\n\n" +
        "Internet: used only for Google sign-in and backup, if you choose it.\n\n" +
            "Google sign-in and backup (optional): your events, reminders, alarm history and settings are saved to a hidden app folder in your own Google Drive. " +
            "Cycle data is included only if you tick it, locked with your password. We cannot see the backup. " +
            "You can delete it here under More, Backup. The app's use of information from Google APIs follows the Google API Services User Data Policy, including the Limited Use requirements.\n\n" +
            "Android's own phone backup may copy app data to your Google account. Cycle data is left out of that cloud backup.\n\n" +
            "Uninstalling the app removes its data from your phone.\n\nQuestions: use the contact email on our Google Play page.",
        "Calendar Chrono में कोई विज्ञापन, ट्रैकिंग या अपना सर्वर नहीं है। खाते की ज़रूरत नहीं।\n\n" +
            "आपके फ़ोन पर: नाम, शहर, सेटिंग, इवेंट, रिमाइंडर, छुट्टियाँ और चक्र की जानकारी इसी फ़ोन पर रहती है।\n\n" +
            "स्थान: सिर्फ़ \"मेरा स्थान इस्तेमाल करें\" दबाने पर। पास का शहर चुनने के लिए फ़ोन पर ही इस्तेमाल होता है, कहीं भेजा नहीं जाता।\n\n" +
            "इंटरनेट: सिर्फ़ Google साइन इन और बैकअप के लिए, अगर आप चुनें।\n\n" +
            "Google साइन इन और बैकअप (वैकल्पिक): इवेंट, रिमाइंडर, अलार्म इतिहास और सेटिंग आपकी अपनी Google Drive के एक छिपे ऐप फ़ोल्डर में सहेजे जाते हैं। " +
            "चक्र की जानकारी आपके टिक करने पर ही, आपके पासवर्ड से बंद होकर जाती है। हम बैकअप नहीं देख सकते। " +
            "आप इसे अधिक, बैकअप में हटा सकते हैं। Google API से मिली जानकारी का उपयोग Google API Services User Data Policy और उसकी Limited Use शर्तों के अनुसार होता है।\n\n" +
            "Android का अपना फ़ोन बैकअप ऐप की जानकारी आपके Google खाते में रख सकता है। चक्र की जानकारी उस क्लाउड बैकअप में नहीं जाती।\n\n" +
            "ऐप हटाने पर फ़ोन से उसकी जानकारी हट जाती है।\n\nसवाल हों तो हमारे Google Play पेज पर दिए ईमेल पर लिखें।")
    val cityData get() = s("City data: GeoNames (CC BY 4.0). Font: Inter (OFL).", "शहर डेटा: GeoNames (CC BY 4.0)। फ़ॉन्ट: Inter (OFL)।")
    val welcome get() = s("Welcome to Calendar Chrono", "Calendar Chrono में आपका स्वागत है")
    val chooseCity get() = s("Choose your city", "अपना शहर चुनें")
    val cityWhy get() = s("Timings depend on where you are.", "समय आपके स्थान पर निर्भर करता है।")
    val allow get() = s("Allow", "अनुमति दें")
    val skip get() = s("Skip", "छोड़ें")
    // Permission step in onboarding and the alarm permissions card in Settings.
    val permTitle get() = s("Never miss an important day", "कोई खास दिन न छूटे")
    val permBody get() = s("Reminders and alarms, right on time.", "रिमाइंडर और अलार्म, ठीक समय पर।")
    val brandName get() = s("Calendar Chrono", "Calendar Chrono")
    val sampleBirthday get() = s("Rahul's birthday is tomorrow", "कल राहुल का जन्मदिन है")
    val sampleTask get() = s("Task: Pay electricity bill today", "कार्य: आज बिजली बिल भरें")
    val samplePuja get() = s("Alarm: Puja at 6:00 AM", "अलार्म: सुबह 6:00 बजे पूजा")
    val sampleEkadashi get() = s("Ekadashi tomorrow", "कल एकादशी है")
    val permDeniedBody get() = s("No problem. You can turn them on any time under More, Permissions.", "कोई बात नहीं। आप कभी भी \"अधिक\" में अनुमतियाँ से इन्हें चालू कर सकते हैं।")
    val openPhoneSettings get() = s("Open phone settings", "फ़ोन की सेटिंग्स खोलें")
    val alarmReadyTitle get() = s("Alarms for important work", "ज़रूरी कामों के अलार्म")
    val alarmReadyBody get() = s("Allow these so they ring on time.", "समय पर बजने के लिए इन्हें चालू करें।")
    val batteryNote get() = s("Light on battery: the app wakes only when an alarm is due.", "बैटरी कम लगती है: ऐप केवल अलार्म के समय जागता है।")
    val snooze10 get() = s("Snooze 10 min", "10 मिनट बाद")
    val sampleAlarmTime get() = s("9:00 AM", "सुबह 9:00")
    val sampleAlarmTitle get() = s("Submit tax form", "टैक्स फ़ॉर्म जमा करें")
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
    val exactAlarmNote get() = s("Allow exact alarms so reminders and alarms arrive on time.", "रिमाइंडर और अलार्म समय पर आएँ, इसके लिए सटीक अलार्म की अनुमति दें।")
    val openSettings get() = s("Open settings", "सेटिंग्स खोलें")
    val weekdaysShort get() = if (lang == Lang.HI) listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि") else listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val weekdaysLong get() = if (lang == Lang.HI) listOf("रविवार", "सोमवार", "मंगलवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार") else listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val monthsGregorian get() = if (lang == Lang.HI) listOf("जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर")
        else listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    fun everyLabel(name: String) = s("Every $name", "हर $name")

    // Added in the release audit (Dec 2026).
    val back get() = s("Back", "वापस")
    val previousMonth get() = s("Previous month", "पिछला महीना")
    val nextMonth get() = s("Next month", "अगला महीना")
    val previousYear get() = s("Previous year", "पिछला वर्ष")
    val nextYear get() = s("Next year", "अगला वर्ष")
    val locationDenied get() = s("Location permission was not given. Search for your city.", "स्थान की अनुमति नहीं मिली। शहर खोजें।")
    val notNow get() = s("Not now", "अभी नहीं")
    val alarmNeedsNotifications get() = s("Notifications are off, so reminders and alarms cannot reach you. Turn them on for Calendar Chrono.",
        "सूचनाएँ बंद हैं, इसलिए रिमाइंडर और अलार्म आप तक नहीं पहुँच सकते। Calendar Chrono के लिए सूचनाएँ चालू करें।")
    val alarmNeedsFullScreen get() = s("Allow full-screen alarms so alarms show over the lock screen.",
        "पूरी स्क्रीन वाले अलार्म की अनुमति दें, ताकि अलार्म लॉक स्क्रीन पर दिखें।")
    val alarmBatteryNote get() = s("Battery saver can delay alarms. Set this app's battery use to Unrestricted. On Xiaomi, Oppo, Vivo or Realme, also turn on Autostart.",
        "बैटरी सेवर अलार्म में देरी कर सकता है। इस ऐप का बैटरी उपयोग \"अप्रतिबंधित\" करें। शाओमी, ओप्पो, वीवो या रियलमी पर ऑटोस्टार्ट भी चालू करें।")

    // Notifications and reminders (Dec 2026): "Notify me" = notification, "Remind me" = alarm.
    val notifyMe get() = s("Set reminder", "रिमाइंडर लगाएँ")
    val notifyOn get() = s("Reminder on", "रिमाइंडर चालू")
    val notifyMeNote get() = s("Arrives quietly, like a message.", "संदेश की तरह चुपचाप आएगा।")
    val remindMeNote get() = s("Rings until you stop or snooze it.", "बंद या स्नूज़ करने तक बजेगा।")
    val alertBefore get() = s("Before", "पहले")
    val alertOnDay get() = s("On the day", "उसी दिन")
    val alertAfter get() = s("After", "बाद में")
    val alertAt get() = s("At", "समय")
    val alertWhen get() = s("When", "कब")
    fun daysBefore(n: Int, num: String) = if (n == 1) s("1 day before", "1 दिन पहले").replace("1", num) else s("$num days before", "$num दिन पहले")
    fun daysAfter(n: Int, num: String) = if (n == 1) s("1 day after", "1 दिन बाद").replace("1", num) else s("$num days after", "$num दिन बाद")
    fun cycleAlertWhen(days: Int, num: String) = when (days) {
        0 -> s("On the expected day", "अपेक्षित दिन")
        1 -> s("$num day before the expected day", "अपेक्षित दिन से $num दिन पहले")
        else -> s("$num days before the expected day", "अपेक्षित दिन से $num दिन पहले")
    }
    fun cycleDaysBeforeUnit(n: Int) = when (n) { 0 -> s("on the expected day", "अपेक्षित दिन पर"); 1 -> s("day before", "दिन पहले"); else -> s("days before", "दिन पहले") }
    val alertTime get() = s("Time", "समय")
    val pickTime get() = s("Pick a time", "समय चुनें")
    val pickTimeNote get() = s("Pick a time to set it.", "लगाने के लिए समय चुनें।")
    val alertPassed get() = s("This time has passed, so it will not ring.", "यह समय बीत चुका है, इसलिए नहीं बजेगा।")
    val pickAlertToSave get() = s("Pick a time for a reminder or alarm to save.", "सहेजने के लिए रिमाइंडर या अलार्म का समय चुनें।")
    val cycleAlertName get() = s("Cycle reminder", "चक्र रिमाइंडर")
    val eventAlert get() = s("Reminder and alarm", "रिमाइंडर और अलार्म")

    // Cycle tracking (setup and dashboard).
    fun cycleStepOf(n: String, total: String) = s("Step $n of $total", "चरण $n / $total")
    val cycleYesterday get() = s("Yesterday", "बीता कल")
    val cycleLastStartHint get() = s("Roughly is fine.", "मोटा अंदाज़ा भी ठीक है।")
    val cycleOtherDate get() = s("Other date", "कोई और तारीख़")
    val cyclePrivacyShort get() = s("Stays on this phone unless you back it up.", "बैकअप न करें तो सिर्फ़ इसी फ़ोन पर रहता है।")
    val cycleLengthsTitle get() = s("Your usual cycle", "आपका सामान्य चक्र")
    val cycleLengthsHint get() = s("Change if yours differ.", "अलग हों तो बदलें।")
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
        else -> s("Dates covering 6 months open your dashboard. So far yours cover $months. Keep going!", "6 महीने की तारीख़ें डैशबोर्ड खोलती हैं। आपकी अब तक $months महीने की हैं। जारी रखें!")
    }
    fun cycleDatesAdded(n: String) = s(if (n == "1") "1 date added" else "$n dates added", "$n तारीख़ें जोड़ी गईं")
    val checkPanchang get() = s("Check Panchang", "पंचांग देखें")
    val yearTapHint get() = s("Tap a month to open it.", "किसी महीने को खोलने के लिए टैप करें।")
    val holidays get() = s("Holidays", "छुट्टियाँ")
    val govtHoliday get() = s("Govt holiday", "सरकारी अवकाश")
    val moonSighting get() = s("date may change", "तारीख़ बदल सकती है")
    val saturdayHoliday get() = s("Count Saturdays as holidays", "शनिवार को भी अवकाश गिनें")
    val otherWeeklyOffNote get() = s("Tap a day to mark it off", "अवकाश वाले दिन चुनें")
    fun bestBreak(dates: String, days: String) = s("Best: $dates · $days days off", "सबसे अच्छा: $dates · $days दिन")
    val allSaturdays get() = s("All Saturdays", "सभी शनिवार")
    val secondFourthSaturdays get() = s("2nd and 4th Saturdays only", "केवल दूसरा और चौथा शनिवार")
    val secondSaturday get() = s("2nd Saturday only", "केवल दूसरा शनिवार")
    val sundayHoliday get() = s("Count Sundays as holidays", "रविवार को अवकाश गिनें")
    val holidaySettings get() = s("Holiday settings", "अवकाश सेटिंग")
    val suggestedLeaves get() = s("Suggested leaves", "छुट्टी के सुझाव")
    val suggestedLeavesNote get() = s("Take a day or two off, get a long break", "एक-दो दिन की छुट्टी लें, लंबा अवकाश पाएँ")
    val suggestedLeavesBasis get() = s("Government dates can change.", "सरकारी तारीख़ें बदल सकती हैं।")
    fun noOfficialList(year: String) = s("$year government list not out yet.", "$year की सरकारी सूची अभी नहीं आई।")
    val maxLeaveDays get() = s("Leaves", "छुट्टी")
    fun takeLeaveOn(dates: String) = s("Leave: $dates", "छुट्टी: $dates")
    val addLeaveReminder get() = s("Add reminder", "रिमाइंडर जोड़ें")
    val leaveReminderAdded get() = s("Reminder added", "रिमाइंडर जुड़ गया")
    fun leaveEventName(dates: String) = s("Leave: $dates", "छुट्टी: $dates")
    fun noLeaveSuggestions(n: String, one: Boolean) = s("No long break with $n ${if (one) "leave" else "leaves"}", "$n छुट्टी में कोई लंबा अवकाश नहीं")
    fun saturdaysWouldGive(rule: org.sanatan.core.festival.SaturdayRule) = when (rule) {
        org.sanatan.core.festival.SaturdayRule.ALL -> s("With all Saturdays off there is one.", "सभी शनिवार अवकाश हों तो मिलेगा।")
        org.sanatan.core.festival.SaturdayRule.SECOND_AND_FOURTH -> s("With 2nd and 4th Saturdays off there is one.", "दूसरा और चौथा शनिवार अवकाश हो तो मिलेगा।")
        else -> s("With the 2nd Saturday off there is one.", "दूसरा शनिवार अवकाश हो तो मिलेगा।")
    }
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
    val noHolidaysYet get() = s("Added days show in red on the calendar.", "जोड़े गए दिन कैलेंडर में लाल दिखेंगे।")
    val holidaySource get() = s("Source: Department of Personnel and Training holiday list (dopt.gov.in). This app does not represent any government.",
        "स्रोत: कार्मिक एवं प्रशिक्षण विभाग की अवकाश सूची (dopt.gov.in)। यह ऐप किसी सरकार का प्रतिनिधित्व नहीं करता।")
    val holidayNote get() = s("Government holidays are always included.", "सरकारी अवकाश हमेशा शामिल रहते हैं।")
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
        return s("Shaded: $list.", "रंगीन दिन: $list।")
    }
    val yearLegendCycle get() = s("Shaded: expected period days (estimates).", "रंगीन दिन: मासिक धर्म के अनुमानित दिन।")
    val yearLegendEvents get() = s("Shaded: days with your events.", "रंगीन दिन: आपके इवेंट वाले दिन।")
    val yearLegendNoEvents get() = s("You have no events in this year.", "इस वर्ष आपका कोई इवेंट नहीं है।")
    val cycleEstimateNote get() = s("Dates are estimates, not medical advice. Ask a doctor about your health.", "तिथियाँ अनुमान हैं, चिकित्सकीय सलाह नहीं। सेहत के लिए डॉक्टर से पूछें।")
    val cycleEarlier get() = s("Add past periods", "पिछले मासिक धर्म जोड़ें")
    val cycleEarlierNote get() = s("Optional. More dates, better estimates.", "ज़रूरी नहीं। ज़्यादा तारीख़ें, बेहतर अनुमान।")
    val cycleAddEarlier get() = s("Add another date", "एक और तारीख़ जोड़ें")
    val cycleEarlierMustBeBefore get() = s("Pick a date before the one above.", "ऊपर वाली तिथि से पहले की तिथि चुनें।")
    val dashTitle get() = s("Your cycle dashboard", "आपका चक्र डैशबोर्ड")
    val dashLockedTitle get() = s("Your dashboard is on its way", "आपका डैशबोर्ड तैयार हो रहा है")
    val dashLockedBody get() = s(
        "It opens after 6 months of logged periods.",
        "6 महीने के रिकॉर्ड के बाद यह खुलेगा।")
    fun dashProgress(done: String, total: String) = s("$done of $total months", "$total में से $done महीने")
    val dashNeedLogs get() = s("Log at least 3 period starts in that time.", "इस दौरान कम से कम 3 शुरुआतें दर्ज करें।")
    val dashLongest get() = s("Longest", "सबसे लंबा")
    val dashShortest get() = s("Shortest", "सबसे छोटा")
    val dashCycles get() = s("Cycles logged", "दर्ज चक्र")
    val notifOffTitle get() = s("Allow notifications", "सूचनाओं की अनुमति दें")
    val notifOffBody get() = s("Notifications are off, so this alert cannot reach you. Turn them on, then come back.",
        "सूचनाएँ बंद हैं, इसलिए यह अलर्ट आप तक नहीं पहुँचेगा। इन्हें चालू करें, फिर वापस आएँ।")
    val alarmSettingsTitle get() = s("Make alarms ring on time", "अलार्म समय पर बजें")

    // Reminders & Alarms, App Notifications, profile and the + button (Dec 2026). Hindi needs native review.
    val reminderLabel get() = s("Reminder", "रिमाइंडर")
    val alarmLabel get() = s("Alarm", "अलार्म")
    val alarmsLabel get() = s("Alarms", "अलार्म")
    val setReminder get() = s("Set reminder", "रिमाइंडर लगाएँ")
    val setAlarm get() = s("Set alarm", "अलार्म लगाएँ")
    val clear get() = s("Clear", "हटाएँ")
    val pleaseSetAlert get() = s("Please set a reminder or alarm.", "कृपया रिमाइंडर या अलार्म लगाएँ।")
    val remindersTabIntro get() = s("Reminders arrive like a message. Alarms ring until you stop them.",
        "रिमाइंडर संदेश की तरह आते हैं। अलार्म बंद करने तक बजते हैं।")
    val remindersEmpty get() = s("Nothing set yet. Tap + to add an event, or set one on any festival.",
        "अभी कुछ नहीं लगाया। + से इवेंट जोड़ें, या किसी त्योहार पर लगाएँ।")
    val alertOff get() = s("Off", "बंद")
    val turnOn get() = s("Turn on", "चालू करें")
    val addEventShort get() = s("Add event", "इवेंट जोड़ें")
    val profile get() = s("Profile", "प्रोफ़ाइल")
    val yourName get() = s("Your name", "आपका नाम")
    val yourNameHint get() = s("Used only to greet you", "सिर्फ़ आपको शुभकामना देने के लिए")
    val profilePrivacy get() = s("Kept on this phone, and in your backup if you use one.", "इसी फ़ोन पर, और बैकअप करें तो उसमें भी।")
    val edit get() = s("Edit", "बदलें")

    // Optional Google backup.
    val backup get() = s("Backup", "बैकअप")
    val backupSummary get() = s("Save to your Google Drive (optional)", "अपनी Google Drive में सहेजें (वैकल्पिक)")
    val backupTitle get() = s("Keep your data safe", "अपनी जानकारी सुरक्षित रखें")
    val backupIntro get() = s("Back up your events, reminders, alarms and settings, and get them back on a new phone.",
        "अपने इवेंट, रिमाइंडर, अलार्म और सेटिंग का बैकअप लें, और नए फ़ोन पर वापस पाएँ।")
    val backupOptional get() = s("Optional. The app works fully without it.", "वैकल्पिक है। ऐप इसके बिना भी पूरा चलता है।")
    val backupPrivacy get() = s("Saved in a hidden app folder in your own Google Drive. We have no server and cannot see it.",
        "आपकी अपनी Google Drive के एक छिपे ऐप फ़ोल्डर में सहेजा जाता है। हमारा कोई सर्वर नहीं है और हम इसे नहीं देख सकते।")
    val signInGoogle get() = s("Sign in with Google", "Google से साइन इन करें")
    val remindTitle get() = s("Keep your events safe", "अपने इवेंट सुरक्षित रखें")
    val remindBody get() = s("Sign in to back up your events and reminders, and get them back on a new phone.",
        "साइन इन करके इवेंट और रिमाइंडर का बैकअप लें, और नए फ़ोन पर वापस पाएँ।")
    val remindNote get() = s("Optional. Saved in your own Google Drive.", "वैकल्पिक। आपकी अपनी Google Drive में सहेजा जाता है।")
    val dontAskAgain get() = s("Don't ask again", "दोबारा न पूछें")
    val signInAgain get() = s("Sign in again", "फिर साइन इन करें")
    val signInNeeded get() = s("Automatic backup stopped. Sign in again to continue.", "स्वचालित बैकअप रुक गया है। जारी रखने के लिए फिर साइन इन करें।")
    val signOut get() = s("Sign out", "साइन आउट करें")
    fun lastBackup(at: String) = s("Last backup: $at", "पिछला बैकअप: $at")
    val noBackupYet get() = s("Not backed up yet", "अभी तक बैकअप नहीं लिया")
    val backupNow get() = s("Back up now", "अभी बैकअप लें")
    val restore get() = s("Restore", "वापस लाएँ")
    val backupAuto get() = s("Also backs up by itself after changes, when you are online.", "ऑनलाइन होने पर बदलाव के बाद अपने-आप भी बैकअप होता है।")
    val backupFound get() = s("Your Drive already has a backup. Restore it to this phone, or replace it with what is on this phone.",
        "आपकी Drive में पहले से एक बैकअप है। उसे इस फ़ोन पर वापस लाएँ, या इस फ़ोन की जानकारी से बदल दें।")
    val backupReplace get() = s("Replace backup", "बैकअप बदलें")
    val backupReplaceTitle get() = s("Replace the backup?", "बैकअप बदलें?")
    val backupReplaceNote get() = s("The backup in your Drive will be overwritten with what is on this phone.",
        "आपकी Drive का बैकअप इस फ़ोन की जानकारी से बदल दिया जाएगा।")
    val restoreTitle get() = s("Restore your backup?", "बैकअप वापस लाएँ?")
    val restoreNote get() = s("Events, reminders and settings on this phone will be replaced by the backup.",
        "इस फ़ोन के इवेंट, रिमाइंडर और सेटिंग की जगह बैकअप की जानकारी आ जाएगी।")
    val restoreCycleNote get() = s("This backup has cycle data. Enter your backup password to restore it too.",
        "इस बैकअप में चक्र की जानकारी है। उसे भी वापस लाने के लिए बैकअप पासवर्ड डालें।")
    val restoreSkipCycle get() = s("Skip cycle data", "चक्र की जानकारी छोड़ें")
    val backupCycle get() = s("Include my cycle data in the backup", "मेरे चक्र की जानकारी भी बैकअप में रखें")
    val backupCycleNote get() = s("Off unless you tick it. It is locked with a password you choose.",
        "आपके टिक करने पर ही शामिल होती है, और आपके चुने पासवर्ड से बंद रहती है।")
    val backupPasswordTitle get() = s("Choose a backup password", "बैकअप पासवर्ड चुनें")
    val backupPasswordNote get() = s("At least 6 characters. If you forget it, the cycle data in the backup cannot be recovered.",
        "कम से कम 6 अक्षर। भूल गए तो बैकअप की चक्र जानकारी वापस नहीं मिल सकती।")
    val password get() = s("Password", "पासवर्ड")
    val passwordAgain get() = s("Password again", "पासवर्ड दोबारा")
    val passwordMismatch get() = s("The two passwords do not match.", "दोनों पासवर्ड अलग हैं।")
    val deleteBackup get() = s("Delete my backup", "मेरा बैकअप हटाएँ")
    val deleteBackupTitle get() = s("Delete your backup?", "बैकअप हटाएँ?")
    val deleteBackupNote get() = s("It is removed from your Google Drive. What is on this phone stays.",
        "यह आपकी Google Drive से हट जाएगा। इस फ़ोन की जानकारी बनी रहेगी।")
    val backedUp get() = s("Backed up.", "बैकअप हो गया।")
    val restored get() = s("Restored.", "जानकारी वापस आ गई।")
    val backupDeleted get() = s("Backup deleted.", "बैकअप हटा दिया गया।")
    fun backupError(kind: org.sanatan.app.data.backup.BackupError.Kind): String = when (kind) {
        org.sanatan.app.data.backup.BackupError.Kind.NOT_CONFIGURED -> s("Google sign-in is not set up in this version of the app yet.", "ऐप के इस संस्करण में Google साइन इन अभी चालू नहीं है।")
        org.sanatan.app.data.backup.BackupError.Kind.CANCELLED -> s("Sign-in was not finished. Nothing changed.", "साइन इन पूरा नहीं हुआ। कुछ नहीं बदला।")
        org.sanatan.app.data.backup.BackupError.Kind.NO_ACCOUNT -> s("Add a Google account to this phone first.", "पहले इस फ़ोन में Google खाता जोड़ें।")
        org.sanatan.app.data.backup.BackupError.Kind.OFFLINE -> s("No internet. Try again when you are online.", "इंटरनेट नहीं है। ऑनलाइन होने पर फिर कोशिश करें।")
        org.sanatan.app.data.backup.BackupError.Kind.SIGN_IN_AGAIN -> s("Please sign in again.", "कृपया फिर साइन इन करें।")
        org.sanatan.app.data.backup.BackupError.Kind.NO_BACKUP -> s("There is no backup in your Drive yet.", "आपकी Drive में अभी कोई बैकअप नहीं है।")
        org.sanatan.app.data.backup.BackupError.Kind.BAD_FILE -> s("The backup could not be read. Nothing on this phone changed.", "बैकअप पढ़ा नहीं जा सका। इस फ़ोन में कुछ नहीं बदला।")
        org.sanatan.app.data.backup.BackupError.Kind.NEWER_APP -> s("This backup is from a newer version. Update the app first.", "यह बैकअप नए संस्करण का है। पहले ऐप अपडेट करें।")
        org.sanatan.app.data.backup.BackupError.Kind.WRONG_PASSWORD -> s("Wrong password. Nothing on this phone changed.", "पासवर्ड गलत है। इस फ़ोन में कुछ नहीं बदला।")
        org.sanatan.app.data.backup.BackupError.Kind.FAILED -> s("That did not work. Please try again.", "यह नहीं हो पाया। कृपया फिर कोशिश करें।")
    }
    fun forDate(d: String) = s("For $d", "$d के लिए")
    val moonNew get() = s("New moon", "अमावस्या")
    val moonFull get() = s("Full moon", "पूर्णिमा")
}
