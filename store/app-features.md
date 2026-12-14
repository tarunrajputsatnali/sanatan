# Calendar Chrono: current feature list

Written 2026-12-14 from the code, not from older docs. The app is a free, ad-free Hindu calendar and Panchang for Android (Hindi and English). Tagline: "A little more meaning in every day." (हर दिन में थोड़ा और अर्थ).

## Where this code lives (read first)

`main` holds only the README. The app is in open pull requests, so everything below is **not on main yet**:

| Source | What it holds |
| --- | --- |
| PR 9 (`app-v1` into `main`) | The base app (Calendar Uday era): Panchang engine, festivals, Calendar, day screen, reminders, cycle tracking, widget. Older look, older names. |
| PR 8 (into `app-v1`) | Everything that makes it "Calendar Chrono": rename, dark theme, glass bottom bar, Timeline (planner), Alerts tab, Add Event form, holidays (government lists), Holiday settings, Suggested leaves, new onboarding and permission screens, new alarm screen and notifications, release signing, exact-alarm handling, Hindi city search. |
| PR 7 (into `app-v1`) | Four 2027 festival dates fixed (one day off). |
| PR 11 (into PR 8's branch) | "Full policy" link in the About privacy dialog. |
| PR 10 (into `gh-pages`) | Full English and Hindi privacy policy web page. |
| PR 12 (into `main`) | Play Store listing text (`store/listing-translations.csv`). |

Unless a row says otherwise, features below are in PR 8's branch (which includes PR 9's base) and nothing is merged to `main`. Features marked **[PR 9 base]** exist in both. The Google sign-in and Drive backup were removed from the app (2026-12-14); the app has no INTERNET permission.

Facts: package id `com.calendarchrono.app` in the code (Play rejected it as taken; lu is choosing another, so this will change). minSdk 26, targetSdk 36. Android only. Everything works offline.

## 1. Navigation

- Floating glass bottom bar, four tabs plus a raised blue **+**: **Calendar** (पंचांग), **Timeline** (समयरेखा), **+** (Add Event), **Alerts** (अलर्ट), **More** (अधिक, the Settings screen). Tapping the tab you are already in returns it to its first screen.
- Inner screens slide in; animations switch off when the phone's animations are off.
- Old "Today" links (widget, notifications) open the Calendar.
- Languages: Hindi and English, switch any time from More. Optional Devanagari digits when in Hindi. All offline.

## 2. Calendar tab

- **Blue bar** on top: big date, the day's Moon phase (or a festival sticker), one tag (tithi, Hindu month or festival) plus "+N" to expand, sun times. Buttons **Go to today** and **Check Panchang**. The same bar is on the day screen, with previous/next day arrows.
- **Month grid**, swipe left or right to change month. Each date shows its tithi (K/S + number). Rounded-square fills with a colour key:
  - Holiday: red number.
  - Cycle: soft pink (only when cycle tracking is on).
  - My Events: gold.
  - Today: solid blue.
  - "Add more": one optional extra kind from a dropdown (festivals, vrats, etc.), green, empty by default.
- Hindu month name and date range listed under the grid for the month shown.
- **Year view**: tap the month name. "< 2027 >" with one highlight mode at a time: Holidays, My Events or Cycle. Twelve small months; tap one to open it. A line explains what is shaded.
- Tap any date for the day screen. Selection has a glass-bead highlight; screen readers hear the kinds on each day.
- Limits: government holiday lists exist for 2025, 2026 and 2027 only (see section 8); other years show the 3 national holidays.

## 3. Day screen (Panchang and Muhurat)

- Reached by tapping a date, "Check Panchang", a morning notification or the widget. Section order: **My Events, Festivals, Panchang, Muhurat**.
- **Sun and Moon bar**: sunrise, sunset, moonrise, moonset (icon and time only).
- **Panchang card**: tithi, paksha, nakshatra, yoga, karana, vara (weekday), Hindu month (Purnimanta or Amanta, a setting), Vikram Samvat, Shaka Samvat, sun sign and moon sign, with start/end times. Adhik maas is marked.
- **Muhurat**: auspicious (Brahma Muhurta, Abhijit, Vijaya, Godhuli) and to avoid (Rahu Kaal, Yamaganda, Gulika, Dur Muhurta). Today shows a live "Now" card. "All muhurats" opens the full list for the day. (Varjyam exists in the model but is not calculated.)
- **Festivals** of the day with tithi time and a "How the date is set" explanation. A "disputed" note shows where Panchangs differ.
- **Share** a day's Panchang or a festival as an image card plus short text, via the Android share sheet (card shows city and tagline).
- Add an event for that day from here.
- All values calculated on the phone: pure-Kotlin port of Swiss Ephemeris (Moshier mode), Lahiri ayanamsa, for the chosen city. No data downloads.

