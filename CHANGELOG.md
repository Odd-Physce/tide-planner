# Changelog

## [1.0.0] - first public release
- **Week**: 7-tile pixel Week Strip, expandable day headers with today marker, swipe between weeks, inline quick-add row, long-press drag-to-reschedule, swipe left/right to delete (with Undo) or complete, and empty state with **Pip**.
- **Tasks**: Inbox, up to 12 custom lists with pixel icons and open counts, Completed archive, rename/delete/clear completed actions, repeating tasks (daily/weekly/monthly/yearly), priorities, and edit sheet with pinned Cancel/Save footer.
- **Calendar**: List, Month, Week, and Day views with pixel segmented control, notched today tile, single-dot indicators, all-day row, hour grid, and current-time indicator.
- **Notes**: Pinned and unpinned notes list with linked dates, search overlay, and full-screen editor with debounced autosave and keyboard-gated formatting toolbar (bold, italic, bullet list, checklist, link to date).
- **Offline Quick Capture (`:parser`)**: Deterministic rule-based Kotlin parser with live preview chips, ambiguity clarification cards, multi-item checkbox review list, and 206 unit tests.
- **Reliable Reminders**: `AlarmManager` exact alarms (`setExactAndAllowWhileIdle`) with `setAndAllowWhileIdle` and `WorkManager` fallbacks, notification actions (Done, Snooze 10 min, 1 hour, Tomorrow), boot/locked-boot/time/timezone/package-replace rescheduling, launch self-heal, and in-app **Why didn't it ring?** diagnostics with test reminders and OEM battery links.
- **Glance Widgets**: 6 responsive widgets — Week Cards, Today (tappable square checkboxes), Next Up, Quick Add, Calendar Mini, and Notes — using notched-corner bitmaps, pixel-rendered titles with monospace fallback, and per-widget configuration activity.
- **Soft Pixel Design System**: `1px = 2dp` stepped notched corners, hard offset shadows, checkerboard dither scrims, `steppedEasing` frame motion, bundled **Pixelify Sans** and **Silkscreen** fonts, **Readable font** toggle (`Inter`), 7 WCAG-verified light/dark palettes (Periwinkle default), custom 12×12 pixel icon set, optional **Pip** mascot, and optional blip sounds.
- **Backups & Data**: JSON export/import via Storage Access Framework, Room v3 schema with migrations, and DataStore preferences.
- **Optional Google Sign-In (Supabase)**: Credential Manager + `supabase-kt` + Keystore AES-256-GCM session storage, Profile screen (avatar/monogram, editable display name, Sign out preserving local data, Delete account calling Edge Function source in `supabase/functions/delete-account`), with offline-first local-only operation by default.
- **Platform Support**: Android 15+ (`minSdk 35`, `targetSdk 37`), edge-to-edge explicit insets, predictive back, adaptive layouts (Compact / Medium / Expanded two-pane), and 16 KB page-size alignment check.
- **Verification**: Automated WCAG contrast tests for all 14 palette variants (`PaletteContrastTest`), design invariants (`SoftPixelDesignTest`), backup/auth/reminder unit tests, and Room/UI androidTest sources.
