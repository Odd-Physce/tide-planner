package com.tide.app.core.designsystem

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

object TideMotion {
    const val FastMs = 180
    const val DefaultMs = 220
    const val ExpandMs = 260

    val EaseOut: Easing = steppedEasing(steps = 8)
    val Step6: Easing = steppedEasing(steps = 6)
    val Step10: Easing = steppedEasing(steps = 10)

    fun <T> easeTween(
        durationMs: Int = DefaultMs,
        reduceMotion: Boolean = false,
        steps: Int = 8,
    ): TweenSpec<T> =
        if (reduceMotion) tween(durationMillis = 0)
        else tween(durationMillis = durationMs, easing = steppedEasing(steps))
}

val LocalReduceMotion = staticCompositionLocalOf { false }

fun Context.isReduceMotionEnabled(): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        scale == 0f
    } catch (_: Exception) {
        false
    }
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { context.isReduceMotionEnabled() }
}
