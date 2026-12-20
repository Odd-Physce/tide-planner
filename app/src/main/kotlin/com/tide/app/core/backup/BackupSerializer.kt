package com.tide.app.core.backup

import com.google.gson.GsonBuilder
import com.tide.app.core.model.ItemType
import com.tide.app.core.model.TaskList
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.parser.Priority
import com.tide.parser.ReminderOffset
import com.tide.parser.RepeatRule
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class BackupPayload(
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val items: List<BackupItem> = emptyList(),
    val notes: List<BackupNote> = emptyList(),
    val lists: List<BackupList>? = null,
) {
    companion object {
        const val CURRENT_VERSION = 2
    }
}

data class BackupList(
    val id: Long = 0,
    val name: String = "",
    val position: Int = 0,
    val createdAt: Long = 0,
)

data class BackupItem(
    val id: Long = 0,
    val type: String = "TASK",
    val title: String = "",
    val notes: String = "",
    val dueDate: String? = null,
    val dueTime: String? = null,
    val isAllDay: Boolean = true,
    val zoneId: String = ZoneId.systemDefault().id,
    val priority: String = "NONE",
    val repeatRule: String? = null,
    val reminderOffset: String = "NONE",
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val anchorDayOfMonth: Int? = null,
    val listId: Long? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

data class BackupNote(
    val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val pinned: Boolean = false,
    val linkedDate: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

data class ImportedBackup(
    val items: List<TideItem>,
    val notes: List<TideNote>,
    val lists: List<TaskList>,
)

object BackupSerializer {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun exportToJson(
        items: List<TideItem>,
        notes: List<TideNote>,
        lists: List<TaskList> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        val payload = BackupPayload(
            version = BackupPayload.CURRENT_VERSION,
            exportedAt = nowMillis,
            items = items.filter { it.deletedAt == null }.map { item ->
                BackupItem(
                    id = item.id,
                    type = item.type.name,
                    title = item.title,
                    notes = item.notes,
                    dueDate = item.dueDate?.toString(),
                    dueTime = item.dueTime?.toString(),
                    isAllDay = item.isAllDay,
                    zoneId = item.zoneId,
                    priority = item.priority.name,
                    repeatRule = item.repeatRule?.serialize()?.takeIf { it.isNotBlank() },
                    reminderOffset = item.reminderOffset.name,
                    completed = item.completed,
                    completedAt = item.completedAt,
                    anchorDayOfMonth = item.anchorDayOfMonth,
                    listId = item.listId,
                    createdAt = item.createdAt,
                    updatedAt = item.updatedAt,
                )
            },
            notes = notes.filter { it.deletedAt == null }.map { note ->
                BackupNote(
                    id = note.id,
                    title = note.title,
                    body = note.body,
                    pinned = note.pinned,
                    linkedDate = note.linkedDate?.toString(),
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt,
                )
            },
            lists = lists.map { list ->
                BackupList(
                    id = list.id,
                    name = list.name,
                    position = list.position,
                    createdAt = list.createdAt,
                )
            },
        )
        return gson.toJson(payload)
    }

    fun importFromJson(json: String): Result<Pair<List<TideItem>, List<TideNote>>> =
        importFullFromJson(json).map { it.items to it.notes }

    fun importFullFromJson(json: String): Result<ImportedBackup> = runCatching {
        val payload = gson.fromJson(json, BackupPayload::class.java)
            ?: throw IllegalArgumentException("Empty or invalid backup file")
        val items = payload.items.mapNotNull { bi ->
            if (bi.title.isBlank()) return@mapNotNull null
            TideItem(
                id = 0,
                type = ItemType.fromRaw(bi.type),
                title = bi.title,
                notes = bi.notes,
                dueDate = bi.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                dueTime = bi.dueTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
                isAllDay = bi.isAllDay,
                zoneId = bi.zoneId.ifBlank { ZoneId.systemDefault().id },
                priority = runCatching { Priority.valueOf(bi.priority) }.getOrDefault(Priority.NONE),
                repeatRule = RepeatRule.deserialize(bi.repeatRule),
                reminderOffset = runCatching { ReminderOffset.valueOf(bi.reminderOffset) }.getOrDefault(ReminderOffset.NONE),
                completed = bi.completed,
                completedAt = bi.completedAt,
                deletedAt = null,
                anchorDayOfMonth = bi.anchorDayOfMonth,
                listId = bi.listId,
                createdAt = bi.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
                updatedAt = bi.updatedAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
            )
        }
        val notes = payload.notes.mapNotNull { bn ->
            if (bn.title.isBlank() && bn.body.isBlank()) return@mapNotNull null
            TideNote(
                id = 0,
                title = bn.title,
                body = bn.body,
                pinned = bn.pinned,
                linkedDate = bn.linkedDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                deletedAt = null,
                createdAt = bn.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
                updatedAt = bn.updatedAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
            )
        }
        val lists = (payload.lists ?: emptyList()).mapNotNull { bl ->
            if (bl.name.isBlank()) return@mapNotNull null
            TaskList(
                id = bl.id,
                name = bl.name,
                position = bl.position,
                createdAt = bl.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
            )
        }
        ImportedBackup(items = items, notes = notes, lists = lists)
    }
}
