# Calendar Chrono

*A little more meaning in every day.* (हर दिन में थोड़ा और अर्थ।)

A free, ad-free Hindu calendar and Panchang app. Android first, iOS later.
The code and repository keep the original project name, Sanatan (app ID `com.calendarchrono.app`, code package `org.sanatan.app`).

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

Needs JDK 17 and the Android SDK. `./gradlew :app:assembleDebug`.

The app is offered through Google Play only, and Play delivers its updates. This repository publishes no
APKs: GitHub Actions only checks that the code builds and that the calendar tests pass. The bundle for Play
is built and signed on the maintainer's computer with `./gradlew :app:bundleRelease`.

## License

GNU Affero General Public License v3.0 or later, see [LICENSE](LICENSE). The astronomical code is
a port of the Swiss Ephemeris by Astrodienst AG, used under its AGPL option.
City data: GeoNames, CC BY 4.0. Font: Inter, SIL Open Font License.
