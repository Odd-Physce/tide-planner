package com.tide.app.core.designsystem

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Optional soft chip-tune blip sounds for completing tasks / stepping weeks.
 * OFF by default. Strictly respects system volume and silent/vibrate mode.
 */
object PixelSound {

    fun playPop(context: Context, enabled: Boolean) {
        if (!enabled) return
        playTone(context, ToneGenerator.TONE_PROP_ACK, 45)
    }

    fun playStep(context: Context, enabled: Boolean) {
        if (!enabled) return
        playTone(context, ToneGenerator.TONE_PROP_BEEP, 22)
    }

    private fun playTone(context: Context, tone: Int, durationMs: Int) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            val vol = am.getStreamVolume(AudioManager.STREAM_SYSTEM)
            if (vol <= 0) return
            val tg = ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
            tg.startTone(tone, durationMs)
            // Release after tone completes asynchronously
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                { runCatching { tg.release() } },
                (durationMs + 80).toLong(),
            )
        }
    }
}
