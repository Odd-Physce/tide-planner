package com.tide.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.app.core.model.TaskList
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.model.TideSettings
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.NoteRepository
import com.tide.app.data.repository.SettingsRepository
import com.tide.app.data.repository.TaskListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class TasksHomeUiState(
    val today: LocalDate = LocalDate.now(),
    val lists: List<TaskList> = emptyList(),
    val openCountsByListId: Map<Long, Int> = emptyMap(),
    val inboxOpenCount: Int = 0,
    val completedCount: Int = 0,
    val allItems: List<TideItem> = emptyList(),
    val settings: TideSettings = TideSettings(),
) {
    val canCreateList: Boolean get() = lists.size < TaskList.MAX_LISTS
}

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val itemRepository: ItemRepository,
    private val taskListRepository: TaskListRepository,
    private val noteRepository: NoteRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val today = LocalDate.now(clock)

    val uiState: StateFlow<TasksHomeUiState> = combine(
        itemRepository.observeAllActive(),
        taskListRepository.observeAll(),
        settingsRepository.settings,
    ) { items, lists, settings ->
        val openItems = items.filter { !it.completed }
        val openCounts = lists.associate { list ->
            list.id to openItems.count { it.listId == list.id }
        }
        val inboxCount = openItems.count { it.listId == null }
        val completedCount = items.count { it.completed }
        TasksHomeUiState(
            today = today,
            lists = lists,
            openCountsByListId = openCounts,
            inboxOpenCount = inboxCount,
            completedCount = completedCount,
            allItems = items,
            settings = settings,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksHomeUiState(today = today),
    )

    fun createList(name: String, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            taskListRepository.createList(name)
                .onFailure { onError(it.message ?: "Could not create list") }
        }
    }

    fun renameList(id: Long, newName: String) {
        viewModelScope.launch { taskListRepository.renameList(id, newName) }
    }

    fun deleteList(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            taskListRepository.deleteList(id)
            onDone()
        }
    }

    fun toggleComplete(item: TideItem) {
        viewModelScope.launch { itemRepository.toggleComplete(item) }
    }

    fun saveItem(item: TideItem) {
        viewModelScope.launch { itemRepository.saveItem(item) }
    }

    fun saveNote(note: TideNote) {
        viewModelScope.launch { noteRepository.saveNote(note) }
    }

    fun deleteItem(item: TideItem, onDeleted: (Long) -> Unit) {
        viewModelScope.launch {
            itemRepository.softDelete(item.id)
            onDeleted(item.id)
        }
    }

    fun restoreDeleted(id: Long) {
        viewModelScope.launch { itemRepository.restoreFromDelete(id) }
    }

    fun clearCompletedInList(listId: Long?, onCleared: (List<Long>) -> Unit) {
        viewModelScope.launch {
            val ids = itemRepository.clearCompletedInList(listId)
            if (ids.isNotEmpty()) onCleared(ids)
        }
    }

    fun clearAllCompleted(onCleared: (List<Long>) -> Unit) {
        viewModelScope.launch {
            val ids = itemRepository.clearCompleted()
            if (ids.isNotEmpty()) onCleared(ids)
        }
    }

    fun restoreDeletedBatch(ids: List<Long>) {
        viewModelScope.launch { itemRepository.restoreItems(ids) }
    }
}
