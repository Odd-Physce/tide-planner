package com.tide.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.tide.app.core.model.TideItem
import com.tide.parser.RepeatCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure time-math helper (injectable clock/zone for deterministic unit tests).
 */
object ReminderTimeMath {
    const val IMMEDIATE_WINDOW_MS = 60_000L

    fun computeTriggerEpochMillis(
        item: TideItem,
        defaultAllDayTime: LocalTime,
        zoneId: ZoneId = runCatching { ZoneId.of(item.zoneId) }.getOrElse { ZoneId.systemDefault() },
    ): Long? {
        if (item.completed || item.deletedAt != null) return null
        val date = item.dueDate ?: return null
        val offsetMinutes = item.reminderOffset.minutesBefore ?: return null
        val effectiveTime = if (!item.isAllDay && item.dueTime != null) item.dueTime else defaultAllDayTime
        return RepeatCalculator.nextTriggerEpochMillis(
            date = date,
            time = effectiveTime,
            zoneId = zoneId,
            minutesBefore = offsetMinutes,
        )
    }

    /**
     * Returns adjusted trigger time:
     * - Future triggers: exact timestamp.
     * - Up to 1 minute in the past: fire immediately (now + 1s).
     * - Older than 1 minute in the past: null (stale — caller should skip or ask user).
     */
    fun normalizeForNow(triggerAtMillis: Long, nowMillis: Long): Long? = when {
        triggerAtMillis > nowMillis -> triggerAtMillis
        nowMillis - triggerAtMillis <= IMMEDIATE_WINDOW_MS -> nowMillis + 1_000L
        else -> null
    }

    fun nextMidnightEpochMillis(zoneId: ZoneId = ZoneId.systemDefault(), nowMillis: Long = System.currentTimeMillis()): Long {
        val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() + 2_000L
    }

    fun tomorrowMorningEpochMillis(
        defaultMorning: LocalTime,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
    ): Long {
        val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return LocalDate.of(today.year, today.month, today.dayOfMonth)
            .plusDays(1)
            .atTime(defaultMorning)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }
}

@Singleton
class ReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun schedule(
        item: TideItem,
        defaultAllDayTime: LocalTime = LocalTime.of(9, 0),
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        cancel(item.id)
        val rawTrigger = ReminderTimeMath.computeTriggerEpochMillis(item, defaultAllDayTime) ?: return
        val triggerAt = ReminderTimeMath.normalizeForNow(rawTrigger, nowMillis) ?: return
        scheduleAt(item.id, triggerAt, nowMillis)
    }

    fun scheduleAt(
        itemId: Long,
        triggerAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val delayMs = (triggerAtMillis - nowMillis).coerceAtLeast(1_000L)
        val canExact = PermissionStatus.check(context).exactAlarmsAllowed
        val pending = buildAlarmPendingIntent(itemId)

        val alarmScheduled = if (canExact) {
            runCatching {
                alarmManager?.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending,
                )
                true
            }.getOrDefault(false)
        } else {
            // Primary fallback when SCHEDULE_EXACT_ALARM is denied: inexact Doze-aware alarm
            runCatching {
                alarmManager?.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending,
                )
                true
            }.getOrDefault(false)
        }

        if (!alarmScheduled) {
            val work = OneTimeWorkRequestBuilder<ReminderFallbackWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(Data.Builder().putLong(ReminderNotifier.EXTRA_ITEM_ID, itemId).build())
                .addTag(workName(itemId))
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(workName(itemId), ExistingWorkPolicy.REPLACE, work)
        }
    }

    fun scheduleTestReminder(delaySeconds: Long = 10L) {
        val triggerAt = System.currentTimeMillis() + delaySeconds * 1_000L
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.tide.app.REMINDER_TEST"
            setPackage(context.packageName)
            putExtra(ReminderNotifier.EXTRA_IS_TEST, true)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            999_901,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val canExact = PermissionStatus.check(context).exactAlarmsAllowed
        runCatching {
            if (canExact) {
                alarmManager?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    fun scheduleMidnightWidgetRefresh() {
        val triggerAt = ReminderTimeMath.nextMidnightEpochMillis()
        val intent = Intent(context, BootRescheduleReceiver::class.java).apply {
            action = BootRescheduleReceiver.ACTION_MIDNIGHT_REFRESH
            setPackage(context.packageName)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            999_902,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val canExact = PermissionStatus.check(context).exactAlarmsAllowed
        runCatching {
            if (canExact) {
                alarmManager?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    fun cancel(itemId: Long) {
        val pending = buildAlarmPendingIntent(itemId)
        alarmManager?.cancel(pending)
        WorkManager.getInstance(context).cancelUniqueWork(workName(itemId))
        ReminderNotifier.cancelNotification(context, itemId)
    }

    private fun buildAlarmPendingIntent(itemId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.tide.app.REMINDER_FIRE"
            setPackage(context.packageName)
            putExtra(ReminderNotifier.EXTRA_ITEM_ID, itemId)
        }
        return PendingIntent.getBroadcast(
            context,
            itemId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun workName(itemId: Long): String = "tide_reminder_$itemId"
}
