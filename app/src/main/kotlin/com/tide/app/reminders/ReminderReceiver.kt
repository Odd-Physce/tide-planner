package com.tide.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.SettingsRepository
import com.tide.parser.RepeatCalculator
import com.tide.parser.RepeatFrequency
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var itemRepository: ItemRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getBooleanExtra(ReminderNotifier.EXTRA_IS_TEST, false)) {
            ReminderNotifier.showTestReminder(context)
            return
        }

        val itemId = intent.getLongExtra(ReminderNotifier.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val item = itemRepository.getById(itemId)
                if (item != null && !item.completed && item.deletedAt == null) {
                    val settings = settingsRepository.settings.first()
                    ReminderNotifier.showReminder(context, item, settings.soundEnabled)

                    // For repeating items, schedule the next occurrence alarm cleanly
                    if (item.repeatRule != null && item.repeatRule.frequency != RepeatFrequency.NONE && item.dueDate != null) {
                        val nextDate = RepeatCalculator.nextOccurrenceDate(
                            currentDate = item.dueDate,
                            rule = item.repeatRule,
                            anchorDayOfMonth = item.anchorDayOfMonth ?: item.dueDate.dayOfMonth,
                        )
                        if (nextDate != null) {
                            reminderScheduler.schedule(item.copy(dueDate = nextDate), settings.defaultReminderTime)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
