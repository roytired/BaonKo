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
  - WorkManager (`DailyBaonReminderWorker`) for once-per-24h local-timezone reminders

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

## How to Check Your Work
- Run `.\gradlew.bat assembleDebug testDebugUnitTest` after edits to verify compilation and unit tests (`gradlew.bat` automatically falls back to Android Studio's JBR if `JAVA_HOME` is unset).
- Visually inspect UI updates with **Android Compose Preview** or an emulator via **Android Device Hub**.

## How to Help Me
- I am a first-year IT student. Keep code simple and briefly explain new Android concepts before editing files.
