package com.tide.app.data.repository

import androidx.room.withTransaction
import com.tide.app.core.model.SyncState
import com.tide.app.core.model.TaskList
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.model.TideSettings
import com.tide.app.data.datastore.TideSettingsDataStore
import com.tide.app.data.local.TideDatabase
import com.tide.app.data.local.entity.ItemEntity
import com.tide.app.data.local.entity.NoteEntity
import com.tide.app.data.local.entity.TaskListEntity
import com.tide.app.reminders.ReminderScheduler
import com.tide.app.widget.TideWidgetUpdater
import com.tide.parser.RepeatCalculator
import com.tide.parser.RepeatFrequency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface TaskListRepository {
    fun observeAll(): Flow<List<TaskList>>
    suspend fun getAllSnapshot(): List<TaskList>
    suspend fun getById(id: Long): TaskList?
    suspend fun createList(name: String): Result<Long>
    suspend fun renameList(id: Long, newName: String)
    suspend fun deleteList(id: Long)
}

@Singleton
class TaskListRepositoryImpl @Inject constructor(
    private val db: TideDatabase,
    private val widgetUpdater: TideWidgetUpdater,
) : TaskListRepository {
    private val listDao = db.taskListDao()
    private val itemDao = db.itemDao()

    override fun observeAll(): Flow<List<TaskList>> =
        listDao.observeAll().map { rows -> rows.map { it.toDomain() } }.distinctUntilChanged()

    override suspend fun getAllSnapshot(): List<TaskList> =
        listDao.getAllSnapshot().map { it.toDomain() }

    override suspend fun getById(id: Long): TaskList? = listDao.getById(id)?.toDomain()

    override suspend fun createList(name: String): Result<Long> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("List name cannot be empty."))
        val count = listDao.count()
        if (count >= TaskList.MAX_LISTS) {
            return Result.failure(IllegalStateException("Maximum of ${TaskList.MAX_LISTS} lists reached."))
        }
        val id = listDao.insert(
            TaskListEntity(
                name = trimmed,
                position = count,
                createdAt = System.currentTimeMillis(),
            )
        )
        widgetUpdater.requestUpdate()
        return Result.success(id)
    }

    override suspend fun renameList(id: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        listDao.rename(id, trimmed)
        widgetUpdater.requestUpdate()
    }

    override suspend fun deleteList(id: Long) {
        db.withTransaction {
            itemDao.detachItemsFromList(id, System.currentTimeMillis())
            listDao.deleteById(id)
        }
        widgetUpdater.requestUpdate()
    }
}

interface ItemRepository {
    fun observeAllActive(): Flow<List<TideItem>>
    fun observeUpcoming(): Flow<List<TideItem>>
    fun observeCompleted(): Flow<List<TideItem>>
    fun observeByDate(date: LocalDate): Flow<List<TideItem>>
    fun observeBetweenDates(start: LocalDate, end: LocalDate): Flow<List<TideItem>>
    fun observeByList(listId: Long): Flow<List<TideItem>>
    fun observeInbox(): Flow<List<TideItem>>
    fun observeOverdue(today: LocalDate): Flow<List<TideItem>>
    fun search(query: String): Flow<List<TideItem>>
    suspend fun getById(id: Long): TideItem?
    suspend fun getAllActiveSnapshot(): List<TideItem>
    suspend fun getByDateSnapshot(date: LocalDate): List<TideItem>
    suspend fun getBetweenDatesSnapshot(start: LocalDate, end: LocalDate): List<TideItem>
    suspend fun saveItem(item: TideItem): Long
    suspend fun toggleComplete(item: TideItem): TideItem?
    suspend fun snoozeItem(id: Long, minutes: Int = 10)
    suspend fun rescheduleItem(id: Long, targetDate: LocalDate)
    suspend fun moveItemsToDate(ids: List<Long>, targetDate: LocalDate)
    suspend fun softDelete(id: Long)
    suspend fun restoreFromDelete(id: Long)
    suspend fun clearCompleted(): List<Long>
    suspend fun clearCompletedInList(listId: Long?): List<Long>
    suspend fun restoreItems(ids: List<Long>)
    suspend fun rescheduleAllReminders()
    suspend fun deleteAllDataHard()
    suspend fun importAll(items: List<TideItem>, notes: List<TideNote>, lists: List<TaskList> = emptyList())
}

