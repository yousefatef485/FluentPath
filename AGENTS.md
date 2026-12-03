# AGENTS.md

FluentPath is a single-module Android app (Kotlin + Jetpack Compose, Firebase, Room) for Arabic-speaking English learners. `namespace = com.example`, `applicationId = com.englishmastery.fluentpath`.

## Critical workflow

- **Pushing to `main` publishes a release.** `.github/workflows/auto-deliver-apk.yml` builds, signs, creates tag `v1.0.<run_number>`, uploads the APK/AAB to GitHub Releases, sends it to Telegram, and updates Firestore `app_config/latest_release`. The Git Workflow Rules below require direct pushes after code changes, so expect every push to publish a release.
- On build failure CI runs `.github/scripts/ai_auto_fix.py` (Gemini `gemini-2.5-flash`), applies file edits, and pushes a `chore(ci)` commit with `[skip ci]`.
- CI installs JDK 21 and creates the Gradle 9.3.1 wrapper if `gradlew` is missing. There is no `gradlew`, JDK, or Android SDK in this Termux environment, so local builds/tests cannot be verified here.

## Build and test

- Build: `gradle wrapper --gradle-version 9.3.1`, then `./gradlew :app:assembleDebug` (requires JDK 21 + Android SDK).
- Unit tests are JUnit 4/Robolectric in `app/src/test`. Run all: `./gradlew :app:testDebugUnitTest`. Single test: `./gradlew :app:testDebugUnitTest --tests "com.example.CurriculumDatabaseSeederTest"`.
- Instrumented tests in `app/src/androidTest` need a device/emulator.
- Firestore rules tests (`firestore.test.js`) need the Firestore emulator on `127.0.0.1:8085` plus `@firebase/rules-unit-testing`; no `package.json` is committed and CI does not run them.

## Architecture

- Entry points: `MainActivity` (Compose UI), `FluentPathViewModel` (most app state), `FluentPathApp` (safe Firebase/Coil init).
- Navigation is manual: `AppTab` enum for 5 bottom tabs and `ActiveOverlay` sealed interface for full-screen screens in `MainActivity`. There is no Navigation Compose; add screens to both `when` blocks instead of a nav graph.
- Room DB `fluentpath_room_v1.db` (`FluentPathDatabase`, version 5) uses explicit migrations plus `fallbackToDestructiveMigration`. Any schema change needs a new `Migration` and version bump, or user data is wiped. Most entities live in `data/room`; starter word/sentence/rock/mineral/curriculum entities and DAOs live in `data/local/entity` and `data/local/dao`.
- Separate read-only SQLite asset `app/src/main/assets/databases/fluentpath_offline.db` is copied by `OfflineDictionaryHelper`; bump its `DB_VERSION` when changing the asset or existing installs keep the old copy. Rebuild data with `python3 scripts/extend_geo_db.py` (drops/recreates geo tables, idempotent).
- Curriculum JSON in `assets/curriculum` is seeded by `CurriculumDatabaseSeeder` using DataStore `LOCAL_CURRICULUM_VERSION` and `INSERT IGNORE` to preserve SM-2 progress. Bump `CURRENT_LOCAL_CURRICULUM_VERSION` when adding packs; do not replace user progress.
- `CurriculumAssetsImporter` is a second seed path for `vocab_a1_c2.json`, lessons, roleplays, idioms, and built-in books; it runs only when Room vocabulary is empty.
- `assets/seed/{words,sentences,rocks,minerals,curriculum}` is loaded by `SeedDataLoader` into the version-5 Room tables. Missing folders are skipped; it only runs when the matching table is empty.

## Firebase and config

- Firebase is optional: there is no `google-services.json`; `googleServices.missing.passthrough=true` and `MissingGoogleServicesStrategy.WARN` allow builds, and init is wrapped in `runCatching`. Do not add secrets to fix missing config.
- Firestore rules are default-deny and field-allowlisted. Add every new field/collection to `firestore.rules` and `firestore.test.js` or client writes fail. User data lives under `users/{uid}/{bookmarks,writing_history,srs_cards,books}`; curated global collections are read-only.
- `.env` feeds the Secrets Gradle plugin; `GEMINI_API_KEY` becomes `BuildConfig.GEMINI_API_KEY`. `.env` is gitignored, `.env.example` is the template, and a user-entered key in DataStore takes priority.
- Do not change the signing configs in `app/build.gradle.kts`. README step 5 (remove the debug `signingConfig`) is stale; the source comments and CI require them. CI generates a fallback keystore if secrets are missing.

## Gotchas

- Version code/name come from `VERSION_CODE`/`VERSION_NAME` or `appVersionCode`/`appVersionName` properties; CI uses `1.0.<run_number>`.
- The 8 dynamic launcher icons are `activity-alias` entries in `AndroidManifest.xml`, switched by `com.englishmastery.fluentpath.LiveIconManager`. Keep aliases and `ALL_ALIAS_SUFFIXES` in sync.
- `LiveIconManager` intentionally uses package `com.englishmastery.fluentpath` (matching applicationId) while app code uses `com.example`; do not "fix" this split.
- UI is Arabic-first with RTL support (`values-ar`, `supportsRtl`). Keep Arabic and English strings in sync.

## Git Workflow Rules
- After completing any code modifications or feature requests, always run `git status`, stage all changes, commit with a clear descriptive message, and push directly to `origin main`.
