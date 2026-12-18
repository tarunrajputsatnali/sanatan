# Calendar Chrono: handover (lives in the repo at `handover/`)

Backup made 2026-12-18. Purpose: a new Claude account (or any developer) can read this one file, understand the
whole idea, and keep building the app.

## 1. What this is

**Calendar Chrono** (working/code name **Sanatan**) is a free, ad-free **Hindu calendar and Panchang app for Android**
(iOS later). Tagline: *"A little more meaning in every day."* (हर दिन में थोड़ा और अर्थ).

- Owner: **lu** (GitHub `tarunrajputsatnali`). Play Console developer name: **Uday & co.**
- Offline, Hindi + English, no account, no ads, no INTERNET permission. Open source under **AGPL**.
- Daily Panchang, muhurat, festivals/vrats/jayantis, government holidays + suggested leaves, personal events,
  reminders and alarms, private cycle tracking (opt-in), home-screen widget, share cards.
- Out of scope: astrology, kundli, matching, shopping, puja booking, social.
- North Indian (Purnimanta) months and festival dates first; Amanta is a setting.
- Everything the app does today is in `store/app-features.md` (read it second).

## 2. What is in this folder

| Path | What |
| --- | --- |
| (zip only) `source/` | Latest code snapshot of branch `claude/project-thread-nwqjji`. In the repo, use that branch instead. |
| `repo-full-history.bundle` | Whole git history, all branches and PRs' branches. Restore: `git clone repo-full-history.bundle sanatan`, then `cd sanatan && git fetch ../repo-full-history.bundle "refs/remotes/origin/*:refs/remotes/origin/*"` and `git branch -r` (all branches appear as `origin/...`). |
| `docs/project-notes.md` | **Decisions, rules and history** kept by the previous Claude. Read this third. |
| `docs/qa-audit-*.md`, `docs/date_check_*` | Production audit (12 Dec) and festival date comparison vs Drik for 2026-2028. |
| `store/` | Current feature list and Play Store listing text (English + Hindi CSV). |
| `web-privacy-pages/` | Privacy policy / terms pages (the `gh-pages` branch, live at https://tarunrajputsatnali.github.io/sanatan/privacy.html). |
| `brand/` | App icon (SVG + PNG), older icon options, notification chime. |
| `reference/panchang-prototype/` | Original Python prototype of the Panchang maths and Swiss Ephemeris comparison. |
| `apk/` | Last test APK built (1.0.0). For a quick look only. |
| `screenshots/` | A few recent screenshots. |

## 3. Where the code really lives (important)

The GitHub repo https://github.com/tarunrajputsatnali/sanatan has **only a README on `main`**. All app code is in open,
unmerged pull requests. At backup time:

| PR | Branch | What |
| --- | --- | --- |
| 9 | `app-v1` into main | Base app (older "Uday" era) |
| 8 | `claude/project-thread-ejrz24` | Chrono rename, dark theme, Timeline, Alerts, holidays, release signing, etc. |
| 7 | `claude/project-thread-iq1khi` | Four 2027 festival date fixes |
| 10 | `claude/privacy-policy-pages` | Full EN/HI privacy page (into gh-pages) |
| 11 | `claude/project-thread-uw2zz1` | "Full policy" link in About |
| 12, 13 | `...3cs14i`, `...74augf` | Play listing text, feature list |
| 14 | `claude/project-thread-no263n` | Widget matches blue bar |
| 15 | `claude/project-thread-nwqjji` | versionCode 3. **Superset of 8, 11 and 14, so `source/` = this.** |

Next sensible step for a new session: make `main` hold the latest code (merge PR 15's branch, or open one PR from it
into `main` and close the older ones). Check PR 7 and PR 9 are included before merging.

## 4. Tech map

- Kotlin. `core/` = Kotlin Multiplatform library with **no Android code** (`astro/` Swiss Ephemeris Moshier port, Lahiri
  ayanamsa, `panchang/`, `festival/` rule engine with rules as data, `i18n/`, alarm planning). `app/` = Jetpack Compose Android app.
- Namespace/code package `org.sanatan.app`. Applicationid in code is `com.calendarchrono.app`, **but Play rejected it as taken**.
  lu must pick a free id (ideas: `com.calendarchrono.android`, `com.calendarchrono.official`,
  `com.calendarchronoapp.app`, `com.chrono.calendar.app`), set it in `app/build.gradle.kts` (`applicationId`). It is permanent after first Play upload.
- minSdk 26, targetSdk 36, JDK 17. Version: `sanatan.versionName` / `sanatan.versionCode` in `gradle.properties` (currently 1.0.0 / 3).
- Tests: `./gradlew :core:jvmTest` (Swiss reference, rise/set, festival dates, alarm plan). On-device tests under `app/src/androidTest`.
- Build: `./gradlew :app:assembleDebug`; Play bundle: `./gradlew :app:bundleRelease` on lu's PC.
- CI (`.github/workflows/build.yml`) only runs tests and checks the build; it publishes no APKs.
- Cities: 34,000 from GeoNames (`app/src/main/assets/cities.tsv`). Fonts: Inter (OFL).
- Cloud sandboxes cannot download the Android SDK (dl.google.com blocked), so Android builds run on lu's PC (`C:\Users\tarun\sanatan`) or GitHub Actions. Core tests can run in a cloud sandbox without Android.

## 5. Secrets (not in this backup, keep them yourself)

- **Release keystore and passwords are NOT in the repo or this zip.** Release builds read env vars or `~/.gradle/gradle.properties`:
  `SANATAN_KEYSTORE_FILE`, `SANATAN_KEYSTORE_PASSWORD`, `SANATAN_KEY_ALIAS` (default `sanatan`), `SANATAN_KEY_PASSWORD`.
  The keystore lives on lu's PC. **If it is lost, Play updates cannot be signed** (unless Play App Signing recovery is used). Back it up separately and safely.
- Contact email for the privacy policy: udaybuildingapps@gmail.com. Play developer account: "Uday & co.".

## 6. Open items at backup time

1. Choose a free Play package id and set it (see section 4), then build and upload.
2. Merge the app code into `main`; privacy pages PR 10 into `gh-pages`.
3. Play launch: target about 24 Jan 2027 if 12+ closed testers opted in by 24 Dec 2026 (14 days of testing).
4. Disputed festival dates: Holi 2026 (app 3 Mar vs Drik 4 Mar), Holi 2027 (govt 23 Mar vs app 22 Mar), Ekadashi two-sunrise rule (Pausha Putrada 2027, Vijaya 2027).
5. Hindi wording needs native review. Government holiday lists exist only for 2025-2027; add 2028 when published.
6. IP India trademark search for CHRONO/CHRONOS (classes 9/42) not done.
7. Monetisation plan (free for about a year, then extras only) is a recommendation, not built.
8. Removed on purpose: Google sign-in and Drive backup. Do not re-add without lu asking.

## 7. How lu likes to work

- Plain, short answers; decisions in the name of "does it look clean and premium". lu decides names, icons, wording.
- Big changes come as pull requests lu reviews. lu often asks to skip tests and screenshots on small changes.
- Alarms must never be missed. Cycle data stays private on the phone.

## 8. Start prompt for a new Claude account

Paste this, and attach or unzip this folder:

> I'm lu. This zip is the full backup of my Android app, Calendar Chrono (code name Sanatan), a free offline Hindu
> calendar and Panchang. Read `README.md`, then `store/app-features.md`, then `docs/project-notes.md`. The latest code is
> in `source/` (the git history is in `repo-full-history.bundle`). Rebuild your understanding of the app, tell me in
> a few lines what you understood and what is still open, then wait for my changes. Do not change the package id,
> name, or design decisions listed in the notes without asking me.

To put the code back on GitHub, from `source/`: `git init`, add the remote `https://github.com/tarunrajputsatnali/sanatan`, or
clone the bundle and push the branches you want.

## 9. Resuming if the Claude project and its memory were deleted

This folder is the memory. Everything a new session needs is here or in the repo:

1. The code is on GitHub: branch `claude/project-thread-nwqjji` (PR 15) is the latest and contains all other app work. The branches listed in section 3 stay in the repo as long as the repo exists.
2. The full zip (source snapshot, complete git bundle, test APK, screenshots) could not be put on GitHub from the cloud session. lu keeps a copy: download `calendar-chrono-backup.zip` from the project's files NOW and store it on your own drive, because it disappears if the project is deleted.
3. Paste the start prompt from section 8 into a new Claude session, with this repo connected. Point it at `handover/`.
4. NOT stored in the repo: the signing keystore and passwords (on lu's PC), Play Console access, the Claude artifact links in the notes (design canvas, spec, launch plan, QA report) which die with the old account, and the full screenshot library. The notes in `docs/project-notes.md` and `store/app-features.md` carry their conclusions.
