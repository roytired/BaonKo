# BaonKo — Development Plan

**BaonKo** is an offline-first daily student *baon* (allowance) budget tracker built in Kotlin, Jetpack Compose, and Material 3.

## Finalized Feature Choices
- **App Name:** BaonKo (`com.baonko.app`, min SDK 26)
- **Home Screen:**
  - Greeting: `"Hello (name), Your Baon for today is:"`
  - Custom Compose money/coins graphic
  - Big daily balance (e.g., `400 Pesos`)
  - Action buttons to **Add Baon** (`+`) or **Deduct Purchase** (`-`)
  - History list of baon additions & purchases (e.g., `+500 Daily Allowance`, `-20 Soda`)
  - Top-right Settings cog icon
- **Expense / Baon Entry:** `Amount + Note` (simple and fast daily logging)
- **Settings Screen:**
  - User name
  - Currency label (default: `Pesos`)
  - App theme (`System` / `Light` / `Dark`)
  - Daily reminder time
  - Leftover-baon behavior toggle: **Reset daily** vs **Carry over**
- **Notifications:**
  - Prompt on startup for notification permission (`POST_NOTIFICATIONS` on Android 13+)
  - Send a daily reminder once every 24 hours based on the device's local timezone and chosen reminder time

---

## 4-Milestone Roadmap

### Milestone 1 — Setup, Docs & Home Screen UI (Complete)
- [x] Scaffold Android project with `android create empty-activity`
- [x] Update `AGENTS.md` and create `PLAN.md`
- [x] Customize Material 3 `BaonKoTheme` (fresh green + coin gold palette, Light & Dark mode)
- [x] Build `BaonEntry` model + sample data (starting balance `400 Pesos`)
- [x] Build custom Compose `Canvas` coins graphic (`CoinsGraphic`) and `Amount + Note` dialog (`EntryDialog`)
- [x] Build `HomeScreen` with greeting, balance card, action buttons, `LazyColumn` history list, top-right Settings cog, and Light/Dark `@Preview`s
- [x] Verify with `.\gradlew.bat assembleDebug` and **Android Compose Preview**

### Milestone 2 — Room Database (Offline Storage) (Complete)
- [x] Add Room (`room-runtime`, `room-ktx`, `ksp` + `room-compiler`)
- [x] Create `BaonEntryEntity` (`id`, `amount`, `note`, `isAddition`, `timestampMillis`, `dateKey`)
- [x] Create `BaonEntryDao` (`Flow<List<BaonEntryEntity>>`, insert, delete) and `BaonDatabase`
- [x] Connect `HomeScreen` via a simple `HomeViewModel` so entries persist offline across app restarts
- [x] Support daily balance calculation for both **Reset daily** (today's date key) and **Carry over** (cumulative balance)

### Milestone 3 — Settings Screen & Preferences DataStore (Complete)
- [x] Add Jetpack Preferences DataStore (`datastore-preferences`)
- [x] Create `UserSettings` & `SettingsRepository` storing `name`, `currency`, `themeMode`, `reminderHour`, `reminderMinute`, and `carryOverLeftover`
- [x] Build `SettingsScreen` and wire navigation from the Home Screen's top-right Settings cog icon
- [x] Apply saved name, currency, theme, and leftover-baon toggle live on the Home Screen

### Milestone 4 — Notifications, WorkManager & Device Testing (Complete)
- [x] Add `POST_NOTIFICATIONS` permission in `AndroidManifest.xml` and request it gracefully on startup (Android 13+ / API 33+)
- [x] Add WorkManager (`work-runtime-ktx`) and create `DailyBaonReminderWorker` + notification channel
- [x] Schedule a once-per-24h reminder respecting the device's local timezone and the user's chosen reminder time (rescheduling when changed in Settings)
- [x] Test end-to-end on an Android Emulator / device via **Android Device Hub**
