# TIDE Reminders Reliability & Manual Test Guide

> **Note**: This repository's Android package ID is `com.tide.app`.

## Root Causes Diagnosed & Fixed
1. **Fallback scheduling**: Previously skipped `AlarmManager.setAndAllowWhileIdle` and jumped straight to `WorkManager`, which Doze heavily delays. Now uses `setExactAndAllowWhileIdle` when permitted, `setAndAllowWhileIdle` when exact alarms are denied, and `WorkManager` only if AlarmManager throws.
2. **Exact-alarm permission grant listener**: Added `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` to `BootRescheduleReceiver` so alarms automatically upgrade when granted.
3. **Missing boot/date broadcasts & launch self-heal**: Added `LOCKED_BOOT_COMPLETED`, `ACTION_DATE_CHANGED`, local midnight widget refresh alarm, and non-blocking launch self-heal via `RescheduleWorker`.
4. **Repeating next-occurrence scheduling**: `ReminderReceiver` now schedules the next occurrence alarm for repeating items when fired.
5. **Notification actions**: Added **Done**, **10 min**, **1 hour**, and **Tomorrow** (user's default reminder morning time).
6. **Separate notification channels**: `tide_reminders` (`IMPORTANCE_HIGH`, sound + vibration) and `tide_morning_summary` (`IMPORTANCE_LOW`, silent).
7. **Past-trigger handling**: Triggers ≤ 1 minute in the past fire immediately (`now + 1s`); older stale triggers are skipped cleanly.
8. **Diagnostics screen**: Settings → **"Why didn't it ring?"** checks notification permission, channel status, exact alarms, battery optimization, Do Not Disturb, OEM auto-start links (Samsung, Xiaomi/HyperOS, OPPO/ColorOS, Vivo, OnePlus), plus 10s/15s test buttons.

## Manual Verification Commands (`adb`)

### Check scheduled alarms
```bash
adb shell dumpsys alarm | grep com.tide.app
```

### Simulate Doze mode
```bash
adb shell dumpsys deviceidle force-idle
# Verify alarm still wakes device and posts notification
adb shell dumpsys deviceidle unforce
```

### Test Reboot Persistence
1. Schedule a reminder 3 minutes out (or create via Quick Capture / Edit Sheet / Inline row).
2. Reboot device (`adb reboot`).
3. Do not open TIDE; verify the reminder still rings on time.

### Test Timezone Change
1. Schedule a timed reminder for e.g. 16:00 local time.
2. Change timezone in Android System Settings.
3. Confirm `dumpsys alarm | grep com.tide.app` updates and fires at 16:00 in the new timezone.

### Force-Stop Note
Android cancels pending alarms on an explicit user Force Stop until the user opens the app again. Opening TIDE runs the launch self-heal worker (`tide_launch_self_heal`) and restores all future alarms automatically.
