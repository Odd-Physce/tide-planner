package com.tide.app.ui.splash

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tide.app.core.designsystem.PIXEL_UNIT
import com.tide.app.core.designsystem.PipFrame
import com.tide.app.core.designsystem.PipMascot
import com.tide.app.core.designsystem.PixelCardShape
import com.tide.app.core.designsystem.PixelIcon
import com.tide.app.core.designsystem.PixelIconName
import com.tide.app.core.designsystem.TidePrimaryButton
import com.tide.app.core.designsystem.TideSecondaryButton
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideTextAction
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.designsystem.pixelHardShadow
import com.tide.app.core.designsystem.pixelSnap
import com.tide.app.core.designsystem.steppedEasing
import com.tide.app.reminders.PermissionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Soft Pixel splash: a pixel wave line rises in 8 discrete steps across the screen
 * and resolves into the "TIDE" pixel wordmark (max 1.2s; skipped on warm starts).
 */
@Composable
fun AnimatedSplashOverlay(onFinished: () -> Unit) {
    val colors = TideThemeTokens.colors
    val reduceMotion = TideThemeTokens.reduceMotion
    val waveProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val wordAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            waveProgress.animateTo(1f, tween(durationMillis = 560, easing = steppedEasing(8)))
            wordAlpha.animateTo(1f, tween(durationMillis = 280, easing = steppedEasing(4)))
            delay(260L)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TideSpacing.s16),
        ) {
            // 8-step rising pixel wave line
            Canvas(modifier = Modifier.size(width = 160.dp, height = 32.dp)) {
                val cell = pixelSnap(6.dp.toPx()).coerceAtLeast(4f)
                val cols = (size.width / cell).toInt()
                val visibleCols = (cols * waveProgress.value).toInt()
                val wavePattern = intArrayOf(3, 2, 1, 1, 2, 3, 4, 4)
                for (c in 0 until visibleCols) {
                    val row = wavePattern[c % wavePattern.size]
                    val y = pixelSnap(row * cell * 0.8f)
                    drawRect(
                        color = colors.accent,
                        topLeft = Offset(pixelSnap(c * cell), y),
                        size = Size(cell, cell),
                    )
                }
            }
            Text(
                text = "TIDE",
                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 6.sp),
                color = colors.ink,
                modifier = Modifier.alpha(wordAlpha.value),
            )
        }
    }
}

/**
 * Soft Pixel welcome: wordmark, Pip mascot, "plan your day, gently.", single "get started" button.
 * No login wall.
 */
@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    val showPip = TideThemeTokens.showPip

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = TideSpacing.xl, vertical = TideSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (showPip) {
                PipMascot(frame = PipFrame.IDLE, size = 72.dp)
                Spacer(modifier = Modifier.height(TideSpacing.s16))
            }
            Text(
                text = "TIDE",
                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 6.sp),
                color = colors.ink,
            )
            Spacer(modifier = Modifier.height(TideSpacing.s12))
            Text(
                text = "plan your day, gently.",
                style = MaterialTheme.typography.titleMedium,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TideSpacing.s8),
        ) {
            TidePrimaryButton(
                text = "get started",
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth(),
            )
            TideTextAction(
                text = "skip",
                color = colors.secondaryText,
                onClick = onSkip,
            )
        }
    }
}

/**
 * Three short Soft Pixel onboarding pages: type it, plan the week, trust reminders.
 */
@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val colors = TideThemeTokens.colors
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = TideSpacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = TideSpacing.md),
            horizontalArrangement = Arrangement.End,
        ) {
            TideTextAction(text = "skip", color = colors.secondaryText, onClick = onComplete)
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            when (page) {
                0 -> OnboardingPageTypeIt()
                1 -> OnboardingPagePlanWeek()
                else -> OnboardingPageReminders()
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = TideSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TideSpacing.md),
        ) {
            // Pixel square page indicators
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(width = if (active) 20.dp else 8.dp, height = 8.dp)
                            .background(if (active) colors.accent else colors.ghostText),
                    )
                }
            }
            TidePrimaryButton(
                text = if (pagerState.currentPage == 2) "begin" else "next",
                onClick = {
                    if (pagerState.currentPage == 2) onComplete()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OnboardingPageTypeIt() {
    val colors = TideThemeTokens.colors
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = TideSpacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Pixel prompt box illustration
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pixelHardShadow(colors.shadowTone, PIXEL_UNIT)
                .clip(PixelCardShape)
                .background(colors.surface)
                .border(TideSpacing.borderWidth, colors.ink, PixelCardShape)
                .padding(TideSpacing.s16),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
            ) {
                Text(">", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                Text(
                    "call mom tomorrow 5pm",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "type it",
            style = MaterialTheme.typography.displaySmall,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Write naturally in the capture bar. Dates, times, and repeats stay offline on your device.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OnboardingPagePlanWeek() {
    val colors = TideThemeTokens.colors
    val showPip = TideThemeTokens.showPip
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = TideSpacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showPip) {
            PipMascot(frame = PipFrame.CELEBRATE, size = 64.dp)
            Spacer(modifier = Modifier.height(TideSpacing.s16))
        }
        Canvas(modifier = Modifier.size(width = 168.dp, height = 54.dp)) {
            val u = pixelSnap(PIXEL_UNIT.toPx()).coerceAtLeast(2f)
            for (i in 0..2) {
                val y = pixelSnap(i * 18.dp.toPx() + 6f)
                drawRect(if (i == 0) colors.accent else colors.ink, Offset(0f, y), Size(10.dp.toPx(), 10.dp.toPx()))
                drawRect(colors.hairline, Offset(18.dp.toPx(), y + u), Size((140 - i * 28).dp.toPx(), u * 2))
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "plan the week",
            style = MaterialTheme.typography.displaySmall,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Jump with the week strip, collapse quiet days, and drag reminders onto any day header.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OnboardingPageReminders() {
    val colors = TideThemeTokens.colors
    val context = LocalContext.current
    var permState by remember { mutableStateOf(PermissionStatus.check(context)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permState = PermissionStatus.check(context) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = TideSpacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PixelIcon(
            name = PixelIconName.BELL,
            tint = colors.accent,
            size = 48.dp,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "trust reminders",
            style = MaterialTheme.typography.displaySmall,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Reminders stay reliable after reboots and timezone changes. You can skip and allow later in Settings.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(28.dp))

        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Notifications", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(
                    if (permState.notificationsGranted) "Allowed" else "Optional",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            if (!permState.notificationsGranted) {
                TideSecondaryButton(text = "allow", onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionStatus.openNotificationSettings(context)
                    }
                })
            }
        }
        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Exact alarms", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(
                    if (permState.exactAlarmsAllowed) "Allowed" else "Optional",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            if (!permState.exactAlarmsAllowed) {
                TideSecondaryButton(text = "allow", onClick = {
                    PermissionStatus.openExactAlarmSettings(context)
                })
            }
        }
        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
    }
}
