# Changelog

All notable changes to this repository are documented here.

## [1.0.0] — Open Source Version 1 (`versionCode 2`)

This release publishes **PaperWeek**, replacing the earlier `TIDE` prototype (`21a3aae`, `versionCode 1`) with a minimal, offline-first React Native / Expo weekly planner.

### Added
- Seven-day vertically scrollable weekly planner with month/year navigation and **Today** shortcut.
- Compact monthly calendar picker modal with active-week highlight and pending-task dots.
- Task creation, editing, completion/reopening with Reanimated checkbox animation, optional notes, and deletion with a 5-second **Undo** toast.
- Cross-week **Move Task** sheet with `Today`, `Tomorrow`, and `+1 week` shortcuts plus week navigation.
- Optional local task reminders with 24-hour time input, quick presets (`09:00`, `13:00`, `18:00`, `20:00`), inline validation, past-time warnings, and automatic reconciliation on launch/resume.
- Persisted show/hide completed tasks toggle in the header.
- Settings sheet with Light / Dark / System theme, Monday / Sunday week start, and live OS notification permission status with **Open system settings** fallback.
- Centralized `testID` registry and accessibility labels across interactive controls.

### Changed
- Adopted a fixed minimalist color system: pure white light (`#FFFFFF` / `#111111` / `#E5E5E5`), pure AMOLED black dark (`#000000` / `#FFFFFF` / `#262626`), and cobalt blue accent (`#2457F5`, lighter `#7EA0FF` for small text on black). Defaults to system theme with manual overrides.
- Rebuilt the add/edit task sheet with non-duplicated keyboard inset handling, smooth animations, scrollable content, collapsed reminder details until enabled, pinned **Add task / Save changes** button, and keyboard dismissal without losing drafts.
- Centered layout (`maxWidth: 680`) for larger phones and tablets.
- Bumped Android `versionCode` to `2` (`version: "1.0.0"`).

### Fixed
- Restored corrupted `frontend/app/_layout.tsx`.
- Fixed asset folder and config filename typos (`assets/`, `adaptive-icon.png`, `eslint.config.js`).
- Removed `sound: "default"` from Android notification channel setup so the system default sound is used cleanly, and guarded Expo Go channel initialization errors.
- Made the task row `...` action button interactive and enabled backdrop dismissal on modals.
- Replaced blocking `Alert.alert` dialogs with inline feedback and an undo toast.
