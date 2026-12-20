package com.tide.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.tide.app.core.designsystem.ThemeMode
import com.tide.app.core.designsystem.TidePrimaryButton
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideTheme
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.model.TaskList
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WidgetConfig(
    val listId: Long? = null, // null = All
    val showCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

object WidgetConfigStore {
    private const val PREFS = "tide_widget_configs"

    fun load(context: Context, appWidgetId: Int): WidgetConfig {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val rawListId = sp.getLong("list_$appWidgetId", -1L)
        val showCompleted = sp.getBoolean("completed_$appWidgetId", false)
        val themeName = sp.getString("theme_$appWidgetId", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        return WidgetConfig(
            listId = rawListId.takeIf { it > 0L },
            showCompleted = showCompleted,
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM),
        )
    }

    fun save(context: Context, appWidgetId: Int, config: WidgetConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("list_$appWidgetId", config.listId ?: -1L)
            .putBoolean("completed_$appWidgetId", config.showCompleted)
            .putString("theme_$appWidgetId", config.themeMode.name)
            .apply()
    }
}

@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {

    @Inject lateinit var taskListRepository: com.tide.app.data.repository.TaskListRepository
    @Inject lateinit var widgetUpdater: TideWidgetUpdater

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val initial = WidgetConfigStore.load(this, appWidgetId)

        setContent {
            TideTheme(themeMode = initial.themeMode) {
                val colors = TideThemeTokens.colors
                val scope = rememberCoroutineScope()
                var availableLists by remember { mutableStateOf<List<TaskList>>(emptyList()) }
                var selectedListId by remember { mutableStateOf(initial.listId) }
                var showCompleted by remember { mutableStateOf(initial.showCompleted) }
                var themeMode by remember { mutableStateOf(initial.themeMode) }

                LaunchedEffect(Unit) {
                    availableLists = taskListRepository.getAllSnapshot()
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s16),
                    ) {
                        Text(
                            text = "Widget options",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.ink,
                        )
                        Spacer(modifier = Modifier.height(TideSpacing.s16))

                        Text("List", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        Spacer(modifier = Modifier.height(TideSpacing.s8))
                        HorizontalDivider(color = colors.hairline)

                        ConfigChoiceRow("All lists", selectedListId == null) { selectedListId = null }
                        HorizontalDivider(color = colors.hairline)
                        availableLists.forEach { list ->
                            ConfigChoiceRow(list.name, selectedListId == list.id) { selectedListId = list.id }
                            HorizontalDivider(color = colors.hairline)
                        }

                        Spacer(modifier = Modifier.height(TideSpacing.s24))
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = TideSpacing.minRowHeight),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Show completed", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            Switch(
                                checked = showCompleted,
                                onCheckedChange = { showCompleted = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onAccent,
                                    checkedTrackColor = colors.accent,
                                ),
                            )
                        }

                        Spacer(modifier = Modifier.height(TideSpacing.s16))
                        Text("Appearance", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        Spacer(modifier = Modifier.height(TideSpacing.s8))
                        HorizontalDivider(color = colors.hairline)
                        ThemeMode.entries.forEach { mode ->
                            val label = when (mode) {
                                ThemeMode.SYSTEM -> "System"
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.DARK -> "Dark"
                            }
                            ConfigChoiceRow(label, themeMode == mode) { themeMode = mode }
                            HorizontalDivider(color = colors.hairline)
                        }
                    }

                    HorizontalDivider(color = colors.hairline)
                    TidePrimaryButton(
                        text = "Save widget",
                        onClick = {
                            WidgetConfigStore.save(
                                this@WidgetConfigActivity,
                                appWidgetId,
                                WidgetConfig(selectedListId, showCompleted, themeMode),
                            )
                            scope.launch {
                                runCatching {
                                    widgetUpdater.updateAllNow()
                                }
                                val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                setResult(RESULT_OK, resultIntent)
                                finish()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
                    )
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun ConfigChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TideSpacing.minRowHeight)
            .clickable(onClick = onClick)
            .padding(vertical = TideSpacing.s12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (selected) colors.accent else colors.ink,
        )
        if (selected) {
            Text("✓", color = colors.accent, fontWeight = FontWeight.Bold)
        }
    }
}
