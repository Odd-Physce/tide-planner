package com.tide.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.app.auth.AuthRepository
import com.tide.app.auth.AuthState
import com.tide.app.core.backup.BackupSerializer
import com.tide.app.core.designsystem.PixelPaletteId
import com.tide.app.core.designsystem.ThemeMode
import com.tide.app.core.model.TideSettings
import com.tide.app.core.model.TimeFormatPref
import com.tide.app.data.repository.ItemRepository
import com.tide.app.data.repository.NoteRepository
import com.tide.app.data.repository.SettingsRepository
import com.tide.app.data.repository.SyncRepository
import com.tide.app.data.repository.TaskListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val itemRepository: ItemRepository,
    private val noteRepository: NoteRepository,
    private val taskListRepository: TaskListRepository,
    private val authRepository: AuthRepository,
    val syncRepository: SyncRepository,
) : ViewModel() {

    val authState: StateFlow<AuthState> = authRepository.authState

    val settings: StateFlow<TideSettings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TideSettings(),
        )

    fun updateDisplayName(name: String) {
        viewModelScope.launch { settingsRepository.updateDisplayName(name) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.updateThemeMode(mode) }
    }

    fun updatePaletteId(id: PixelPaletteId) {
        viewModelScope.launch { settingsRepository.updatePaletteId(id.id) }
    }

    fun updateReadableFont(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateReadableFont(enabled) }
    }

    fun updateShowPip(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowPip(enabled) }
    }

    fun updateChipSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateChipSoundEnabled(enabled) }
    }

    fun updateWakeHours(startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch { settingsRepository.updateWakeHours(startMinutes, endMinutes) }
    }

    fun updateWeekStart(day: DayOfWeek?) {
        viewModelScope.launch { settingsRepository.updateWeekStartDay(day) }
    }

    fun updateDefaultReminderMinutes(minutes: Int) {
        viewModelScope.launch { settingsRepository.updateDefaultReminderMinutes(minutes) }
    }

    fun updateTimeFormat(format: TimeFormatPref) {
        viewModelScope.launch { settingsRepository.updateTimeFormat(format) }
    }

    fun updateHaptics(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateHapticsEnabled(enabled) }
    }

    fun updateSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSoundEnabled(enabled) }
    }

    fun exportBackup(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val items = itemRepository.getAllActiveSnapshot()
                    val notes = noteRepository.getAllSnapshot()
                    val lists = taskListRepository.getAllSnapshot()
                    val json = BackupSerializer.exportToJson(items, notes, lists)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open file for writing")
                    "Exported ${items.size} items, ${notes.size} notes, ${lists.size} lists."
                }
            }
            onResult(result.getOrElse { "Export failed: ${it.message}" })
        }
    }

    fun importBackup(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("Could not open backup file")
                    val backup = BackupSerializer.importFullFromJson(json).getOrThrow()
                    itemRepository.importAll(backup.items, backup.notes, backup.lists)
                    "Imported ${backup.items.size} items and ${backup.notes.size} notes."
                }
            }
            onResult(result.getOrElse { "Import failed: ${it.message}" })
        }
    }

    fun deleteAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            itemRepository.deleteAllDataHard()
            settingsRepository.clearAllPreferences()
            onDone()
        }
    }
}
