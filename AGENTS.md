# BaonKo — Android App Guidelines

## App Overview
- **App Name:** BaonKo (offline-first daily student allowance / *baon* budget tracker)
- **Package / Application ID:** `com.baonko.app`
- **Source Root:** `app/src/main/kotlin/com/baonko/app/`

## Tech Stack
- Kotlin + Jetpack Compose + Material 3 (never use XML layouts)
- Minimum Android SDK: 26
- Dependencies: Navigation 3 (`NavDisplay`), `material-icons-core`, KSP (standalone 2.3.x versioning)
- Offline-first persistence:
  - Room DB (`baonko.db`) for baon & purchase history (`Amount + Note`)
  - Preferences DataStore (`baonko_settings`) for user settings (name, currency, theme, color palette, Material You toggle, animations toggle, reminder time, Reset daily vs. Carry over toggle)
  - WorkManager (`DailyBaonReminderWorker`) using self-rescheduling `OneTimeWorkRequest`s tracked by timezone/offset signature: external callers (Settings edits, `MainActivity.onResume` timezone sync) use `ExistingWorkPolicy.REPLACE`/`KEEP`, while the worker saves the zone signature first, runs `pruneWork()`, and schedules the next day as its final non-retrying step via `ExistingWorkPolicy.APPEND_OR_REPLACE` (with capped retries and isolated `baonko_test_reminder_work` for test runs)

## Architecture Conventions
- Keep the project simple, readable, and single-module (`:app`).
- Organize code into clear folders:
  - `model/` — simple Kotlin `data class` models
  - `data/` — Room database, DAOs, repositories, and DataStore preferences
  - `ui/theme/` — Material 3 colors, typography, and `BaonKoTheme`
  - `ui/components/` — small reusable UI building blocks
  - `ui/home/` — Home Screen UI and previews
  - `ui/settings/` — Settings Screen UI, ViewModel, and previews
  - `notifications/` — notification channel, scheduler, and WorkManager worker
- **UI & Preview Invariants:**
  - Split screens into a stateful wrapper (`HomeScreen`, `SettingsScreen`) and a pure stateless `*Content` composable so `@Preview` functions never touch Room or DataStore.
  - Keep explicit `surfaceContainerLow` colors in both Light and Dark schemes so cards remain legible in Dark Mode, pair Material 3 accents with semantic `on*` tokens (`PaletteSwatchColors.onPrimary`, `onPrimaryContainer`, `onErrorContainer`) rather than luminance guesses, keep `ThemeTest` asserting `>= 4.5:1` contrast, and keep `BaonMoneyGraphic` driven dynamically by live balance (`contentKey` for `GenericCoins`, explicit white dark-mode highlights, and `currencySymbolFor(currency)`).
- **Core Safety & Data Invariants:**
  - **Monetary Math:** Keep balance calculations and formatting normalized to integer cents (`Long` / `normalizeAmount`), validate entry amounts in `0.01..999_999_999.99` (max 2 decimals), and pass explicit `Locale` in unit tests.
  - **Single-Query Rollover & Timezone Refresh:** Derive today's entries and carried-over balance atomically from one Room query (`observeEntriesUpToDate(dateKey)` with `dateKey <= :dateKey`) and refresh both `todayDateKey` and `ZoneId.systemDefault()` on `ON_RESUME` (plus timezone sync in `MainActivity.onResume`).
  - **Settings, Startup & Persistence Safety:** Use a single nullable `StateFlow<UserSettings?>` in `SettingsViewModel` (and `HomeUiState.isLoaded` + `DataStoreSettingsRepository.lastKnownSettings`) to avoid default/theme flashes and two-flow races; clamp `reminderHour` (`0..23`) and `reminderMinute` (`0..59`) on DataStore read as well as write; run Settings writes/reschedules on a serialized app-level `persistenceScope` so immediate Back navigation doesn't cancel them; keep `ReplaceFileCorruptionHandler` on DataStore.
  - **Unicode & 200% Font-Scale Layouts:** Keep emoji/surrogate truncation (`takeSafeChars`, `currencySymbolFor`) in pure Kotlin (no `android.icu` in JVM-tested models); use `heightIn(min = 52.dp)` on buttons, adapt dense rows (`<360dp` or `fontScale >= 1.4f`) and `TimeInput` (`<380dp` + horizontal scroll) while keeping normal phone layouts (`>= 360dp` at `1.0x` font scale) unchanged.
  - **Navigation & Compose State:** Always guard `backStack.size > 1` before popping `NavDisplay`, keep `rememberViewModelStoreNavEntryDecorator()` wired, use `rememberSaveable` for dialog/form states, and keep `Modifier` as the first optional parameter on reusable composables.
  - **Workflow Guardrails:** Stay on the user's current Git branch and keep dependency versions pinned in `gradle/libs.versions.toml` unless explicitly asked to change them.

## How to Check Your Work
- Run `.\gradlew.bat lint testDebugUnitTest assembleDebug` after edits to verify 0 lint errors, passing unit tests, and debug APK compilation (`gradlew.bat` automatically falls back to Android Studio's JBR if `JAVA_HOME` is unset).
- When changing date/time/number formatting or casing logic, also verify unit tests under a non-US locale (e.g., `$env:JAVA_TOOL_OPTIONS="-Duser.language=tr -Duser.country=TR"; .\gradlew.bat testDebugUnitTest --rerun-tasks --no-configuration-cache`).
- Visually inspect UI updates with **Android Compose Preview** or an emulator via **Android Device Hub**.

## How to Help Me
- I am a first-year IT student. Keep code simple and briefly explain new Android concepts before editing files.
