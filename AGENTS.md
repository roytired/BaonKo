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
  - Preferences DataStore (`baonko_settings`) for user settings (name, currency, theme, reminder time, Reset daily vs. Carry over toggle)
  - WorkManager (`DailyBaonReminderWorker`) using self-rescheduling `OneTimeWorkRequest`s (`ExistingWorkPolicy.REPLACE`) tracked by timezone/offset signature so time edits and DST/timezone shifts apply reliably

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
  - Keep explicit `surfaceContainerLow` colors in both Light and Dark schemes so cards remain legible in Dark Mode, and keep `CoinsGraphic` driven dynamically by the live balance and `currencySymbolFor(currency)`.
- **Core Safety & Data Invariants:**
  - **Monetary Math:** Keep balance calculations and formatting normalized to integer cents (`Long` / `normalizeAmount`), validate entry amounts in `0.01..999_999_999.99` (max 2 decimals), and pass explicit `Locale` in unit tests.
  - **Single-Query Rollover:** Derive today's entries and carried-over balance atomically from one Room query (`observeEntriesUpToDate(dateKey)` with `dateKey <= :dateKey`) and refresh `todayDateKey` on `ON_RESUME`.
  - **Navigation & Compose State:** Always guard `backStack.size > 1` before popping `NavDisplay`, keep `rememberViewModelStoreNavEntryDecorator()` wired, use `rememberSaveable` for dialog/form states, and keep `Modifier` as the first optional parameter on reusable composables.
  - **Workflow Guardrails:** Stay on the user's current Git branch and keep dependency versions pinned in `gradle/libs.versions.toml` unless explicitly asked to change them.

## How to Check Your Work
- Run `.\gradlew.bat lint testDebugUnitTest assembleDebug` after edits to verify 0 lint errors, passing unit tests, and debug APK compilation (`gradlew.bat` automatically falls back to Android Studio's JBR if `JAVA_HOME` is unset).
- Visually inspect UI updates with **Android Compose Preview** or an emulator via **Android Device Hub**.

## How to Help Me
- I am a first-year IT student. Keep code simple and briefly explain new Android concepts before editing files.
