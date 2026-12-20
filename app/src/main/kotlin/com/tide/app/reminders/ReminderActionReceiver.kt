package com.tide.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderActionReceiver : BroadcastReceiver() {

    @Inject lateinit var itemRepository: ItemRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getLongExtra(ReminderNotifier.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderNotifier.cancelNotification(context, itemId)
                when (intent.action) {
                    ReminderNotifier.ACTION_DONE -> {
                        val item = itemRepository.getById(itemId)
                        if (item != null && !item.completed) {
                            itemRepository.toggleComplete(item)
                        }
                    }
                    ReminderNotifier.ACTION_SNOOZE_10M -> {
                        itemRepository.snoozeItem(itemId, minutes = 10)
                    }
                    ReminderNotifier.ACTION_SNOOZE_1H -> {
                        itemRepository.snoozeItem(itemId, minutes = 60)
                    }
                    ReminderNotifier.ACTION_SNOOZE_TOMORROW -> {
                        val defaultMorning = settingsRepository.settings.first().defaultReminderTime
                        val trigger = ReminderTimeMath.tomorrowMorningEpochMillis(defaultMorning)
                        reminderScheduler.scheduleAt(itemId, trigger)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
