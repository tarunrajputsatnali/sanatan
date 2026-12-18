# QA audit brief from lu (2026-12-12)

Role: act as senior Android QA engineer, tester, UI/UX specialist, performance engineer, security auditor and mobile architect. Goal: make the app production-ready, stable, polished, responsive, fast, reliable. Do not only inspect code: investigate, run tests, interact with the running app, find problems, fix them, verify the fixes. NEVER claim a test passed unless you ran it and verified the result.

## Phase 1 Understand
Inspect the project, stack, architecture, screens, features, navigation, databases/APIs/local storage/dependencies, permissions, background processes, existing tests. Build an inventory of every screen, feature, button/interactive element, input field, navigation route, notification/background process, data storage operation. Derive expected behaviour from the implementation and docs, do not assume; flag ambiguous requirements.

## Phase 2 Functional
Buttons, navigation, back behaviour, forms and validation, search, filters, sorting, save/edit/delete, date and time calculations, notifications, settings, restart behaviour, persistence, error and confirmation messages. Normal and abnormal input: empty, invalid, very long text, special characters, emojis, duplicates, boundary dates/values, repeated taps.

## Phase 3 UI/UX audit (screen by screen)
Visual consistency: typography, sizes, weights, colours, contrast, padding, margins, alignment, icons, button sizes, corner radii, spacing, navigation. Layout: overlaps, clipped text, cut-off buttons, wrong positions, uneven spacing, whitespace, misalignment, overflow, hierarchy. UX: navigation ease, discoverability, steps for common actions, loading/empty/error/success states, confirmations, onboarding. Polish: transitions, animations, press feedback, micro-interactions, scrolling, consistency. No decorative animation that hurts performance. Improve UI while keeping product identity; do not redesign everything.

## Phase 4 Responsiveness and compatibility
Small/large screens, resolutions, aspect ratios, portrait and landscape (where supported), densities, large system font, navigation modes, status/system bar insets, light and dark. Check supported Android versions.

## Phase 5 Performance
Cold and warm start, transitions, button response, scrolling, frame drops, memory, CPU, battery, background activity, network requests, large assets. Look for leaks, needless recomposition, main-thread blocking, expensive DB work, inefficient loops, excessive background tasks, unoptimised images, unneeded dependencies. Optimise only with evidence. Report measured values only, never invented.

## Phase 6 Stress and edge cases
Rapid tapping, rapid screen switching, repeated launches, large stored data, many operations in a row, low storage, low memory, unexpected termination, interrupted operations. Look for crashes, freezes, duplicate records, data loss.

## Phase 7 Interruption and lifecycle
Phone call, switching apps, screen lock/unlock, background, force-stop, restart, connectivity loss, Wi-Fi to mobile data, permission revoked. Verify recovery and preserved data.

## Phase 8 Data integrity
Saved correctly, persists after restart, edit/delete hit the right record, duplicates prevented where needed, DB reliability, no accidental overwrite, app updates keep user data, migrations work. Never delete real user data or reset production databases; use test data and a safe environment.

## Phase 9 Security and privacy
Permissions, sensitive data storage, API keys, network, local DB security, logging of sensitive info, third-party SDKs, data sharing, user data deletion, backup configuration. Flag unnecessary permissions and insecure code. Follow Android best practice and OWASP MASVS. Never expose secrets in code, logs or reports.

## Phase 10 Accessibility
TalkBack, content descriptions, touch target sizes, readability, contrast, font scaling, screen reader navigation, labels. Improve without hurting the visual design.

## Phase 11 Automated tests
Use tools already in the project (JUnit, Espresso, UI Automator, Profiler, Gradle, Maestro if suitable). Unit, integration, UI, navigation, database, regression and edge-case tests; automate key user journeys; no needless new dependencies.

## Phase 12 Bug fixing and verification
Each issue: unique ID, problem, root cause, severity (Critical/High/Medium/Low), fix where safe, re-run the test, regression test, confirm resolved. Do not hide errors, disable features to pass tests, remove functionality, change intended behaviour, add fake data, or touch unrelated code. If a fix needs a product decision, explain and ask lu first.

## Phase 13 Final release audit
Build the release version: compile, install, launch, core functions, persistence, permissions, release-specific behaviour, crash logs, Android compatibility, app size, ProGuard/R8, signing and packaging. Do NOT publish or upload anywhere.

## Final report format
1. Overall quality: status, issues found/fixed/remaining, tests passed/failed/not executed.
2. Category table (Functional, UI/UX, Responsiveness, Performance, Stress, Interruption, Data Integrity, Compatibility, Security, Accessibility, Regression, Release Build) with Status, Issues Found, Issues Fixed. Verified results only.
3. Detailed bug report per issue: ID, screen/feature, description, steps to reproduce, expected, actual, severity, root cause, fix, verification.
4. UI/UX improvement report: inconsistencies, poor experiences, animation, layout, accessibility improvements.
5. Performance report with actual measured values only.
6. Remaining issues: anything not tested or verified, and why (missing devices, tools, credentials, permissions, infrastructure).
7. Final verdict: READY FOR PRODUCTION, READY WITH MINOR ISSUES, or NOT READY FOR PRODUCTION, with reasoning.

## Execution rules
Work phase by phase; do not stop after reading code; actually run tests; inspect the running app; fix verified bugs; re-run tests after each fix; preserve working functionality; no unverified claims; keep a record of every change; if a test cannot be done, say why. The goal is a reliable, smooth, polished, professional experience for real users, not code that merely looks good.
