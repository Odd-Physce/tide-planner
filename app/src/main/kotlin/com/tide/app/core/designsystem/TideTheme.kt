package com.tide.app.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

val LocalReadableFont = staticCompositionLocalOf { false }
val LocalShowPip = staticCompositionLocalOf { true }
val LocalChipSoundEnabled = staticCompositionLocalOf { false }

@Composable
fun TideTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    paletteId: PixelPaletteId = PixelPaletteId.PERIWINKLE,
    readableFont: Boolean = false,
    showPip: Boolean = true,
    chipSoundEnabled: Boolean = false,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val palette = Palette.resolve(paletteId, darkTheme)
    val reduceMotion = rememberReduceMotion()
    val haptics = rememberTideHaptics(hapticsEnabled)
    val typography = buildTideTypography(readableFont)

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.surface,
            onPrimaryContainer = palette.ink,
            secondary = palette.secondaryText,
            onSecondary = palette.background,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceSunken,
            onSurfaceVariant = palette.secondaryText,
            outline = palette.hairline,
            outlineVariant = palette.hairline,
            error = palette.danger,
            onError = palette.onAccent,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.surface,
            onPrimaryContainer = palette.ink,
            secondary = palette.secondaryText,
            onSecondary = palette.surface,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceSunken,
            onSurfaceVariant = palette.secondaryText,
            outline = palette.hairline,
            outlineVariant = palette.hairline,
            error = palette.danger,
            onError = palette.onAccent,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalTidePalette provides palette,
        LocalTideHaptics provides haptics,
        LocalReduceMotion provides reduceMotion,
        LocalReadableFont provides readableFont,
        LocalShowPip provides showPip,
        LocalChipSoundEnabled provides chipSoundEnabled,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography,
            shapes = TideShapes,
            content = content,
        )
    }
}

object TideThemeTokens {
    val colors: TidePalette
        @Composable
        @ReadOnlyComposable
        get() = LocalTidePalette.current

    val haptics: TideHaptics
        @Composable
        @ReadOnlyComposable
        get() = LocalTideHaptics.current

    val reduceMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReduceMotion.current

    val readableFont: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReadableFont.current

    val showPip: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalShowPip.current

    val chipSoundEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalChipSoundEnabled.current
}
