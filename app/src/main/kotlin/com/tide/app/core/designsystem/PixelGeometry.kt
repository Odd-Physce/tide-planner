package com.tide.app.core.designsystem

import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.roundToInt

/** Base grid unit for Soft Pixel design: 1 pixel = 2dp. */
val PIXEL_UNIT: Dp = 2.dp

/** Snaps a float coordinate to the nearest integer device pixel for crisp edges. */
fun pixelSnap(value: Float): Float = value.roundToInt().toFloat()

/**
 * Stepped easing that quantizes animation progress into discrete frames
 * (6–10 steps feel like a handheld console UI rather than smooth tweens).
 */
fun steppedEasing(steps: Int = 6): Easing {
    val safeSteps = steps.coerceAtLeast(1)
    return Easing { fraction ->
        if (fraction <= 0f) 0f
        else if (fraction >= 1f) 1f
        else floor(fraction * safeSteps) / safeSteps
    }
}

/**
 * Pure-Kotlin vertex calculation for [PixelCornerShape] (testable on JVM without android.graphics.Path).
 */
internal fun computePixelCornerVertices(
    width: Float,
    height: Float,
    stepPx: Float,
    steps: Int,
    topOnly: Boolean,
): List<Offset> {
    val s = pixelSnap(stepPx.coerceAtLeast(1f))
    val n = steps.coerceAtLeast(1)
    val maxCut = minOf(width, height) / 2f
    val cut = minOf(s * n, maxCut)
    val e = if (cut < s * n) cut / n else s
    val pts = mutableListOf<Offset>()

    pts.add(Offset(e * n, 0f))
    pts.add(Offset(width - e * n, 0f))
    for (i in 1..n) {
        pts.add(Offset(width - e * (n - i), e * (i - 1)))
        pts.add(Offset(width - e * (n - i), e * i))
    }
    if (topOnly) {
        pts.add(Offset(width, height))
        pts.add(Offset(0f, height))
        pts.add(Offset(0f, e * n))
        for (i in 1..n) {
            pts.add(Offset(e * i, e * (n - i + 1)))
            pts.add(Offset(e * i, e * (n - i)))
        }
    } else {
        pts.add(Offset(width, height - e * n))
        for (i in 1..n) {
            pts.add(Offset(width - e * (i - 1), height - e * (n - i)))
            pts.add(Offset(width - e * i, height - e * (n - i)))
        }
        pts.add(Offset(e * n, height))
        for (i in 1..n) {
            pts.add(Offset(e * (n - i), height - e * (i - 1)))
            pts.add(Offset(e * (n - i), height - e * i))
        }
        pts.add(Offset(0f, e * n))
        for (i in 1..n) {
            pts.add(Offset(e * i, e * (n - i + 1)))
            pts.add(Offset(e * i, e * (n - i)))
        }
    }
    return pts
}

/**
 * Custom stepped, notched corner shape built purely from straight horizontal/vertical
 * segments (no anti-aliased curves). Used for sheets, pills, buttons, inputs, cards.
 */
@Immutable
data class PixelCornerShape(
    val stepDp: Dp = PIXEL_UNIT,
    val steps: Int = 2,
    val topOnly: Boolean = false,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val rawStep = with(density) { stepDp.toPx() }.coerceAtLeast(1f)
        val vertices = computePixelCornerVertices(size.width, size.height, rawStep, steps, topOnly)
        val path = Path().apply {
            vertices.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Draws a crisp 1-pixel (2dp) hard offset shadow behind a notched container.
 * When [pressed] is true, removes the shadow so the element "sinks".
 */
fun Modifier.pixelHardShadow(
    color: Color,
    offsetDp: Dp = PIXEL_UNIT,
    pressed: Boolean = false,
): Modifier = drawBehind {
    if (!pressed) {
        val o = pixelSnap(offsetDp.toPx())
        drawRect(
            color = color,
            topLeft = Offset(o, o),
            size = Size(size.width, size.height),
        )
    }
}

/**
 * Draws a 2-tone checkerboard dither scrim directly onto the Canvas (used only
 * for modal scrims and pressed states of large buttons).
 */
fun DrawScope.drawCheckerDither(
    colorA: Color,
    colorB: Color,
    pixelDp: Dp = PIXEL_UNIT,
) {
    val cell = pixelSnap(pixelDp.toPx()).coerceAtLeast(2f)
    val cols = (size.width / cell).toInt() + 1
    val rows = (size.height / cell).toInt() + 1
    drawRect(color = colorA, size = size)
    for (r in 0 until rows) {
        val startCol = if (r % 2 == 0) 0 else 1
        var c = startCol
        while (c < cols) {
            drawRect(
                color = colorB,
                topLeft = Offset(c * cell, r * cell),
                size = Size(cell, cell),
            )
            c += 2
        }
    }
}

/**
 * Creates a small cached 2x2 Android checkerboard Bitmap suitable for ImageBitmap tiling.
 */
fun createCheckerDitherBitmap(colorA: Color, colorB: Color): android.graphics.Bitmap {
    val bmp = android.graphics.Bitmap.createBitmap(2, 2, android.graphics.Bitmap.Config.ARGB_8888)
    val a = colorA.toArgb()
    val b = colorB.toArgb()
    bmp.setPixel(0, 0, a)
    bmp.setPixel(1, 0, b)
    bmp.setPixel(0, 1, b)
    bmp.setPixel(1, 1, a)
    return bmp
}

/** Draws a crisp integer-snapped bitmask array (each '1' or '#' draws a solid cell). */
fun DrawScope.drawPixelMask(
    mask: List<String>,
    color: Color,
    origin: Offset = Offset.Zero,
    scalePx: Float = pixelSnap((size.minDimension / mask.size.coerceAtLeast(1)).coerceAtLeast(1f)),
) {
    mask.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            if (ch == '#' || ch == '1' || ch == 'X') {
                drawRect(
                    color = color,
                    topLeft = Offset(
                        pixelSnap(origin.x + x * scalePx),
                        pixelSnap(origin.y + y * scalePx),
                    ),
                    size = Size(scalePx, scalePx),
                )
            }
        }
    }
}
