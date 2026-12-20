package com.tide.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tide.app.core.model.ItemType
import com.tide.app.core.model.TideItem
import com.tide.parser.Priority
import com.tide.parser.ReminderOffset
import com.tide.parser.RepeatRule
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Entity(
    tableName = "items",
    indices = [
        Index(value = ["dueDate", "completed", "deletedAt"]),
        Index(value = ["deletedAt"]),
        Index(value = ["listId", "completed", "deletedAt"]),
    ],
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String = ItemType.TASK.name,
    val title: String,
    val notes: String = "",
    val dueDate: String? = null,
    val dueTime: String? = null,
    val isAllDay: Boolean = true,
    val zoneId: String = ZoneId.systemDefault().id,
    val priority: Int = 0,
    val repeatRule: String? = null,
    val reminderOffset: String = ReminderOffset.NONE.name,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val deletedAt: Long? = null,
    val anchorDayOfMonth: Int? = null,
    val listId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(): TideItem = TideItem(
        id = id,
        type = ItemType.fromRaw(type),
        title = title,
        notes = notes,
        dueDate = dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        dueTime = dueTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
        isAllDay = isAllDay,
        zoneId = zoneId.ifBlank { ZoneId.systemDefault().id },
        priority = Priority.entries.firstOrNull { it.level == priority } ?: Priority.NONE,
        repeatRule = RepeatRule.deserialize(repeatRule),
        reminderOffset = runCatching { ReminderOffset.valueOf(reminderOffset) }.getOrDefault(ReminderOffset.NONE),
        completed = completed,
        completedAt = completedAt,
        deletedAt = deletedAt,
        anchorDayOfMonth = anchorDayOfMonth,
        listId = listId,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(item: TideItem): ItemEntity = ItemEntity(
            id = item.id,
            type = item.type.name,
            title = item.title,
            notes = item.notes,
            dueDate = item.dueDate?.toString(),
            dueTime = item.dueTime?.toString(),
            isAllDay = item.isAllDay,
            zoneId = item.zoneId,
            priority = item.priority.level,
            repeatRule = item.repeatRule?.serialize()?.takeIf { it.isNotBlank() },
            reminderOffset = item.reminderOffset.name,
            completed = item.completed,
            completedAt = item.completedAt,
            deletedAt = item.deletedAt,
            anchorDayOfMonth = item.anchorDayOfMonth ?: item.dueDate?.dayOfMonth,
            listId = item.listId,
            createdAt = item.createdAt,
            updatedAt = item.updatedAt,
        )
    }
}