## 4. Festivals, vrats, jayantis and religious periods

Shown on Timeline, Calendar and day screens; each has a detail page (about text, rule, tithi time, Share, Set reminder/alarm).

- **88 named Hindu observances** (North Indian / Purnimanta tradition first): festivals (Holi, Diwali, Navratri days, Raksha Bandhan, Ganesh Chaturthi, regional new years, harvest festivals...), vrats (Karwa Chauth, Ahoi Ashtami, Vat Savitri...), jayantis (Ram Navami, Janmashtami, Hanuman, Buddha Purnima, Guru Nanak and many more), and periods (Chaturmas, Navratri, Pitru Paksha, Holashtak, Kharmas, Panchak).
- **Monthly vrats**, one entry per occurrence, each remindable as a series: Ekadashi (with Parana window), Purnima, Amavasya (Somvati/Shani variants), Pradosh, Sankashti Chaturthi, Vinayaka Chaturthi, Masik Shivaratri, Sankranti, Kalashtami, Skanda Shashthi, Masik Durgashtami, Panchak.
- **51 national and global days**: Republic Day, Independence Day, Gandhi Jayanti, Christmas, Easter, Mother's Day etc., shown with Hindu ones.
- Hindi names and descriptions for all. Hindi wording is flagged in the code as needing native review.
- Limits: dates are rule-based and a few are disputed between Panchangs (e.g. Holi 2026/2027); the app says so on those days. Smarta Ekadashi rule is used. Moon-sighting holidays (Id) may differ.

## 5. Timeline tab (planner)

- One list for the next 12 months: month headings, one card per date, everything on that date inside (festivals, vrats, periods, national days, government holidays, My Events, expected cycle days).
- **Pull down at the top** to reveal past items (last 3 months).
- Search; filters **All, Cycle** (only when on), **My events**, and **Custom view** (tick any mix of festivals, vrats, jayantis, national and global, Hindu months, monthly vrats, Amavasya, Purnima, cycle, My events; remembered).
- A government holiday that is also a festival shows once, with a tag.
- **Pending** card at the top: reminders and alarms that went off and were not marked complete. Shows the newest, "+N" expands, **Mark complete** per item.
- Tap a festival or vrat to open its page; from the list you can set a reminder or alarm (one or both) per observance.

## 6. Alerts tab: reminders, alarms, App Notifications

Wording: **Reminder** = quiet notification (bell tag). **Alarm** = rings until stopped (alarm-clock tag). **App Notifications** = the app's own morning message.

