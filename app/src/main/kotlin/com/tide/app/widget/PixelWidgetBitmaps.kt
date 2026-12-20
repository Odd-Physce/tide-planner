package com.tide.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.tide.app.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Generates crisp nearest-neighbor bitmaps for Glance widgets:
 * - Notched-corner cards with 1-pixel (2dp) solid border
 * - Pixel font titles / numerals (Glance cannot load custom TTF fonts in Text directly)
 *
 * Returns null when a string is too long or rendering fails so callers fall back
 * cleanly to system monospace text.
 */
object PixelWidgetBitmaps {

    private val typefaceCache = ConcurrentHashMap<Int, Typeface?>()
    private const val MAX_BITMAP_TEXT_LEN = 22

    private fun loadTypeface(context: Context, resId: Int): Typeface? =
        typefaceCache.getOrPut(resId) {
            runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
        }

    /**
     * Renders a short title or numeral in Pixelify Sans Bold as a sharp ARGB bitmap.
     * Falls back to null if [text] exceeds [MAX_BITMAP_TEXT_LEN] characters.
     */
    fun renderPixelText(
        context: Context,
        text: String,
        colorArgb: Int,
        textSizeSp: Float = 15f,
        maxChars: Int = MAX_BITMAP_TEXT_LEN,
    ): Bitmap? {
        if (text.isBlank() || text.length > maxChars) return null
        val tf = loadTypeface(context, R.font.pixelify_sans_bold) ?: return null
        return runCatching {
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorArgb
                typeface = tf
                textSize = textSizeSp * density
                isSubpixelText = false
            }
            val fm = paint.fontMetricsInt
            val w = paint.measureText(text).toInt().coerceAtLeast(4) + 2
            val h = (fm.descent - fm.ascent).coerceAtLeast(4)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawText(text, 1f, -fm.ascent.toFloat(), paint)
            bmp
        }.getOrNull()
    }

    /**
     * Renders a crisp notched-corner card bitmap with a solid 1-pixel border.
     * Safe for Glance `background(ImageProvider(bitmap))`.
     */
    fun renderNotchedCard(
        widthPx: Int,
        heightPx: Int,
        fillArgb: Int,
        borderArgb: Int,
        notchPx: Int = 8,
        borderPx: Int = 4,
    ): Bitmap {
        val w = widthPx.coerceAtLeast(24)
        val h = heightPx.coerceAtLeast(24)
        val n = notchPx.coerceAtMost(minOf(w, h) / 4)
        val b = borderPx.coerceAtLeast(2)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val borderPaint = Paint().apply { color = borderArgb; isAntiAlias = false }
        val fillPaint = Paint().apply { color = fillArgb; isAntiAlias = false }

        // Outer notched silhouette (border color)
        canvas.drawRect(n.toFloat(), 0f, (w - n).toFloat(), h.toFloat(), borderPaint)
        canvas.drawRect(0f, n.toFloat(), w.toFloat(), (h - n).toFloat(), borderPaint)

        // Inner notched fill inset by borderPx
        canvas.drawRect(
            (n + b).toFloat(),
            b.toFloat(),
            (w - n - b).toFloat(),
            (h - b).toFloat(),
            fillPaint,
        )
        canvas.drawRect(
            b.toFloat(),
            (n + b).toFloat(),
            (w - b).toFloat(),
            (h - n - b).toFloat(),
            fillPaint,
        )
        return bmp
    }
}
