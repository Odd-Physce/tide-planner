package com.tide.app.ui.week

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.app.core.model.TaskList
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.model.TideSettings
import com.tide.app.core.time.DateTimeFormatters
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.NoteRepository
import com.tide.app.data.repository.SettingsRepository
import com.tide.app.data.repository.TaskListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

data class WeekUiState(
    val today: LocalDate = LocalDate.now(),
    val currentWeekStart: LocalDate = LocalDate.now(),
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
    val expandedDate: LocalDate? = LocalDate.now(), // Only one day expanded by default (Today/selected)
    val allItems: List<TideItem> = emptyList(),
    val lists: List<TaskList> = emptyList(),
    val notes: List<TideNote> = emptyList(),
    val settings: TideSettings = TideSettings(),
) {
    val listNamesById: Map<Long, String>
        get() = lists.associate { it.id to it.name }

    fun itemsForDate(date: LocalDate): List<TideItem> =
        allItems
            .filter { it.dueDate == date }
            .sortedWith(compareBy({ it.completed }, { it.isAllDay }, { it.dueTime }, { -it.priority.level }))

    fun notesForDate(date: LocalDate): List<TideNote> =
        notes.filter { it.linkedDate == date }

    fun weekNumberFor(weekStart: LocalDate): Int =
        DateTimeFormatters.weekNumber(weekStart.plusDays(3), weekStartDay)
}

@HiltViewModel
class WeekViewModel @Inject constructor(
    private val itemRepository: ItemRepository,
    private val taskListRepository: TaskListRepository,
    private val noteRepository: NoteRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val today = LocalDate.now(clock)
    private val expandedDate = MutableStateFlow<LocalDate?>(today)

    val uiState: StateFlow<WeekUiState> = combine(
        itemRepository.observeAllActive(),
        taskListRepository.observeAll(),
        noteRepository.observeAll(),
        settingsRepository.settings,
        expandedDate,
    ) { items, lists, notes, settings, expanded ->
        val weekStartDay = DateTimeFormatters.effectiveWeekStart(settings.weekStartDay)
        val weekStart = DateTimeFormatters.startOfWeek(today, weekStartDay)
        WeekUiState(
            today = today,
            currentWeekStart = weekStart,
            weekStartDay = weekStartDay,
            expandedDate = expanded,
            allItems = items,
            lists = lists,
            notes = notes,
            settings = settings,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WeekUiState(
            today = today,
            currentWeekStart = DateTimeFormatters.startOfWeek(today, DayOfWeek.MONDAY),
            expandedDate = today,
        ),
    )

    fun toggleDay(date: LocalDate) {
        expandedDate.value = if (expandedDate.value == date) null else date
    }

    fun selectAndExpand(date: LocalDate) {
        expandedDate.value = date
    }

    fun toggleComplete(item: TideItem) {
        viewModelScope.launch { itemRepository.toggleComplete(item) }
    }

    fun saveItem(item: TideItem) {
        viewModelScope.launch { itemRepository.saveItem(item) }
    }

    fun saveItemsWithIds(items: List<TideItem>, onSaved: (List<Long>) -> Unit) {
        viewModelScope.launch {
            val ids = items.map { itemRepository.saveItem(it) }
            onSaved(ids)
        }
    }

    fun softDeleteIds(ids: List<Long>) {
        viewModelScope.launch {
            ids.forEach { itemRepository.softDelete(it) }
        }
    }

    fun saveNote(note: TideNote) {
        viewModelScope.launch { noteRepository.saveNote(note) }
    }

    fun rescheduleItem(itemId: Long, targetDate: LocalDate) {
        viewModelScope.launch { itemRepository.rescheduleItem(itemId, targetDate) }
    }

    fun deleteItem(item: TideItem, onDeleted: (Long) -> Unit) {
        viewModelScope.launch {
            itemRepository.softDelete(item.id)
            onDeleted(item.id)
        }
    }

    fun restoreItem(id: Long) {
        viewModelScope.launch { itemRepository.restoreFromDelete(id) }
    }
}
