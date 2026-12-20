package com.tide.app.core.model

import com.tide.app.core.designsystem.ThemeMode
import com.tide.parser.DraftKind
import com.tide.parser.Priority
import com.tide.parser.ReminderOffset
import com.tide.parser.RepeatRule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class ItemType {
    TASK,
    EVENT,
    REMINDER;

    companion object {
        fun fromDraftKind(kind: DraftKind): ItemType = when (kind) {
            DraftKind.TASK -> TASK
            DraftKind.EVENT -> EVENT
            DraftKind.REMINDER -> REMINDER
            DraftKind.NOTE -> TASK
        }

        fun fromRaw(raw: String): ItemType =
            runCatching { valueOf(raw.uppercase()) }.getOrDefault(TASK)
    }
}

data class TaskList(
    val id: Long = 0,
    val name: String,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val MAX_LISTS = 12
    }
}

data class TideItem(
    val id: Long = 0,
    val type: ItemType = ItemType.TASK,
    val title: String,
    val notes: String = "",
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val isAllDay: Boolean = true,
    val zoneId: String = ZoneId.systemDefault().id,
    val priority: Priority = Priority.NONE,
    val repeatRule: RepeatRule? = null,
    val reminderOffset: ReminderOffset = ReminderOffset.NONE,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val deletedAt: Long? = null,
    val anchorDayOfMonth: Int? = null,
    val listId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class TideNote(
    val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val pinned: Boolean = false,
    val linkedDate: LocalDate? = null,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

enum class TimeFormatPref {
    SYSTEM,
    H12,
    H24,
}

data class TideSettings(
    val displayName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val wakeStartMinutes: Int = 6 * 60,
    val wakeEndMinutes: Int = 23 * 60,
    val weekStartDay: DayOfWeek? = null,
    val defaultReminderMinutes: Int = 9 * 60,
    val timeFormat: TimeFormatPref = TimeFormatPref.SYSTEM,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val syncEnabled: Boolean = false,
    // Soft Pixel presentation-only preferences (no DB schema impact)
    val paletteId: String = "periwinkle",
    val readableFont: Boolean = false,
    val showPip: Boolean = true,
    val chipSoundEnabled: Boolean = false,
) {
    val wakeStartTime: LocalTime get() = LocalTime.of(wakeStartMinutes / 60, wakeStartMinutes % 60)
    val wakeEndTime: LocalTime get() = LocalTime.of(wakeEndMinutes / 60, wakeEndMinutes % 60)
    val defaultReminderTime: LocalTime get() = LocalTime.of(defaultReminderMinutes / 60, defaultReminderMinutes % 60)
}

sealed interface SyncState {
    data object Disabled : SyncState
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Error(val message: String) : SyncState
}
