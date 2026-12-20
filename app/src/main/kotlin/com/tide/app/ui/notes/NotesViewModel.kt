package com.tide.app.ui.notes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.model.TideSettings
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.NoteRepository
import com.tide.app.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class NotesUiState(
    val notes: List<TideNote> = emptyList(),
    val query: String = "",
    val settings: TideSettings = TideSettings(),
)

@OptIn(FlowPreview::class)
@HiltViewModel
class NotesViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
    private val itemRepository: ItemRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")

    private val filteredNotes = queryFlow
        .debounce(120)
        .flatMapLatest { q -> noteRepository.search(q) }

    val uiState: StateFlow<NotesUiState> = combine(
        filteredNotes,
        queryFlow,
        settingsRepository.settings,
    ) { notes, query, settings ->
        NotesUiState(notes = notes, query = query, settings = settings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState(),
    )

    fun updateQuery(q: String) {
        queryFlow.value = q
    }

    fun togglePin(note: TideNote) {
        viewModelScope.launch { noteRepository.setPinned(note.id, !note.pinned) }
    }

    fun createNote(title: String = "", linkedDate: LocalDate? = null, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = noteRepository.saveNote(TideNote(title = title, linkedDate = linkedDate))
            onCreated(id)
        }
    }

    fun saveItem(item: TideItem) {
        viewModelScope.launch { itemRepository.saveItem(item) }
    }

    fun saveNote(note: TideNote) {
        viewModelScope.launch { noteRepository.saveNote(note) }
    }

    fun deleteNote(note: TideNote, onDeleted: (Long) -> Unit) {
        viewModelScope.launch {
            noteRepository.softDelete(note.id)
            onDeleted(note.id)
        }
    }

    fun restoreNote(id: Long) {
        viewModelScope.launch { noteRepository.restoreFromDelete(id) }
    }
}

data class NoteEditorUiState(
    val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val pinned: Boolean = false,
    val linkedDate: LocalDate? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val loaded: Boolean = false,
    val saving: Boolean = false,
)

@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val noteId: Long = savedStateHandle.get<Long>("noteId") ?: 0L

    private val _state = MutableStateFlow(NoteEditorUiState(id = noteId))
    val state: StateFlow<NoteEditorUiState> = _state.asStateFlow()

    private var saveJob: Job? = null

    init {
        val draftTitle = savedStateHandle.get<String>("draft_title")
        val draftBody = savedStateHandle.get<String>("draft_body")
        viewModelScope.launch {
            val existing = if (noteId > 0L) noteRepository.getById(noteId) else null
            _state.value = if (existing != null) {
                NoteEditorUiState(
                    id = existing.id,
                    title = draftTitle ?: existing.title,
                    body = draftBody ?: existing.body,
                    pinned = existing.pinned,
                    linkedDate = existing.linkedDate,
                    createdAt = existing.createdAt,
                    updatedAt = existing.updatedAt,
                    loaded = true,
                )
            } else {
                NoteEditorUiState(
                    id = 0L,
                    title = draftTitle ?: "",
                    body = draftBody ?: "",
                    loaded = true,
                )
            }
        }
    }

    fun updateTitle(title: String) {
        savedStateHandle["draft_title"] = title
        _state.value = _state.value.copy(title = title)
        scheduleAutosave()
    }

    fun updateBody(body: String) {
        savedStateHandle["draft_body"] = body
        _state.value = _state.value.copy(body = body)
        scheduleAutosave()
    }

    fun togglePin() {
        val next = !_state.value.pinned
        _state.value = _state.value.copy(pinned = next)
        scheduleAutosave(immediate = true)
    }

    fun setLinkedDate(date: LocalDate?) {
        _state.value = _state.value.copy(linkedDate = date)
        scheduleAutosave(immediate = true)
    }

    fun flushAndDelete(onDeleted: (Long) -> Unit) {
        saveJob?.cancel()
        val id = _state.value.id
        if (id <= 0L) {
            onDeleted(0L)
            return
        }
        viewModelScope.launch {
            noteRepository.softDelete(id)
            onDeleted(id)
        }
    }

    private fun scheduleAutosave(immediate: Boolean = false) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            if (!immediate) delay(350L)
            val current = _state.value
            if (current.id == 0L && current.title.isBlank() && current.body.isBlank()) return@launch
            _state.value = current.copy(saving = true)
            val savedId = noteRepository.saveNote(
                TideNote(
                    id = current.id,
                    title = current.title,
                    body = current.body,
                    pinned = current.pinned,
                    linkedDate = current.linkedDate,
                    createdAt = current.createdAt,
                )
            )
            _state.value = _state.value.copy(
                id = savedId,
                saving = false,
                updatedAt = System.currentTimeMillis(),
            )
            savedStateHandle.remove<String>("draft_title")
            savedStateHandle.remove<String>("draft_body")
        }
    }
}
