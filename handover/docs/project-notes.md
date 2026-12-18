# Project notes (copied from the project's memory, state on 2026-12-18)

These are the working notes the previous Claude kept. Dates are when each fact was written. Where a later note
contradicts an earlier one, the later one wins. `app-features.md` in `store/` is the best description of the app as built.

## Index / decisions timeline (MEMORY.md)

- App: Sanatan (repo/code name), a free, ad-free Hindu Calendar and Panchang app. Android first, iOS later.
- Features: Gregorian plus Hindu dates, daily Panchang, muhurat, festivals, vrats, jayantis, religious periods, annual view, city-based timings, personal reminders.
- Offline, Hindi and English, no mandatory registration, shareable.
- Out of scope: astrology, kundli, marriage matching, e-commerce, puja booking, social.
- Look (2026-12-07): minimal white and blue gradient, modern; replaced the earlier forest green/ivory/gold. Clean cards, clean yet premium.
- Decision 2026-12-07: Sanatan is open source under AGPL (not buying a Swiss Ephemeris license).
- Decision 2026-12-07: follow North Indian (Purnimanta) months and festival dates first (Amanta is a setting).
- Repo: https://github.com/tarunrajputsatnali/sanatan (public, AGPL). Code lives in open pull requests, not on `main`.
- Rebrand 2026-12-09/10: "Calendar Uday" (कैलेंडर उदय), tagline "A little more meaning in every day." (हर दिन में थोड़ा और अर्थ, Hindi needs native review). Icon chosen by lu: blue rounded square, white calendar with rings, sunrise.
- 2026-12-11 (PR 9 work): dark theme, aurora background, glass cards, Alerts tab (was Reminders), Planner, multi-select quick reminders sheet, new permission/onboarding screens.
- 2026-12-12 Calendar tab decisions (lu said the calendar screen is "sorted"): blue bar = themed animated background + sticker top-right, one tag + "+N", Go to today / Check Panchang buttons, same bar on day screen with prev/next arrows; year view = "< 2027 >" + one highlight mode (Holidays / My Events / Cycle); month grid = rounded-square fills, 4 colours only: Holiday red numbers, Cycle soft pink, My Events gold, 4th "Add more" dropdown (one type, green, empty by default); 2x2 legend; "My Events" with capital E; bottom bar = floating translucent glass pill; day screen order My Events, Festivals, Panchang, Muhurat. Holidays: official DoPT gazetted lists for 2025-2027 (2028 not published yet); Sundays always holidays, Saturdays via a Settings toggle. Open: Holi 2026 app 3 Mar vs govt/Drik 4 Mar; Holi 2027 govt 23 Mar vs app 22 Mar.
- 2026-12-13: app renamed "Calendar Chrono" (final, no suffix). lu's chosen icon (blue square, white calendar, clock badge) redrawn as vector. Upcoming tab renamed "Timeline" (समयरेखा) with pull-down past items; "Pending" card; notifications redesigned (blue Alarm/Reminder tag, event name + notes, chime, Mark complete / Open app); alarm screen centred with Mark complete + Snooze; Suggested leaves = collapsed per-break cards. Gender removed everywhere; cycle tracking is opt-in. Notifications are on-device only (new types need an app update).
- 2026-12-13/14: Play Console developer name "Uday & co." Play rejected `com.calendarchrono.app` as already in use; lu is choosing a free package id. Suggested options: com.calendarchrono.android, com.calendarchrono.official, com.calendarchronoapp.app, com.chrono.calendar.app.
- 2026-12-14: Google sign-in and Drive backup were REMOVED from the app (lu). The app has no INTERNET permission.
- lu asked to skip tests and screenshots for the latest work (2026-12-13). Earlier (2026-12-09) lu said no emulator screenshots at all.

## Product spec (spec.md)

- Recommended stack: Kotlin Multiplatform shared core + Jetpack Compose Android; iOS later on the same core. SQLite via SQLDelight (planned), GeoNames cities, AlarmManager reminders. No backend.
- Calc: drik ganita on the device, Swiss Ephemeris Moshier mode (no data files), Lahiri ayanamsa, festival rule engine (data rows), golden tests against a trusted Panchang.
- Open source under AGPL, so Swiss Ephemeris is free to use. All dependencies must be AGPL-compatible.
- Code in a public GitHub repo; APKs/bundles built outside the cloud sandbox (the sandbox cannot reach dl.google.com / Google Maven, so no Android builds there).
- The engine is a pure-Kotlin port of Swiss Ephemeris Moshier (no NDK), so it also runs on iOS via KMP.

## Panchang engine (panchang-engine.md)

