package com.tide.app.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.SettingsRepository
import com.tide.app.widget.TideWidgetUpdater
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class ReminderFallbackWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val itemRepository: ItemRepository,
    private val settingsRepository: SettingsRepository,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val itemId = inputData.getLong(ReminderNotifier.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return Result.success()

        val item = itemRepository.getById(itemId)
        if (item != null && !item.completed && item.deletedAt == null) {
            val soundEnabled = settingsRepository.settings.first().soundEnabled
            ReminderNotifier.showReminder(applicationContext, item, soundEnabled)
        }
        return Result.success()
    }
}

@HiltWorker
class RescheduleWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val itemRepository: ItemRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: TideWidgetUpdater,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        itemRepository.rescheduleAllReminders()
        reminderScheduler.scheduleMidnightWidgetRefresh()
        widgetUpdater.requestUpdate()
        return Result.success()
    }
}
