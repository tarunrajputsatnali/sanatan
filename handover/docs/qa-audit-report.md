# Production-readiness audit: Calendar Uday

Date: 12 December 2026 (emulator date). Tested on one Android emulator (API 37, 1080x2400) on your PC. No real phone was used. Testing was done on a separate copy of the app, so your events and settings were not edited. Your app was then updated with the new version and its saved data is unchanged.

## 1. Overall result

- **Verdict: not ready for the Play Store yet.** The app itself works well. What blocks the Play Store is a small number of decisions and checks that only you can make (section 6).
- For sharing the APK directly with family or testers: ready, with minor issues.
- Issues found: 6. Fixed: 6. Open decisions and risks: 8.
- Tests passed: 80 logic tests and 5 on-device tests. Failed at the end: 0. One on-device alarm test failed at first only because a freshly installed copy did not yet have notification permission; it passed once permission was allowed.
- Android's code checker: 1 error before, 0 errors and 50 cosmetic warnings after.

## 2. Results by area

| Area | Status | Found | Fixed |
| --- | --- | --- | --- |
| Functional | Passed for what was run | 1 (AUD-06) | 1 |
| UI and UX | Passed | counted under Functional | |
| Screen sizes | Passed: small screen, landscape, large text | 0 | |
| Performance | Improved | 1 (AUD-04) | 1 |
| Stress | Passed | 0 | |
| Interruptions | Passed: lock, background, system kill, offline, time zone, permission removed, reboot | 0 | |
| Saved data | Passed | 0 | |
| Compatibility | Only one Android version run | 1 (AUD-03) | 1, not run on Android 8 |
| Security and privacy | Passed | 2 (AUD-01, AUD-02) | 2 |
| Accessibility | Partly checked | 1 (AUD-05) | 1 |
| Regression | Passed: logic tests, text cut-off test, manual checks | 0 | |
| Release build | Builds, signed with your key | 0 | |

## 3. Bugs found and fixed

### AUD-01: another app could crash Calendar (High)
- Screen: app start.
- Steps: open the app with a broken screen link, for example `day/notadate`.
- Expected: the app opens. Actual: it crashed.
- Cause: the link was used without being checked.
- Fix: links are now checked and bad ones ignored. Tests added.
- Verified: 7 broken and valid links, no crash.

### AUD-02: cycle data could be copied to Google backup (High, privacy)
- Screen: Cycle tracking, which says "Never uploaded or shared".
- Cause: Android backup was on with no exclusions.
- Fix: the cycle file is left out of cloud backup.
- Verified: backed up, erased and restored the test copy on the emulator's local backup. Events, alerts and settings came back; cycle data did not. Real Google cloud backup was not tried.
- Note: a direct phone-to-phone transfer still carries cycle data to your new phone.

### AUD-03: forced-update check did nothing on Android 8 (Low)
- Cause: it used a function that only exists from Android 9. The error was swallowed, so nothing crashed.
- Fix: use the version that works on both. Not run on an Android 8 device.

### AUD-04: Calendar screen used more battery than needed (Medium)
- Cause: the moving background and stickers redrew at every screen refresh.
- Fix: they now redraw 25 times a second. They look the same in screenshots; please judge the smoothness by eye.
- Verified: resting processor use fell from about 24 to 36% of one core to about 8 to 15%.

### AUD-05: switches had no spoken name (Low)
- Screens: Settings, Holiday settings, cycle setup.
- Fix: each switch is now named for screen readers. Verified on Holiday settings.

### AUD-06: searching Upcoming with no match showed a blank page (Low)
- Fix: it now says "Nothing found." Verified.

## 4. UI and UX

Already improved in this round: capitals and spelling, shorter screens, the hard edge above blue cards, cut-off dates, rounded coloured icons.

Still worth doing:
- Cycle pages are still purple while the rest of the cycle colouring is pink.
- A native Hindi reader should read the whole app once.

## 5. Performance (measured on the emulator, release build)

| Measure | Result |
| --- | --- |
| Cold start (6 runs) | 364 to 436 ms |
| Return to app (3 runs) | 174 to 238 ms |
| Memory | about 42 MB |
| Scrolling Upcoming | 5.8% slow frames (37 of 640) |
| Resting processor use, Calendar | 8 to 15% of one core |
| Resting processor use, Settings, Upcoming, background | 0% |
| 200 events saved at once | 1.7 to 2.0 s, none lost (test build) |
| Install file size | 3.2 MB |

Speed and size figures are from builds made before the last three small fixes. Real phones will differ. Battery drain over a day was not measured.

## 6. What is left

Decisions for you:
1. **Update and share links.** They point to an APK file on GitHub. The Play Store does not allow an app to send people elsewhere to update. These need to change to the Play listing before you publish.
2. **Full-screen alarm.** Google Play limits this permission to alarm and calling apps. You may be asked to justify it or remove it.
3. **App ID.** `org.sanatan.app` cannot be changed after publishing.
4. **Signing key.** Back up the folder `C:\Users\tarun\sanatan-keys`. If it is lost you cannot update the app.

Risks and checks:
5. Test on a real phone, especially alarms overnight with battery saver on.
6. If saved events were ever damaged, the app would show an empty list and the next save would replace them. Found by reading the code, not reproduced.
7. "Rate the app" opens a Play page that does not exist yet.
8. Hindi review by a native reader.

Not tested: real phone, other Android versions, incoming calls, low storage, home-screen widget, "Use my location", sharing cards, the daily and cycle reminders actually arriving, the look of the ringing alarm screen, TalkBack read aloud, colour contrast measurements, dark mode in this audit, cycle pages with large text, the Play Store upload format and Play signing. The final release file was built and its signature checked but not installed over your app.

## 7. Overall feedback

**Strengths:** it works fully offline, starts fast, is very small, keeps data on the phone, and alarms and reminders arrive on time and are set again after a restart.

**Weaknesses:** it has many features, so first-time users may need guidance to find leave suggestions and custom views. Cycle tracking inside a Hindu calendar may feel unexpected to some.

**Next steps, in order:** settle the four decisions above, try it on a real phone for a week, get the Hindi reviewed, then release to a small Play test group before a public launch.
