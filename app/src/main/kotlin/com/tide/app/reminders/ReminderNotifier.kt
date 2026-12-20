package com.tide.app.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tide.app.MainActivity
import com.tide.app.R
import com.tide.app.core.model.TideItem

object ReminderNotifier {
    const val CHANNEL_ID = "tide_reminders"
    const val SUMMARY_CHANNEL_ID = "tide_morning_summary"
    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_IS_TEST = "extra_is_test"
    const val ACTION_DONE = "com.tide.app.ACTION_DONE"
    const val ACTION_SNOOZE_10M = "com.tide.app.ACTION_SNOOZE_10M"
    const val ACTION_SNOOZE_1H = "com.tide.app.ACTION_SNOOZE_1H"
    const val ACTION_SNOOZE_TOMORROW = "com.tide.app.ACTION_SNOOZE_TOMORROW"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val highChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_description)
                enableVibration(true)
                setShowBadge(true)
                setSound(
                    Settings.System.DEFAULT_NOTIFICATION_URI,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
            }
            manager.createNotificationChannel(highChannel)
        }

        if (manager.getNotificationChannel(SUMMARY_CHANNEL_ID) == null) {
            val summaryChannel = NotificationChannel(
                SUMMARY_CHANNEL_ID,
                "Morning Summary",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Optional quiet morning overview of today's plan."
                enableVibration(false)
                setShowBadge(false)
            }
            manager.createNotificationChannel(summaryChannel)
        }
    }

    fun showTestReminder(context: Context, label: String = "Test reminder") {
        ensureChannels(context)
        if (!PermissionStatus.check(context).notificationsGranted) return
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tide_notif)
            .setContentTitle(label)
            .setContentText("Your TIDE reminders are configured and ringing on time.")
            .setColor(0xFF2F54EB.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
        runCatching {
            NotificationManagerCompat.from(context).notify(999_901, builder.build())
        }
    }

    fun showReminder(context: Context, item: TideItem, soundEnabled: Boolean = true) {
        ensureChannels(context)
        if (!PermissionStatus.check(context).notificationsGranted) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ITEM_ID, item.id)
        }
        val openPending = PendingIntent.getActivity(
            context,
            item.id.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun actionPending(action: String, codeOffset: Int): PendingIntent {
            val intent = Intent(context, ReminderActionReceiver::class.java).apply {
                this.action = action
                setPackage(context.packageName)
                putExtra(EXTRA_ITEM_ID, item.id)
            }
            return PendingIntent.getBroadcast(
                context,
                item.id.toInt() + codeOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val subtitle = buildString {
            item.dueTime?.let { append("$it") }
            if (item.notes.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(item.notes.take(80))
            }
            if (isEmpty()) append("Reminder")
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tide_notif)
            .setContentTitle(item.title)
            .setContentText(subtitle)
            .setColor(0xFF2F54EB.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Done", actionPending(ACTION_DONE, 100_000))
            .addAction(0, "10 min", actionPending(ACTION_SNOOZE_10M, 200_000))
            .addAction(0, "1 hour", actionPending(ACTION_SNOOZE_1H, 300_000))
            .addAction(0, "Tomorrow", actionPending(ACTION_SNOOZE_TOMORROW, 400_000))

        if (!soundEnabled) {
            builder.setSilent(true)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(item.id.toInt(), builder.build())
        }
    }

    fun cancelNotification(context: Context, itemId: Long) {
        NotificationManagerCompat.from(context).cancel(itemId.toInt())
    }
}
