# TIDE

Minimal pixel-styled weekly planner for Android. Offline-first, free and open source.

## Features
- **Week**: 7-tile pixel Week Strip, expandable day rows, inline quick add, drag-to-reschedule, swipe to complete or delete with Undo, and empty-state mascot **Pip**.
- **Tasks**: Inbox, user-created lists (up to 12) with pixel icons and open counts, Completed archive, priorities, repeat rules (daily/weekly/monthly/yearly), and full edit sheet with pinned Cancel/Save footer.
- **Calendar**: List, Month, Week, and Day views with pixel segmented control, notched today marker, item dots, all-day row, hour grid, and current-time line.
- **Notes**: Pinned and regular notes list with one-line previews, optional calendar date links, and a distraction-free editor with autosave and a keyboard-gated formatting toolbar (bold, italic, bullets, checklist, link to date).
- **Offline natural-language quick capture**: Pure-Kotlin rule-based parser (`:parser`) with live preview chips, ambiguity clarification cards, and multi-item review lists. Works completely offline.
- **Reliable reminders**: `AlarmManager` exact alarms (`setExactAndAllowWhileIdle`) with `setAndAllowWhileIdle` and `WorkManager` fallbacks, notification actions (Done, Snooze 10 min / 1 hour, Tomorrow), boot/timezone/package-replace rescheduling, and an in-app **Why didn't it ring?** diagnostics screen with test reminders and OEM battery links.
- **Real-time Glance widgets**: 6 responsive widgets — Week Cards, Today (interactive checkboxes), Next Up, Quick Add, Calendar Mini, and Notes — styled with notched-corner bitmaps and pixel titles.
- **Optional Google sign-in with Supabase**: Uses Credential Manager and `supabase-kt` with Keystore-encrypted session storage. **TIDE works 100% offline without an account**; signing in is completely optional.
- **Soft Pixel design system**: `1px = 2dp` stepped notched corners, bundled **Pixelify Sans** and **Silkscreen** fonts, **Readable font** toggle (`Inter`), 7 WCAG-verified palettes (light and dark), custom 12×12 pixel icons, optional **Pip** mascot, and optional blip sounds.

## Tech Stack
- **Language & UI**: Kotlin, Jetpack Compose, Material3 (fully overridden with the Soft Pixel design system), Navigation Compose, WindowSizeClass adaptive layouts
- **Data & DI**: Room (v3 with migrations), DataStore, Hilt, Kotlin Coroutines & Flow
- **Background & Widgets**: AlarmManager, WorkManager, Jetpack Glance
- **Optional Auth**: Supabase (`supabase-kt`, Ktor OkHttp), Android Credential Manager, Coil 3

## Requirements
- Android 15+ (API 35+, `targetSdk 37`)
- JDK 17 or 21 (Gradle toolchain pinned to JDK 21)
- Current Android Studio

## Build Steps
1. Clone the repository:
   ```powershell
   git clone https://github.com/Odd-Physce/tide-planner.git
   cd tide-planner
   ```
2. Copy `local.properties.example` to `local.properties` and fill in `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, and `GOOGLE_WEB_CLIENT_ID` (never commit `local.properties` or any `service_role` key).
3. Build the debug APK:
   ```powershell
   .\gradlew assembleDebug
   ```
4. Run unit tests:
   ```powershell
   .\gradlew testDebugUnitTest
   ```

> **Note:** TIDE works fully without an account. Signing in is optional and only affects the Profile screen.

## Screenshots
_Screenshots coming soon. Add captures from a physical Android 15+ device showing Week, Tasks, Calendar, Notes, Widgets, and Light/Dark palettes._

## What TIDE Will Never Do
- No ads
- No tracking or analytics SDKs
- No mandatory account or login wall
- No paywall

## Documentation & Links
- [LICENSE](LICENSE) — GNU General Public License v3.0
- [CHANGELOG.md](CHANGELOG.md) — Release history
- [DESIGN.md](DESIGN.md) — Soft Pixel tokens, components, palettes, and icons
- [REMINDERS.md](REMINDERS.md) — Reminder diagnostics and ADB verification steps
- [SUPABASE.md](SUPABASE.md) — Optional Google sign-in and Edge Function setup
- [CONTRIBUTING.md](CONTRIBUTING.md) & [SECURITY.md](SECURITY.md)