@Singleton
class ItemRepositoryImpl @Inject constructor(
    private val db: TideDatabase,
    private val reminderScheduler: ReminderScheduler,
    private val settingsRepository: SettingsRepository,
    private val widgetUpdater: TideWidgetUpdater,
) : ItemRepository {

    private val itemDao = db.itemDao()
    private val noteDao = db.noteDao()
    private val listDao = db.taskListDao()

    override fun observeAllActive(): Flow<List<TideItem>> =
        itemDao.observeAllActive().map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeUpcoming(): Flow<List<TideItem>> =
        itemDao.observeUpcoming().map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeCompleted(): Flow<List<TideItem>> =
        itemDao.observeCompleted().map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeByDate(date: LocalDate): Flow<List<TideItem>> =
        itemDao.observeByDate(date.toString()).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeBetweenDates(start: LocalDate, end: LocalDate): Flow<List<TideItem>> =
        itemDao.observeBetweenDates(start.toString(), end.toString()).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeByList(listId: Long): Flow<List<TideItem>> =
        itemDao.observeByList(listId).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeInbox(): Flow<List<TideItem>> =
        itemDao.observeInbox().map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeOverdue(today: LocalDate): Flow<List<TideItem>> =
        itemDao.observeOverdue(today.toString()).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun search(query: String): Flow<List<TideItem>> =
        if (query.isBlank()) observeAllActive()
        else itemDao.search(query.trim()).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override suspend fun getById(id: Long): TideItem? = itemDao.getById(id)?.toDomain()

    override suspend fun getAllActiveSnapshot(): List<TideItem> =
        itemDao.getAllActiveSnapshot().map { it.toDomain() }

    override suspend fun getByDateSnapshot(date: LocalDate): List<TideItem> =
        itemDao.getByDateSnapshot(date.toString()).map { it.toDomain() }

    override suspend fun getBetweenDatesSnapshot(start: LocalDate, end: LocalDate): List<TideItem> =
        itemDao.getBetweenDatesSnapshot(start.toString(), end.toString()).map { it.toDomain() }

    override suspend fun saveItem(item: TideItem): Long {
        val now = System.currentTimeMillis()
        val toSave = item.copy(
            anchorDayOfMonth = item.anchorDayOfMonth ?: item.dueDate?.dayOfMonth,
            createdAt = if (item.id == 0L) now else item.createdAt,
            updatedAt = now,
        )
        val savedId = db.withTransaction {
            itemDao.insert(ItemEntity.fromDomain(toSave))
        }
        val persisted = toSave.copy(id = savedId)
        val settings = settingsRepository.settings.first()
        if (persisted.completed || persisted.deletedAt != null) {
            reminderScheduler.cancel(savedId)
        } else {
            reminderScheduler.schedule(persisted, settings.defaultReminderTime)
        }
        widgetUpdater.requestUpdate()
        return savedId
    }

    override suspend fun toggleComplete(item: TideItem): TideItem? {
        val now = System.currentTimeMillis()
        val markComplete = !item.completed
        var spawnedNext: TideItem? = null

        db.withTransaction {
            val updated = item.copy(
                completed = markComplete,
                completedAt = if (markComplete) now else null,
                updatedAt = now,
            )
            itemDao.update(ItemEntity.fromDomain(updated))

            if (markComplete && item.repeatRule != null && item.repeatRule.frequency != RepeatFrequency.NONE && item.dueDate != null) {
                val anchor = item.anchorDayOfMonth ?: item.dueDate.dayOfMonth
                val nextDate = RepeatCalculator.nextOccurrenceDate(
                    currentDate = item.dueDate,
                    rule = item.repeatRule,
                    anchorDayOfMonth = anchor,
                )
                if (nextDate != null) {
                    val nextEntity = ItemEntity.fromDomain(
                        item.copy(
                            id = 0,
                            dueDate = nextDate,
                            completed = false,
                            completedAt = null,
                            deletedAt = null,
                            anchorDayOfMonth = anchor,
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                    val nextId = itemDao.insert(nextEntity)
                    spawnedNext = nextEntity.copy(id = nextId).toDomain()
                }
            }
        }

        val settings = settingsRepository.settings.first()
        if (markComplete) {
            reminderScheduler.cancel(item.id)
            spawnedNext?.let { reminderScheduler.schedule(it, settings.defaultReminderTime) }
        } else {
            reminderScheduler.schedule(item.copy(completed = false), settings.defaultReminderTime)
        }
        widgetUpdater.requestUpdate()
        return spawnedNext
    }

    override suspend fun snoozeItem(id: Long, minutes: Int) {
        val item = itemDao.getById(id)?.toDomain() ?: return
        if (item.completed || item.deletedAt != null) return
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        reminderScheduler.scheduleAt(id, triggerAt)
    }

    override suspend fun rescheduleItem(id: Long, targetDate: LocalDate) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            itemDao.rescheduleItem(id, targetDate.toString(), now)
        }
        val settings = settingsRepository.settings.first()
        itemDao.getById(id)?.toDomain()?.let {
            if (!it.completed) reminderScheduler.schedule(it, settings.defaultReminderTime)
        }
        widgetUpdater.requestUpdate()
    }

    override suspend fun moveItemsToDate(ids: List<Long>, targetDate: LocalDate) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        db.withTransaction {
            itemDao.moveItemsToDate(ids, targetDate.toString(), now)
        }
        val settings = settingsRepository.settings.first()
        ids.forEach { id ->
            itemDao.getById(id)?.toDomain()?.let {
                reminderScheduler.schedule(it, settings.defaultReminderTime)
            }
        }
        widgetUpdater.requestUpdate()
    }

    override suspend fun softDelete(id: Long) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            itemDao.softDelete(id, now)
        }
        reminderScheduler.cancel(id)
        widgetUpdater.requestUpdate()
    }

    override suspend fun restoreFromDelete(id: Long) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            itemDao.restoreFromDelete(id, now)
        }
        val settings = settingsRepository.settings.first()
        itemDao.getById(id)?.toDomain()?.let {
            if (!it.completed) reminderScheduler.schedule(it, settings.defaultReminderTime)
        }
        widgetUpdater.requestUpdate()
    }

    override suspend fun clearCompleted(): List<Long> {
        val completedIds = itemDao.observeCompleted().first().map { it.id }
        val now = System.currentTimeMillis()
        db.withTransaction {
            itemDao.softDeleteAllCompleted(now)
        }
        completedIds.forEach { reminderScheduler.cancel(it) }
        widgetUpdater.requestUpdate()
        return completedIds
    }

    override suspend fun clearCompletedInList(listId: Long?): List<Long> {
        val ids = if (listId == null) {
            itemDao.observeInbox().first().filter { it.completed }.map { it.id }
        } else {
            itemDao.observeByList(listId).first().filter { it.completed }.map { it.id }
        }
        val now = System.currentTimeMillis()
        db.withTransaction {
            if (listId == null) itemDao.softDeleteCompletedInInbox(now)
            else itemDao.softDeleteCompletedInList(listId, now)
        }
        ids.forEach { reminderScheduler.cancel(it) }
        widgetUpdater.requestUpdate()
        return ids
    }

    override suspend fun restoreItems(ids: List<Long>) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            ids.forEach { itemDao.restoreFromDelete(it, now) }
        }
        widgetUpdater.requestUpdate()
    }

    override suspend fun rescheduleAllReminders() {
        val settings = settingsRepository.settings.first()
        val items = itemDao.getAllScheduledForAlarms().map { it.toDomain() }
        items.forEach { reminderScheduler.schedule(it, settings.defaultReminderTime) }
    }

    override suspend fun deleteAllDataHard() {
        val activeIds = itemDao.getAllActiveSnapshot().map { it.id }
        activeIds.forEach { reminderScheduler.cancel(it) }
        db.withTransaction {
            itemDao.deleteAllHard()
            noteDao.deleteAllHard()
            listDao.deleteAllHard()
            listDao.insert(TaskListEntity(name = "Personal", position = 0, createdAt = System.currentTimeMillis()))
        }
        widgetUpdater.requestUpdate()
    }

    override suspend fun importAll(
        items: List<TideItem>,
        notes: List<TideNote>,
        lists: List<TaskList>,
    ) {
        val insertedItemIds = db.withTransaction {
            val idMap = mutableMapOf<Long, Long>()
            if (lists.isNotEmpty()) {
                val existing = listDao.getAllSnapshot()
                var nextPos = existing.size
                lists.take(TaskList.MAX_LISTS).forEach { imported ->
                    val match = existing.firstOrNull { it.name.equals(imported.name, ignoreCase = true) }
                    if (match != null) {
                        idMap[imported.id] = match.id
                    } else if (nextPos < TaskList.MAX_LISTS) {
                        val newId = listDao.insert(
                            TaskListEntity(
                                name = imported.name,
                                position = nextPos++,
                                createdAt = imported.createdAt,
                            )
                        )
                        idMap[imported.id] = newId
                    }
                }
            }
            val remappedItems = items.map { item ->
                val mappedListId = item.listId?.let { idMap[it] }
                ItemEntity.fromDomain(item.copy(id = 0, listId = mappedListId))
            }
            val ids = itemDao.insertAll(remappedItems)
            noteDao.insertAll(notes.map { NoteEntity.fromDomain(it.copy(id = 0)) })
            ids
        }
        val settings = settingsRepository.settings.first()
        insertedItemIds.forEach { id ->
            itemDao.getById(id)?.toDomain()?.let {
                if (!it.completed) reminderScheduler.schedule(it, settings.defaultReminderTime)
            }
        }
        widgetUpdater.requestUpdate()
    }
}

