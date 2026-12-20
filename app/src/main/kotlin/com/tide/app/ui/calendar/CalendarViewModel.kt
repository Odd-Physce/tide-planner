package com.tide.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.model.TideSettings
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.NoteRepository
import com.tide.app.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class CalendarViewMode {
    OVERVIEW,
    MONTH,
    WEEK_GRID,
    DAY_GRID,
}

data class CalendarUiState(
    val mode: CalendarViewMode = CalendarViewMode.OVERVIEW,
    val today: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val displayedMonth: YearMonth = YearMonth.now(),
    val allItems: List<TideItem> = emptyList(),
    val allNotes: List<TideNote> = emptyList(),
    val settings: TideSettings = TideSettings(),
) {
    val itemsByDate: Map<LocalDate, List<TideItem>>
        get() = allItems.filter { it.dueDate != null }.groupBy { it.dueDate!! }

    val notesByDate: Map<LocalDate, List<TideNote>>
        get() = allNotes.filter { it.linkedDate != null }.groupBy { it.linkedDate!! }

    fun openCountFor(date: LocalDate): Int =
        (itemsByDate[date]?.count { !it.completed } ?: 0) + (notesByDate[date]?.size ?: 0)

    fun hasItemOn(date: LocalDate): Boolean = openCountFor(date) > 0
}

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val itemRepository: ItemRepository,
    private val noteRepository: NoteRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val today = LocalDate.now(clock)
    private val mode = MutableStateFlow(CalendarViewMode.OVERVIEW)
    private val selectedDate = MutableStateFlow(today)
    private val displayedMonth = MutableStateFlow(YearMonth.from(today))

    val uiState: StateFlow<CalendarUiState> = combine(
        mode,
        selectedDate,
        displayedMonth,
        itemRepository.observeAllActive(),
        noteRepository.observeAll(),
        settingsRepository.settings,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CalendarUiState(
            mode = values[0] as CalendarViewMode,
            today = today,
            selectedDate = values[1] as LocalDate,
            displayedMonth = values[2] as YearMonth,
            allItems = values[3] as List<TideItem>,
            allNotes = values[4] as List<TideNote>,
            settings = values[5] as TideSettings,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState(
            today = today,
            selectedDate = today,
            displayedMonth = YearMonth.from(today),
        ),
    )

    fun setMode(newMode: CalendarViewMode) {
        mode.value = newMode
    }

    fun stepMonth(delta: Long) {
        val next = displayedMonth.value.plusMonths(delta)
        displayedMonth.value = next
        selectedDate.value = next.atDay(1)
    }

    fun jumpToToday() {
        selectedDate.value = today
        displayedMonth.value = YearMonth.from(today)
    }

    fun saveItem(item: TideItem) {
        viewModelScope.launch { itemRepository.saveItem(item) }
    }
}
