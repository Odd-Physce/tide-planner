package com.tide.app.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.app.BuildConfig
import com.tide.app.auth.AuthState
import com.tide.app.core.designsystem.PixelDialog
import com.tide.app.core.designsystem.PixelIcon
import com.tide.app.core.designsystem.PixelIconName
import com.tide.app.core.designsystem.PixelPaletteId
import com.tide.app.core.designsystem.PixelSmallShape
import com.tide.app.core.designsystem.Palette
import com.tide.app.core.designsystem.PipFrame
import com.tide.app.core.designsystem.PipMascot
import com.tide.app.core.designsystem.ThemeMode
import com.tide.app.core.designsystem.TideBackIcon
import com.tide.app.core.designsystem.TidePrimaryButton
import com.tide.app.core.designsystem.TideSecondaryButton
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideTextAction
import com.tide.app.core.designsystem.TideThemeTokens
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import com.tide.app.core.model.TimeFormatPref
import com.tide.app.reminders.PermissionStatus
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAccount: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val colors = TideThemeTokens.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var permState by remember { mutableStateOf(PermissionStatus.check(context)) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var showThemeMenu by remember { mutableStateOf(false) }
    var showWeekStartMenu by remember { mutableStateOf(false) }
    var showTimeFormatMenu by remember { mutableStateOf(false) }
    var showReminderTimeMenu by remember { mutableStateOf(false) }
    val activePaletteId = PixelPaletteId.fromId(settings.paletteId)

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permState = PermissionStatus.check(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permState = PermissionStatus.check(context) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportBackup(uri, onShowMessage) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importBackup(uri, onShowMessage) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        // Real 56dp top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.topBarHeight)
                .padding(horizontal = TideSpacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TideBackIcon(onClick = onBack)
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.padding(start = TideSpacing.s8),
            )
        }
        HorizontalDivider(color = colors.hairline)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            SectionLabel("Appearance")
            Box {
                SettingsTextRow(
                    title = "Theme",
                    value = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> "System"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    },
                    onClick = { showThemeMenu = true },
                )
                DropdownMenu(
                    expanded = showThemeMenu,
                    onDismissRequest = { showThemeMenu = false },
                    containerColor = colors.surface,
                ) {
                    ThemeMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    },
                                    color = colors.ink,
                                )
                            },
                            onClick = {
                                viewModel.updateThemeMode(mode)
                                showThemeMenu = false
                            },
                        )
                    }
                }
            }
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)

            // 7-palette selector (Periwinkle, Bubblegum, Seafoam, Peach Fizz, Cartridge, Grape Soda, Mono Pixel)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
                verticalArrangement = Arrangement.spacedBy(TideSpacing.s8),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Palette", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    Text(
                        activePaletteId.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
                ) {
                    PixelPaletteId.entries.forEach { pid ->
                        val preview = Palette.resolve(pid, isDark = false)
                        val selected = pid == activePaletteId
                        Row(
                            modifier = Modifier
                                .clip(PixelSmallShape)
                                .background(if (selected) colors.surfaceSunken else colors.background)
                                .border(
                                    TideSpacing.borderWidth,
                                    if (selected) colors.ink else colors.hairline,
                                    PixelSmallShape,
                                )
                                .clickable { viewModel.updatePaletteId(pid) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .background(preview.accent)
                                    .border(1.dp, preview.ink),
                            )
                            Text(
                                text = pid.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.ink,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)

            SettingsSwitchRow("Readable font", settings.readableFont, viewModel::updateReadableFont)
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
            SettingsSwitchRow("Show Pip", settings.showPip, viewModel::updateShowPip)
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
            SettingsSwitchRow("Soft blip sounds", settings.chipSoundEnabled, viewModel::updateChipSoundEnabled)
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)

            var localName by remember(settings.displayName) { mutableStateOf(settings.displayName) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TideSpacing.minRowHeight)
                    .background(colors.surface)
                    .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
            ) {
                Text("Name", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                BasicTextField(
                    value = localName,
                    onValueChange = { localName = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (localName.isEmpty()) {
                            Text("Optional", style = MaterialTheme.typography.bodyMedium, color = colors.ghostText)
                        }
                        inner()
                    },
                )
                if (localName != settings.displayName) {
                    TideTextAction("Save", onClick = { viewModel.updateDisplayName(localName) })
                }
            }
            HorizontalDivider(color = colors.hairline)

            SectionLabel("Calendar & Time")
            Box {
                SettingsTextRow(
                    title = "Week starts on",
                    value = settings.weekStartDay?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "System",
                    onClick = { showWeekStartMenu = true },
                )
                DropdownMenu(
                    expanded = showWeekStartMenu,
                    onDismissRequest = { showWeekStartMenu = false },
                    containerColor = colors.surface,
                ) {
                    listOf(
                        "System" to null,
                        "Monday" to DayOfWeek.MONDAY,
                        "Sunday" to DayOfWeek.SUNDAY,
                        "Saturday" to DayOfWeek.SATURDAY,
                    ).forEach { (label, dow) ->
                        DropdownMenuItem(
                            text = { Text(label, color = colors.ink) },
                            onClick = {
                                viewModel.updateWeekStart(dow)
                                showWeekStartMenu = false
                            },
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.hairline)

            Box {
                SettingsTextRow(
                    title = "Time format",
                    value = when (settings.timeFormat) {
                        TimeFormatPref.SYSTEM -> "System"
                        TimeFormatPref.H12 -> "12-hour"
                        TimeFormatPref.H24 -> "24-hour"
                    },
                    onClick = { showTimeFormatMenu = true },
                )
                DropdownMenu(
                    expanded = showTimeFormatMenu,
                    onDismissRequest = { showTimeFormatMenu = false },
                    containerColor = colors.surface,
                ) {
                    TimeFormatPref.entries.forEach { fmt ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    when (fmt) {
                                        TimeFormatPref.SYSTEM -> "System"
                                        TimeFormatPref.H12 -> "12-hour"
                                        TimeFormatPref.H24 -> "24-hour"
                                    },
                                    color = colors.ink,
                                )
                            },
                            onClick = {
                                viewModel.updateTimeFormat(fmt)
                                showTimeFormatMenu = false
                            },
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.hairline)

            Box {
                SettingsTextRow(
                    title = "Default reminder time",
                    value = "%02d:%02d".format(settings.defaultReminderMinutes / 60, settings.defaultReminderMinutes % 60),
                    onClick = { showReminderTimeMenu = true },
                )
                DropdownMenu(
                    expanded = showReminderTimeMenu,
                    onDismissRequest = { showReminderTimeMenu = false },
                    containerColor = colors.surface,
                ) {
                    listOf(8, 9, 10, 12, 18, 20).forEach { hour ->
                        DropdownMenuItem(
                            text = { Text("%02d:00".format(hour), color = colors.ink) },
                            onClick = {
                                viewModel.updateDefaultReminderMinutes(hour * 60)
                                showReminderTimeMenu = false
                            },
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.hairline)

            SectionLabel("Reminders & Reliability")
            SettingsTextRow(
                title = "Why didn't it ring?",
                value = "Diagnostics & test",
                valueIsAccent = true,
                onClick = onOpenDiagnostics,
            )
            HorizontalDivider(color = colors.hairline)
            SettingsTextRow(
                title = "Notifications",
                value = if (permState.notificationsGranted) "Allowed" else "Off — Tap to fix",
                valueIsAccent = !permState.notificationsGranted,
                onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            )
            HorizontalDivider(color = colors.hairline)

            SettingsTextRow(
                title = "Exact alarms",
                value = if (permState.exactAlarmsAllowed) "Allowed" else "Fallback — Tap to fix",
                valueIsAccent = !permState.exactAlarmsAllowed,
                onClick = { PermissionStatus.openExactAlarmSettings(context) },
            )
            HorizontalDivider(color = colors.hairline)

            SettingsTextRow(
                title = "Battery optimization",
                value = if (permState.ignoringBatteryOptimizations) "Unrestricted" else "Review",
                valueIsAccent = !permState.ignoringBatteryOptimizations,
                onClick = { PermissionStatus.openOemBatterySettings(context) },
            )
            HorizontalDivider(color = colors.hairline)

            // One-tap OEM battery / auto-start link when vendor detected
            permState.oemVendorName?.let { vendor ->
                SettingsTextRow(
                    title = "$vendor auto-start",
                    value = "Open settings",
                    valueIsAccent = true,
                    onClick = { PermissionStatus.openOemBatterySettings(context) },
                )
                HorizontalDivider(color = colors.hairline)
            }

            SettingsSwitchRow("Haptics", settings.hapticsEnabled, viewModel::updateHaptics)
            HorizontalDivider(color = colors.hairline)
            SettingsSwitchRow("Reminder sound", settings.soundEnabled, viewModel::updateSound)
            HorizontalDivider(color = colors.hairline)

            SectionLabel("Data")
            SettingsTextRow(
                title = "Export backup (JSON)",
                value = "",
                onClick = { exportLauncher.launch("tide-backup-${LocalDate.now()}.json") },
            )
            HorizontalDivider(color = colors.hairline)
            SettingsTextRow(
                title = "Import backup (JSON)",
                value = "",
                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
            )
            HorizontalDivider(color = colors.hairline)
            val accountLabel = when (val auth = authState) {
                is AuthState.SignedIn -> auth.user.displayName.ifBlank { auth.user.email }
                is AuthState.Loading -> "Signing in…"
                is AuthState.SignedOut -> "Optional Google sign-in"
            }
            SettingsTextRow(
                title = "Account",
                value = accountLabel,
                valueIsAccent = authState is AuthState.SignedOut,
                onClick = onOpenAccount,
            )
            HorizontalDivider(color = colors.hairline)
            SettingsTextRow(
                title = "Sync",
                value = "Local only (optional)",
                onClick = { onShowMessage("TIDE runs strictly offline with no account required.") },
            )
            HorizontalDivider(color = colors.hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TideSpacing.minRowHeight)
                    .background(colors.surface)
                    .clickable { showDeleteConfirm = true }
                    .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Delete all data",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.danger,
                )
            }
            HorizontalDivider(color = colors.hairline)

            SectionLabel("ABOUT")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TideSpacing.s16),
            ) {
                if (settings.showPip) {
                    PipMascot(frame = PipFrame.CELEBRATE, size = 48.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TIDE ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.ink,
                    )
                    Text(
                        text = "plan your day, gently.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
            Spacer(modifier = Modifier.height(TideSpacing.s32))
        }
    }

    if (showDeleteConfirm) {
        PixelDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = "Delete all data?",
            body = {
                Text(
                    "This permanently removes all reminders, lists, and notes from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                )
            },
            actions = {
                TideSecondaryButton(
                    text = "Cancel",
                    onClick = { showDeleteConfirm = false },
                )
                TidePrimaryButton(
                    text = "Delete",
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAllData { onShowMessage("All data deleted.") }
                    },
                )
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TideThemeTokens.colors.secondaryText,
        modifier = Modifier
            .fillMaxWidth()
            .background(TideThemeTokens.colors.background)
            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
    )
}

@Composable
private fun SettingsTextRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    valueIsAccent: Boolean = false,
) {
    val colors = TideThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TideSpacing.minRowHeight)
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (value.isNotBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (valueIsAccent) colors.accent else colors.secondaryText,
                modifier = Modifier.padding(start = TideSpacing.s12),
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = TideThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TideSpacing.minRowHeight)
            .background(colors.surface)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s8),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.secondaryText,
                uncheckedTrackColor = colors.background,
                uncheckedBorderColor = colors.hairline,
            ),
        )
    }
}
