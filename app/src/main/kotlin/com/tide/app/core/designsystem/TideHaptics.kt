package com.tide.app.core.designsystem

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

interface TideHaptics {
    fun checkTick()
    fun scrubTick()
    fun pinTick()
    fun confirmSave()
    fun softTap()
}

private object NoOpHaptics : TideHaptics {
    override fun checkTick() {}
    override fun scrubTick() {}
    override fun pinTick() {}
    override fun confirmSave() {}
    override fun softTap() {}
}

class AndroidTideHaptics(
    private val context: Context,
    private val view: View?,
    private val enabled: Boolean,
) : TideHaptics {

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun checkTick() {
        if (!enabled) return
        if (!tryEffect(VibrationEffect.EFFECT_CLICK)) {
            view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    override fun scrubTick() {
        if (!enabled) return
        if (!tryEffect(VibrationEffect.EFFECT_TICK)) {
            view?.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
        }
    }

    override fun pinTick() {
        if (!enabled) return
        if (!tryEffect(VibrationEffect.EFFECT_HEAVY_CLICK)) {
            view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    override fun confirmSave() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val performed = view?.performHapticFeedback(HapticFeedbackConstants.CONFIRM) == true
            if (performed) return
        }
        tryEffect(VibrationEffect.EFFECT_CLICK)
    }

    override fun softTap() {
        if (!enabled) return
        view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    private fun tryEffect(effectId: Int): Boolean {
        val v = vibrator ?: return false
        if (!v.hasVibrator()) return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                v.vibrate(VibrationEffect.createPredefined(effectId))
                true
            } else {
                v.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}

val LocalTideHaptics = staticCompositionLocalOf<TideHaptics> { NoOpHaptics }

@Composable
fun rememberTideHaptics(enabled: Boolean): TideHaptics {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view, enabled) {
        if (enabled) AndroidTideHaptics(context, view, true) else NoOpHaptics
    }
}
