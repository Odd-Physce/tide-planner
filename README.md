# PaperWeek

A minimal, calm, offline-first weekly todo planner for Android, built with **React Native**, **Expo**, and **TypeScript**.

PaperWeek treats your week like a clean sheet of paper: seven vertically stacked days, crisp typography, generous whitespace, and zero clutter — no accounts, no ads, no subscriptions, and no cloud sync.

---

## Features

- **Seven-day weekly view** — Vertical, scrollable layout with clear weekday/date hierarchy and hairline dividers.
- **Fast task management** — Create, edit, complete/reopen, and delete tasks with optional subtle notes.
- **Compact monthly calendar picker** — Tap the month/year header to jump across months and years, with indicator dots on days that have pending tasks.
- **Cross-week task moving** — Move tasks via `Today`, `Tomorrow`, `+1 week`, or browse any week inside the task actions sheet (tap `...` or long-press a task).
- **Undo delete** — Removing a task shows a quiet bottom toast with a 5-second **Undo** action instead of intrusive alert dialogs.
- **Completed task visibility** — Persisted eye toggle in the header lets you hide or show completed tasks without losing them.
- **Keyboard-friendly editor** — The add/edit sheet resizes smoothly to stay above the soft keyboard, scrolls cleanly with large text or long titles, collapses reminder options until enabled, and keeps the **Add task / Save changes** button reachable.
- **Optional local reminders** — Per-task 24-hour reminder time with quick presets (`09:00`, `13:00`, `18:00`, `20:00`), past-time warnings, Android notification channel setup, permission status tracking, and automatic reminder reconciliation on launch/resume.
- **Fixed minimalist theme** — Pure white light mode (`#FFFFFF`), pure AMOLED black dark mode (`#000000`), and one fixed cobalt blue accent (`#2457F5`, lighter `#7EA0FF` for small accent text on black). Follows your system theme by default with manual Light / Dark / System overrides.
- **100% offline-first & private** — All tasks and preferences are stored locally on your device. Zero network requests, zero tracking, zero permissions beyond local notifications.

---

## Design System

| Token | Light | Dark (AMOLED) |
| --- | --- | --- |
| Background (`surface`) | `#FFFFFF` | `#000000` |
| Primary text (`onSurface`) | `#111111` | `#FFFFFF` |
| Secondary text (`muted`) | `#666666` | `#9A9A9A` |
| Dividers / borders | `#E5E5E5` | `#262626` |
| Accent (`brandPrimary`) | `#2457F5` | `#2457F5` |
| Small accent text (`accentText`) | `#2457F5` | `#7EA0FF` |

No dynamic wallpaper colors, no gradients, no heavy shadows, and restrained `400`/`500` typography weights.

---

## Install (Android)

1. Go to the [Releases](https://github.com/Odd-Physce/tide-planner/releases) page.
2. Download `paperweek-v1.0.0.apk` from **Assets**.
3. Open the APK on your Android device (allow installation from your browser or file manager if prompted).
4. Grant notification permission inside **Settings** if you want local task reminders.

> **Package ID:** `com.emergent.weeklyplanner.ix7uda`  
> **Version:** `1.0.0` (`versionCode 2`)

---

## Development Setup

### Prerequisites
- Node.js 20+ and Yarn 1.22
- For Android builds: Android Studio / Android SDK and JDK 17+
- For quick device preview: [Expo Go](https://expo.dev/go) on Android or an Android emulator

### Run locally

```bash
cd frontend
yarn install --frozen-lockfile
npx expo start
```

- Press `a` for an Android emulator or scan the QR code in Expo Go.
- Press `w` for the web preview.
- Run typecheck & lint:

```bash
cd frontend
npx tsc --noEmit
npx eslint app src constants
```

---

## Build a Standalone Android APK

Generate the native Android project and build locally with Gradle:

```bash
cd frontend
npx expo prebuild --platform android
cd android
./gradlew assembleRelease
```

On Windows PowerShell:

```powershell
cd frontend
npx expo prebuild --platform android
cd android
.\gradlew.bat assembleRelease
```

The APK will be generated at `frontend/android/app/build/outputs/apk/release/app-release.apk`.

To sign with your own keystore, supply signing properties via environment variables or `~/.gradle/gradle.properties` (never commit keystores or passwords).

---

## Project Structure

```text
frontend/
  app/
    _layout.tsx              # Root providers, theme sync, notification setup
    index.tsx                # Main weekly planner screen
    +html.tsx                # Web HTML shell
  src/
    theme.ts                 # Fixed light/dark/cobalt tokens & ThemeProvider
    components/
      PlannerHeader.tsx      # Month trigger, week navigation, completed toggle
      DaySection.tsx         # Daily section header, tasks, empty state
      TaskRow.tsx            # Checkbox spring animation, title, note, actions
      TaskEditorModal.tsx    # Keyboard-aware create/edit bottom sheet
      CalendarPickerModal.tsx# Compact monthly calendar selector
      MoveTaskSheet.tsx      # Cross-week task move, edit, delete sheet
      SettingsSheet.tsx      # Theme, first day of week, notification status
      ToastBar.tsx           # Undo toast & inline notices
      error-boundary.tsx     # Root render error recovery
    planner/
      types.ts               # Task & settings models
      date-utils.ts          # Week/month boundary math & 24h time helpers
      storage.ts             # Local persistence with validation
      notifications.ts       # Local notification channels & reconciliation
    utils/storage/           # Platform storage wrapper (AsyncStorage)
  constants/testIds/         # Stable testID registry
  assets/images/             # App icon, adaptive icon, splash, favicon
```

---

## Open Source & Contributing

PaperWeek is open source under the **GNU General Public License v3.0** ([LICENSE](./LICENSE)).

You are welcome to **fork this repository**, customize the app for your own workflow, report bugs, and contribute improvements via pull requests:

1. Fork the repository on GitHub.
2. Create a feature branch (`git checkout -b fix/your-improvement`).
3. Keep changes focused and minimal, following the existing design system.
4. Verify `npx tsc --noEmit` and `npx eslint app src constants` pass in `frontend/`.
5. Open a pull request describing what changed and how you tested it.

---

## Known Limitations

- Local reminder notifications only fire in a standalone/development Android build (not in the web preview or full Expo Go background scenarios).
- Release builds are signed with a project release key; if you build your own fork, sign it with your own keystore.
- Reminder delivery timing depends on Android battery optimization policies and granted notification permissions.