interface NoteRepository {
    fun observeAll(): Flow<List<TideNote>>
    fun search(query: String): Flow<List<TideNote>>
    fun observeByLinkedDate(date: LocalDate): Flow<List<TideNote>>
    suspend fun getById(id: Long): TideNote?
    suspend fun getAllSnapshot(): List<TideNote>
    suspend fun saveNote(note: TideNote): Long
    suspend fun setPinned(id: Long, pinned: Boolean)
    suspend fun softDelete(id: Long)
    suspend fun restoreFromDelete(id: Long)
}

@Singleton
class NoteRepositoryImpl @Inject constructor(
    private val db: TideDatabase,
) : NoteRepository {
    private val noteDao = db.noteDao()

    override fun observeAll(): Flow<List<TideNote>> =
        noteDao.observeAll().map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun search(query: String): Flow<List<TideNote>> =
        if (query.isBlank()) observeAll()
        else noteDao.search(query.trim()).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeByLinkedDate(date: LocalDate): Flow<List<TideNote>> =
        noteDao.observeByLinkedDate(date.toString()).map { list -> list.map { it.toDomain() } }.distinctUntilChanged()

    override suspend fun getById(id: Long): TideNote? = noteDao.getById(id)?.toDomain()

    override suspend fun getAllSnapshot(): List<TideNote> =
        noteDao.getAllSnapshot().map { it.toDomain() }

    override suspend fun saveNote(note: TideNote): Long {
        val now = System.currentTimeMillis()
        val entity = NoteEntity.fromDomain(
            note.copy(
                createdAt = if (note.id == 0L) now else note.createdAt,
                updatedAt = now,
            )
        )
        return db.withTransaction {
            noteDao.insert(entity)
        }
    }

    override suspend fun setPinned(id: Long, pinned: Boolean) {
        noteDao.setPinned(id, pinned, System.currentTimeMillis())
    }

    override suspend fun softDelete(id: Long) {
        noteDao.softDelete(id, System.currentTimeMillis())
    }

    override suspend fun restoreFromDelete(id: Long) {
        noteDao.restoreFromDelete(id, System.currentTimeMillis())
    }
}