- One list of every reminder and alarm in the next year (festivals, vrats, own events, cycle), grouped by month, one card per date. Filter All / Reminders / Alarms. Turned-off ones sit dimmed at the bottom (tap to set again).
- **Quick add**: tick any series (every Ekadashi, Purnima, Amavasya, Pradosh...), pick one shared reminder and/or alarm, press Apply once.
- Timing for each: Before / On the day / After, N days (up to 30 for events), any time of day. Cycle: before only (0 to 7 days).
- **Reminder notification**: event name plus notes, blue tag, rising four-note chime, buttons **Mark complete** and **Open app**.
- **Alarm screen** (over the lock screen): centred ringing clock, event and notes, **Mark complete** and **Snooze (10 min)**. The shade notification also has Dismiss.
- **Never miss one**: alarms are re-armed after boot, app update, time or time-zone change and app open; a 6-hour catch-up covers a phone that was off. The Alerts tab warns when notifications, exact alarms, full-screen alarms or battery saver would stop alarms, with a button to the right phone setting.
- Turning any alert on while notifications are off prompts to allow them.
- **App Notifications**: one every morning, default 7 AM, on alternate days: "Good Morning <Name>! Happy <Festival>!" (famous festivals only; opens that day's Panchang) and "Good Morning <Name>! Plan your day" (opens Add Event). A famous festival day always gets the Panchang one. Time and on/off in More > Permissions.
- Limits: all on-device, so new notification types need an app update.

## 7. Add Event form

- Opened from the **+** or from a day. Fields: **Event name** (required; box cycles examples such as Birthday, Meeting, Anniversary), **Date** (required; optional end date for multi-day events), **Repeat** (never, daily, weekdays, weekly, every 2 weeks, monthly, every 3 months, every 6 months, yearly, with a line saying exactly when), **Notes** (optional), **Reminder and Alarm** (Set Reminder / Set Alarm, collapsed and empty; at least one is required, with a time).
- Events are all-day (no start time). Edit and delete from the event; deletes ask first.
- Shown in gold on the calendar, on the day screen, Timeline and Alerts. Stored on the phone only.
- Hindi and English; not in share cards.

## 8. Holidays, Holiday settings and Suggested leaves

- **Government holidays** (Central Government, Delhi) for **2025, 2026 and 2027**, copied from the DoPT office memoranda; moon-sighting ones are marked "date may change". Source line shown in the app.
- **More > Holiday settings**: Sundays count as holidays (on by default), Saturdays (off / all / 2nd and 4th / 2nd only), other weekly days off (Monday to Friday), and **My holidays** (name, date, repeat every year; shown red). Government holidays are always included.
- **Suggested leaves**: pick how many leave days to spend (1 to 4); the app lists breaks where holidays and weekends join into 4+ days off with at least two days off per leave day. Best break shown first, per-break cards with a mini calendar (holidays red, leave days shaded), one open at a time, and a bell to add a reminder. If none exist, it says which Saturday setting would give some.
- Limit: no list for 2028 or later until the government publishes it; state or other-office lists are not included.

## 9. City and location

- **More > Profile > City**: search 34,000 cities (GeoNames, population over 15,000, with Hindi names for many), recent cities, or **Use my location** (coarse location, only when tapped; picks the nearest city on the phone, nothing sent anywhere).
- City sets sunrise, sunset, moon times, tithi timing, muhurats and time zone. Default city New Delhi.
- Background worker precomputes about two years for the city (after install, city change, weekly) so screens open fast.

## 10. Cycle tracking (opt-in, private)

- Off by default. Offered once at the end of onboarding (soft pink card: "Set up now" or "Not for me"), and in More. No gender question; nothing is assumed.
- **Setup**: one question per step: last start date, usual cycle length and period length (steppers), optional reminder (days before and time), optional earlier dates (up to 3 logs), summary to edit.
- Calendar shows expected days in soft pink (estimates); Timeline "Cycle" view lists the next expected periods.
- **Log a start** any time; **"Did it start?"** check-in notification at 10 AM for up to 3 days after the expected date (Yes, today / Not yet). Predictions use your own logged average once 2 cycles are logged.
- **Dashboard** unlocks after 6 months of logs (and 2+ cycles): average, last cycles chart, longest, shortest, Regular/Varies, a doctor note if the last 3 cycles are outside 21 to 35 days, and the history (remove a date).
- Notifications are discreet ("Personal reminder"). Never shown in share cards or the widget. Stays on the phone; excluded from Android cloud backup.
- **Turn off** asks: turn off and delete, or turn off and keep data.
- Labelled everywhere as estimates, not medical advice.

## 11. Home-screen widget

Small (2x2) and medium (4x2) blue widget: Gregorian and Hindu date, tithi, top festival (else nakshatra), the current or next muhurat. Follows app language and city. Never shows events or cycle data. Updates at midnight and when the muhurat changes. Tap opens the app. [PR 9 base]

## 12. Themes and look

- Light and dark follow the phone. Blue gradient look, glass cards, soft aurora background, floating glass bottom bar (blurred where the phone supports it, near-solid otherwise).
- Inter font; Hindi uses the phone's Devanagari font. Motion is short, no bounce, and off when the phone has animations off. Large-text safe layouts.
- Launcher icon: blue square, white calendar with a clock badge.

## 13. Onboarding and permissions

- First launch: **Name** (optional, used only for greetings) and **Language**; then **City**; then **Notifications** (example notifications shown before the system prompt) and **alarm permissions** (exact alarms, lock-screen alarms, battery, each with its state); then the cycle offer. Everything except language can be skipped. Back goes to the previous step.
- **More > Permissions**: Allow notifications, the alarm permissions card, and App Notifications on/off and time.
- Android permissions requested: notifications, exact alarms, full-screen intent, vibrate, boot completed, coarse location (optional). No internet, no contacts, no account.

## 14. More (Settings) and About

- Profile (name, city, month system Purnimanta/Amanta, 24-hour time), Language, Devanagari digits, Holiday settings, Cycle tracking card, Permissions.
- **About**: app icon, name, tagline, version, "Free for everyone. No ads, no subscriptions, no paid features.", feature bullets, credits (GeoNames CC BY 4.0, Inter OFL), and the **Privacy policy** dialog (short text on screen; "Full policy" link opens the web page, in PR 11 only).
- Open source under AGPL.

## Not in the app

No ads, accounts, sign-in, cloud sync or backup of its own (Android's phone backup may copy non-cycle data), analytics, astrology, kundli, matching, shopping, puja booking or social features. iOS not built.
