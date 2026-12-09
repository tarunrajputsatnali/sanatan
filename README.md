# Calendar Udaya (कैलेंडर उदय)

*A little more meaning in every day.* (हर दिन में थोड़ा और अर्थ।)

A free, ad-free Hindu calendar and Panchang app. Android first, iOS later.
The code and repository keep the original project name, Sanatan (package `org.sanatan.app`).

- **Accurate:** every tithi, nakshatra, sunrise and muhurat is computed on the phone for your city
  (drik ganita), with the Swiss Ephemeris (Moshier) and Lahiri ayanamsa.
- **Offline:** no account, no ads, no tracking, no network needed.
- **Hindi and English**, North Indian (Purnimanta) months by default, Amanta as a setting.

## What is in v1

| Area | Contents |
| --- | --- |
| Today | Gregorian and Hindu date, five limbs with end times, sunrise, sunset, moonrise, moonset, current muhurat, today's festivals, what is coming |
| Calendar | Month grid with tithi per day and festival dots, day detail, year view |
| Festivals | About 60 festivals, jayantis and periods, plus every Ekadashi (with parana time), Purnima, Amavasya, Pradosh, Sankashti, Vinayaka Chaturthi, Masik Shivaratri, Sankranti and Panchak |
| Muhurat | Brahma, Abhijit, Vijaya, Godhuli, Rahu Kaal, Yamaganda, Gulika, Dur Muhurta |
| Reminders | Per festival or per vrat type, evening before, morning of, or a custom time; scheduled on the phone, ring like an alarm |
| My events | Personal events (birthday, anniversary, wedding ...) with a whole-day or timed entry, optional yearly repeat and an alarm 1 day before, on the day or at a chosen time; stored only on the phone |
| Cities | About 34,000 cities offline (GeoNames), with "use my location" |
| Sharing | Image card plus text for any day or festival |

## Project layout

```
core/   Kotlin Multiplatform library (no Android code), ready for iOS
  astro/      Kotlin port of the Swiss Ephemeris Moshier Sun and Moon, IAU 2006 precession,
              IAU 2000B nutation, Delta T, Lahiri ayanamsa, rise and set
  panchang/   tithi, nakshatra, yoga, karana, lunar months, samvat, muhurats
  festival/   festival catalog (rules as data) and the rule engine
  i18n/       Panchang terms in English and Hindi
app/    Android app, Jetpack Compose
```

## Accuracy checks

`./gradlew :core:jvmTest` runs:

- **SwissReferenceTest:** 600 random moments 1950 to 2100 against the Swiss Ephemeris C library
  (Moshier mode, Lahiri). Sun and Moon agree within 0.02 arcseconds.
- **RiseSetReferenceTest:** sunrise, sunset, moonrise and moonset for Delhi, New York and Chennai
  against `swe_rise_trans`. Agree within 4 seconds.
- **FestivalDatesTest:** major festival dates for New Delhi in 2026 and 2027 against Drik Panchang.

Days where Panchangs disagree (for example Holika Dahan 2026, which fell on a lunar eclipse) are
listed in the tests and flagged in the app.

## Build

Needs JDK 17 and the Android SDK. `./gradlew :app:assembleDebug`. Every push builds APKs in
GitHub Actions (see the Actions tab, artifact `sanatan-apk`).

## Forcing an update

The app reads one small file on launch and when it comes back to the foreground:
[`app-config.json`](app-config.json) on the `main` branch (the URL is `VERSION_CONFIG_URL` in
`app/src/main/kotlin/org/sanatan/app/AppLinks.kt`).

```json
{
  "minSupportedVersionCode": 0,
  "latestVersionCode": 1,
  "updateUrl": "https://example.com/where-to-get-the-app",
  "message": "",
  "messageHi": ""
}
```

To make everyone move to a new version:

1. Raise `versionCode` in `app/build.gradle.kts` for the new release, build and publish it.
2. Once it is available to download, set `minSupportedVersionCode` in `app-config.json` to that
   `versionCode` (and `updateUrl` to where it can be downloaded, https only), then commit to `main`.
3. Every install with a lower `versionCode` now shows a "Please update to continue" screen with an
   Update button and cannot use the app. `message` and `messageHi` replace the default text if set.

To undo it, set `minSupportedVersionCode` back to `0`.

Rules the app follows: **it fails open**. No network, a failed request, a bad file or no cached value
never blocks anyone. The last good value is cached on the phone, so an install that was told it is too
old stays blocked offline until it updates. The check runs at most every 15 minutes. Nothing else needs
the network; the app asks for the INTERNET permission only for this file. `latestVersionCode` is read
but not used yet (reserved for a gentle "update available" prompt). The file is only served from `main`,
so until `app-v1` is merged there the gate is inert, which is the safe default.

## License

GNU Affero General Public License v3.0 or later, see [LICENSE](LICENSE). The astronomical code is
a port of the Swiss Ephemeris by Astrodienst AG, used under its AGPL option.
City data: GeoNames, CC BY 4.0. Font: Inter, SIL Open Font License.
