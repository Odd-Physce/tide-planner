package com.tide.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.tide.app.reminders.ReminderNotifier
import com.tide.app.reminders.ReminderScheduler
import com.tide.app.reminders.RescheduleWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TideApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var reminderScheduler: ReminderScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        ReminderNotifier.ensureChannels(this)
        // Self-heal scheduled alarms and midnight widget refresh asynchronously (never blocks first frame)
        reminderScheduler.scheduleMidnightWidgetRefresh()
        runCatching {
            val work = OneTimeWorkRequestBuilder<RescheduleWorker>().build()
            WorkManager.getInstance(this)
                .enqueueUniqueWork("tide_launch_self_heal", ExistingWorkPolicy.KEEP, work)
        }
    }
}