interface SettingsRepository {
    val settings: Flow<TideSettings>
    suspend fun updateDisplayName(name: String)
    suspend fun updateThemeMode(mode: com.tide.app.core.designsystem.ThemeMode)
    suspend fun updateWakeHours(startMinutes: Int, endMinutes: Int)
    suspend fun updateWeekStartDay(day: java.time.DayOfWeek?)
    suspend fun updateDefaultReminderMinutes(minutes: Int)
    suspend fun updateTimeFormat(format: com.tide.app.core.model.TimeFormatPref)
    suspend fun updateHapticsEnabled(enabled: Boolean)
    suspend fun updateSoundEnabled(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun updatePaletteId(id: String)
    suspend fun updateReadableFont(enabled: Boolean)
    suspend fun updateShowPip(enabled: Boolean)
    suspend fun updateChipSoundEnabled(enabled: Boolean)
    suspend fun clearAllPreferences()
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: TideSettingsDataStore,
) : SettingsRepository {
    override val settings: Flow<TideSettings> = dataStore.settings
    override suspend fun updateDisplayName(name: String) = dataStore.updateDisplayName(name)
    override suspend fun updateThemeMode(mode: com.tide.app.core.designsystem.ThemeMode) = dataStore.updateThemeMode(mode)
    override suspend fun updateWakeHours(startMinutes: Int, endMinutes: Int) = dataStore.updateWakeHours(startMinutes, endMinutes)
    override suspend fun updateWeekStartDay(day: java.time.DayOfWeek?) = dataStore.updateWeekStartDay(day)
    override suspend fun updateDefaultReminderMinutes(minutes: Int) = dataStore.updateDefaultReminderMinutes(minutes)
    override suspend fun updateTimeFormat(format: com.tide.app.core.model.TimeFormatPref) = dataStore.updateTimeFormat(format)
    override suspend fun updateHapticsEnabled(enabled: Boolean) = dataStore.updateHapticsEnabled(enabled)
    override suspend fun updateSoundEnabled(enabled: Boolean) = dataStore.updateSoundEnabled(enabled)
    override suspend fun setOnboardingCompleted(completed: Boolean) = dataStore.setOnboardingCompleted(completed)
    override suspend fun updatePaletteId(id: String) = dataStore.updatePaletteId(id)
    override suspend fun updateReadableFont(enabled: Boolean) = dataStore.updateReadableFont(enabled)
    override suspend fun updateShowPip(enabled: Boolean) = dataStore.updateShowPip(enabled)
    override suspend fun updateChipSoundEnabled(enabled: Boolean) = dataStore.updateChipSoundEnabled(enabled)
    override suspend fun clearAllPreferences() = dataStore.clearAllPreferences()
}

interface SyncRepository {
    val state: StateFlow<SyncState>
    val isAvailable: Boolean
    suspend fun syncNow(): Result<Unit>
}

@Singleton
class LocalOnlySyncRepository @Inject constructor() : SyncRepository {
    private val _state = MutableStateFlow<SyncState>(SyncState.Disabled)
    override val state: StateFlow<SyncState> = _state.asStateFlow()
    override val isAvailable: Boolean = false
    override suspend fun syncNow(): Result<Unit> = Result.success(Unit)
}
