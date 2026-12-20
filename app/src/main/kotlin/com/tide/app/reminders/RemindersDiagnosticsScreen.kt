package com.tide.app.reminders

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tide.app.core.designsystem.TideBackIcon
import com.tide.app.core.designsystem.TidePrimaryButton
import com.tide.app.core.designsystem.TideSecondaryButton
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideThemeTokens

/**
 * Settings > "Why didn't it ring?" reliability diagnostics screen.
 * Shows live status for every blocker with one-tap fixes and test buttons.
 */
@Composable
fun RemindersDiagnosticsScreen(
    onBack: () -> Unit,
    onScheduleTest: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val colors = TideThemeTokens.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var state by remember { mutableStateOf(PermissionStatus.check(context)) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state = PermissionStatus.check(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { state = PermissionStatus.check(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.topBarHeight)
                .padding(horizontal = TideSpacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TideBackIcon(onClick = onBack)
            Text(
                text = "Why didn't it ring?",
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
            DiagRow(
                title = "Notification permission",
                status = if (state.notificationsGranted) "Allowed" else "Blocked",
                isOk = state.notificationsGranted,
                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            )
            HorizontalDivider(color = colors.hairline)

            DiagRow(
                title = "Reminders channel",
                status = if (state.channelEnabled) "Enabled" else "Muted / Off",
                isOk = state.channelEnabled,
                onClick = { PermissionStatus.openChannelSettings(context) },
            )
            HorizontalDivider(color = colors.hairline)

            DiagRow(
                title = "Exact alarms",
                status = if (state.exactAlarmsAllowed) "Allowed" else "Using fallback",
                isOk = state.exactAlarmsAllowed,
                onClick = { PermissionStatus.openExactAlarmSettings(context) },
            )
            HorizontalDivider(color = colors.hairline)

            DiagRow(
                title = "Battery optimization",
                status = if (state.ignoringBatteryOptimizations) "Unrestricted" else "Optimized (may delay)",
                isOk = state.ignoringBatteryOptimizations,
                onClick = { PermissionStatus.openOemBatterySettings(context) },
            )
            HorizontalDivider(color = colors.hairline)

            DiagRow(
                title = "Do Not Disturb",
                status = if (state.dndAllowingNotifications) "Clear" else "DND active",
                isOk = state.dndAllowingNotifications,
                onClick = { PermissionStatus.openDndSettings(context) },
            )
            HorizontalDivider(color = colors.hairline)

            state.oemVendorName?.let { vendor ->
                DiagRow(
                    title = "$vendor auto-start / battery",
                    status = "Open settings",
                    isOk = false,
                    onClick = { PermissionStatus.openOemBatterySettings(context) },
                )
                HorizontalDivider(color = colors.hairline)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TideSpacing.marginCompact, vertical = TideSpacing.s24),
                verticalArrangement = Arrangement.spacedBy(TideSpacing.s12),
            ) {
                TidePrimaryButton(
                    text = "Send test reminder in 10 seconds",
                    onClick = {
                        onScheduleTest(10L)
                        onShowMessage("Test reminder scheduled for 10 seconds from now.")
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                TideSecondaryButton(
                    text = "Test with app closed",
                    onClick = {
                        onScheduleTest(15L)
                        onShowMessage("Close TIDE now — test reminder will ring in 15 seconds.")
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(TideSpacing.s8))
                Text(
                    text = "If a test reminder does not arrive while the app is closed, disable battery optimization and enable auto-start above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
        }
    }
}

@Composable
private fun DiagRow(
    title: String,
    status: String,
    isOk: Boolean,
    onClick: () -> Unit,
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
            modifier = Modifier.weight(1f),
        )
        Text(
            text = status,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isOk) colors.secondaryText else colors.accent,
        )
    }
}
