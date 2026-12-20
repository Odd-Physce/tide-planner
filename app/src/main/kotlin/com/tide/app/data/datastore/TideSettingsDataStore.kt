package com.tide.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tide.app.core.designsystem.ThemeMode
import com.tide.app.core.model.TideSettings
import com.tide.app.core.model.TimeFormatPref
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tideDataStore: DataStore<Preferences> by preferencesDataStore(name = "tide_settings")

@Singleton
class TideSettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WAKE_START_MIN = intPreferencesKey("wake_start_minutes")
        val WAKE_END_MIN = intPreferencesKey("wake_end_minutes")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val DEFAULT_REMINDER_MIN = intPreferencesKey("default_reminder_minutes")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        val PALETTE_ID = stringPreferencesKey("palette_id")
        val READABLE_FONT = booleanPreferencesKey("readable_font")
        val SHOW_PIP = booleanPreferencesKey("show_pip")
        val CHIP_SOUND_ENABLED = booleanPreferencesKey("chip_sound_enabled")
    }

    val settings: Flow<TideSettings> = context.tideDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            TideSettings(
                displayName = prefs[Keys.DISPLAY_NAME] ?: "",
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                wakeStartMinutes = (prefs[Keys.WAKE_START_MIN] ?: (6 * 60)).coerceIn(0, 14 * 60),
                wakeEndMinutes = (prefs[Keys.WAKE_END_MIN] ?: (23 * 60)).coerceIn(12 * 60, 23 * 60 + 59),
                weekStartDay = prefs[Keys.WEEK_START_DAY]
                    ?.takeIf { it.isNotBlank() }
                    ?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() },
                defaultReminderMinutes = (prefs[Keys.DEFAULT_REMINDER_MIN] ?: (9 * 60)).coerceIn(0, 23 * 60 + 59),
                timeFormat = prefs[Keys.TIME_FORMAT]
                    ?.let { runCatching { TimeFormatPref.valueOf(it) }.getOrNull() }
                    ?: TimeFormatPref.SYSTEM,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                syncEnabled = prefs[Keys.SYNC_ENABLED] ?: false,
                paletteId = prefs[Keys.PALETTE_ID] ?: "periwinkle",
                readableFont = prefs[Keys.READABLE_FONT] ?: false,
                showPip = prefs[Keys.SHOW_PIP] ?: true,
                chipSoundEnabled = prefs[Keys.CHIP_SOUND_ENABLED] ?: false,
            )
        }

    suspend fun updateDisplayName(name: String) {
        context.tideDataStore.edit { it[Keys.DISPLAY_NAME] = name.trim() }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.tideDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateWakeHours(startMinutes: Int, endMinutes: Int) {
        val safeStart = startMinutes.coerceIn(0, 14 * 60)
        val safeEnd = endMinutes.coerceIn(safeStart + 120, 23 * 60 + 59)
        context.tideDataStore.edit {
            it[Keys.WAKE_START_MIN] = safeStart
            it[Keys.WAKE_END_MIN] = safeEnd
        }
    }

    suspend fun updateWeekStartDay(day: DayOfWeek?) {
        context.tideDataStore.edit { it[Keys.WEEK_START_DAY] = day?.name ?: "" }
    }

    suspend fun updateDefaultReminderMinutes(minutes: Int) {
        context.tideDataStore.edit { it[Keys.DEFAULT_REMINDER_MIN] = minutes.coerceIn(0, 23 * 60 + 59) }
    }

    suspend fun updateTimeFormat(format: TimeFormatPref) {
        context.tideDataStore.edit { it[Keys.TIME_FORMAT] = format.name }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.tideDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        context.tideDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.tideDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updatePaletteId(id: String) {
        context.tideDataStore.edit { it[Keys.PALETTE_ID] = id }
    }

    suspend fun updateReadableFont(enabled: Boolean) {
        context.tideDataStore.edit { it[Keys.READABLE_FONT] = enabled }
    }

    suspend fun updateShowPip(enabled: Boolean) {
        context.tideDataStore.edit { it[Keys.SHOW_PIP] = enabled }
    }

    suspend fun updateChipSoundEnabled(enabled: Boolean) {
        context.tideDataStore.edit { it[Keys.CHIP_SOUND_ENABLED] = enabled }
    }

    suspend fun clearAllPreferences() {
        context.tideDataStore.edit { prefs ->
            val onboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: true
            prefs.clear()
            prefs[Keys.ONBOARDING_COMPLETED] = onboarding
        }
    }
}
