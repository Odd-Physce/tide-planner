package com.tide.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * 2-tone checkerboard dither scrim used only for modal scrims (never translucent blur).
 */
@Composable
fun PixelDitherScrim(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TideThemeTokens.colors
    val toneA = Color.Transparent
    val toneB = colors.ink.copy(alpha = 0.28f)
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        drawCheckerDither(
            colorA = toneA,
            colorB = toneB,
            pixelDp = PIXEL_UNIT,
        )
    }
}

/** Three-pixel centered handle for Soft Pixel sheets. */
@Composable
fun PixelSheetHandle(modifier: Modifier = Modifier) {
    val colors = TideThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = TideSpacing.s12, bottom = TideSpacing.s8),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { idx ->
            Box(
                modifier = Modifier
                    .size(width = 8.dp, height = 4.dp)
                    .background(colors.secondaryText),
            )
            if (idx < 2) Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

/**
 * Soft Pixel modal bottom sheet rendered inside an inset-aware Dialog with a
 * 2-tone checkerboard dither scrim, notched top corners, 1-pixel (2dp) border,
 * and a 3-pixel handle.
 */
@Composable
fun PixelSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = TideThemeTokens.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            PixelDitherScrim(onClick = onDismissRequest)
            Column(
                modifier = modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .imePadding()
                    .clip(PixelSheetShape)
                    .background(colors.surface)
                    .border(TideSpacing.borderWidth, colors.ink, PixelSheetShape)
                    .navigationBarsPadding(),
            ) {
                PixelSheetHandle()
                content()
            }
        }
    }
}

/**
 * Soft Pixel confirmation/info dialog with checkerboard dither scrim,
 * notched corners, hard shadow, and 1-pixel border.
 */
@Composable
fun PixelDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    body: @Composable ColumnScope.() -> Unit,
    actions: @Composable () -> Unit,
) {
    val colors = TideThemeTokens.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            PixelDitherScrim(onClick = onDismissRequest)
            Box(
                modifier = modifier
                    .padding(horizontal = TideSpacing.s24)
                    .fillMaxWidth()
                    .pixelHardShadow(colors.shadowTone, offsetDp = 4.dp)
                    .clip(PixelCardShape)
                    .background(colors.surface)
                    .border(TideSpacing.borderWidth, colors.ink, PixelCardShape)
                    .padding(TideSpacing.s24),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(TideSpacing.s12)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink,
                    )
                    body()
                    Spacer(modifier = Modifier.height(TideSpacing.s4))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(TideSpacing.s12, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        actions()
                    }
                }
            }
        }
    }
}

@Composable
fun PixelSnackbar(
    snackbarData: SnackbarData,
    modifier: Modifier = Modifier,
) {
    val colors = TideThemeTokens.colors
    Snackbar(
        snackbarData = snackbarData,
        modifier = modifier
            .padding(horizontal = TideSpacing.s16, vertical = TideSpacing.s8)
            .pixelHardShadow(colors.shadowTone, PIXEL_UNIT)
            .border(TideSpacing.borderWidth, colors.ink, PixelSmallShape),
        containerColor = colors.ink,
        contentColor = colors.onInk,
        actionColor = colors.accent,
        shape = PixelSmallShape,
    )
}