- Engine: Swiss Ephemeris Moshier + Lahiri. Fallback if the license changes: Astronomy Engine (MIT, Kotlin) + own Lahiri/nutation code; both gave identical results.
- Match the Drik Panchang setup: New Delhi 28.6356, 77.2244, elevation 0, sunrise = upper limb with refraction.
- 7 Dec 2026 Delhi matched Drik within 1 minute on all elements. Festivals: 10/10 for 2026, 7/10 for 2027 at first prototype.
- Drik refuses most automated fetches; golden tests may need hand entry. Astrosage and Prokerala fetch fine.
- Kotlin port matches Swiss C within 0.02" and rise/set within 4 s. Lahiri matches Swiss exactly via IAU2006 to J2000 then IAU1976 to the 1956 epoch.
- Festival rule fixes: Holika Dahan = Purnima at pradosh, moved to the next day only if Purnima also at the next pradosh (2027 = Mar 21). Janmashtami Smarta = next day if it has Ashtami at sunrise + Rohini at nishita (2027 = Aug 25).
- Known disputed: Holika 2026 (lunar eclipse): Drik Mar 3, our rule gives Mar 2 (Braj also Mar 2).
- PR 7 fixed the kala for Radha Ashtami (sunrise), Sarva Pitru Amavasya (aparahna), Maha Navami (madhyahna), Sharad Purnima (nishita).
- Open: two-sunrise Ekadashi rule (2027 Pausha Putrada app Jan 19 vs Jan 18; Vijaya app Mar 3 vs Mar 4).
- Core tests can run in a sandbox by copying `core/` into a standalone Gradle project without the Android plugin (Maven Central is reachable).
- Prototype Python code is in `reference/panchang-prototype/`. Date comparison files are `docs/date_check_*`.

## Alerts and cycle (alerts-and-cycle.md, 2026-12-10, partly superseded by app-features.md)

- Wording: "Reminder" = normal notification (AlertStyle.NOTIFY), "Alarm" = rings (AlertStyle.REMIND), "App Notifications" = the app's own. Hindi: रिमाइंडर / अलार्म / ऐप सूचनाएँ (needs native review).
- When: before / on the day / after (N days, up to 30; cycle before only, 0-7) at any time.
- Data: Reminder.style + dayOffset (negative = before) + atMinutes, keyed targetId#style. PersonalEvent reminder/alarm EventAlert(offset, minutes) with alertsV2=true.
- App Notifications: one per morning (default 7 AM), two kinds on alternate days (DailyNotifier.kindFor; a famous festival day is always the Panchang kind). Panchang: "Good Morning <Name>! Happy <Festival>!"; Plan: "Good Morning <Name>! Plan your day" (opens Add Event).
- Whenever an alert is turned on while notifications are off, prompt to allow (AlertGate in Permissions.kt).
- Cycle: opt-in, soft pink card, "Not for me" skip; setup up to 3 recent starts; dashboard locked until 6 months and 2+ cycles; calendar cycle days #FFEEF2.
- (Gender question from the older design was later removed.)

## Design (design.md)

- Gradient 135deg #1E40AF > #2563EB > #3B82F6 on hero cards, selected states, primary buttons; light page bg fades #E3EDFF to #F5F8FD; cards #FFFFFF, border #E4E9F2; text #0F172A, muted #64748B, accent #2563EB/#1D4ED8.
- Fonts: Inter (UI) + Noto Sans Devanagari / the phone's Devanagari font (Hindi).
- Sun & Moon shown as ONE slim bar, icon + time only. Icon colours: sun amber #F59E0B, moon indigo #6366F1.
- Gregorian/national days are shown alongside Hindu ones everywhere. Festival motifs are drawn in code (FestivalArt.kt). No full-screen loading, use placeholders.
- Motion rules in ui/Motion.kt: 150-320 ms eased, no bounce, off when the phone's animator scale is 0.
- Personal reminders ring as real alarms (full screen, snooze). Alarms must never be missed: AlarmRearm.all on start/resume/boot/update/time change, 6 h catch-up (core AlarmPlan), Alerts tab warns about notifications / exact alarms / full-screen / battery saver.
- Widget: RemoteViews, small 2x2 + medium 4x2; never shows personal or cycle data.

## Naming (naming.md, checked 2026-12-13, web only, not legal advice)

- "Calendar Nova": RISKY. "Calendar Prime": AVOID (Amazon PRIME marks).
- Final: "Calendar Chrono". Check verdict: risky but usable. Chronos Calendar (com.kano.calv01) is old but still listed on some stores; US marks CHRONO reg 8024484 (Chrono Technologies LLC, class 42) and 97776783 (Bloodhound Intelligence, class 9) exist. calendarchrono .com/.app/.in looked unregistered (not confirmed).
- Not checked: IP India public search (CAPTCHA), full USPTO, X/YouTube/Facebook handles.
- lu wants names starting with "Calendar", English only. Tagline idea (undecided): "Calendar for Bharat".

## Launch plan (launch-plan.md)

- lu's strategy: free for about a year to maximise installs, then charge for the most-used features. Recommendation made: keep current features free forever, charge for new extras (supporter purchase, themes/widgets, cloud backup, family sharing).
- Target: live about 24 Jan 2027 if 12+ closed testers opted in by 24 Dec 2026 (personal account rule: 12 testers x 14 consecutive days).
- Package name is permanent after the first Play upload.
- India GST: Google does not collect GST for India-based developers; lu handles own GST.
- Privacy policy hosted on GitHub Pages (gh-pages branch): https://tarunrajputsatnali.github.io/sanatan/privacy.html (also index.html, terms.html). Contact email udaybuildingapps@gmail.com, developer "Uday & co.". Source files are in `web-privacy-pages/`.
- Release builds are signed on lu's PC with a keystore that is NOT in the repo (see README, "Secrets").
