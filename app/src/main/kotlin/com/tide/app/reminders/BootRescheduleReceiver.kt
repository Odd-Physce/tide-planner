package com.tide.app.reminders

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class BootRescheduleReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_MIDNIGHT_REFRESH = "com.tide.app.ACTION_MIDNIGHT_REFRESH"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ||
            action == ACTION_MIDNIGHT_REFRESH
        ) {
            val work = OneTimeWorkRequestBuilder<RescheduleWorker>().build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("tide_reschedule_all", ExistingWorkPolicy.REPLACE, work)
        }
    }
}
