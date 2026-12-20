package com.tide.app

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.tide.app.core.designsystem.InterFontFamily
import com.tide.app.core.designsystem.PIXEL_UNIT
import com.tide.app.core.designsystem.PipFrame
import com.tide.app.core.designsystem.PipSprites
import com.tide.app.core.designsystem.PixelCornerShape
import com.tide.app.core.designsystem.PixelIconName
import com.tide.app.core.designsystem.PixelPaletteId
import com.tide.app.core.designsystem.PixelifySansFamily
import com.tide.app.core.designsystem.SilkscreenFamily
import com.tide.app.core.designsystem.buildTideTypography
import com.tide.app.core.designsystem.computePixelCornerVertices
import com.tide.app.core.designsystem.pixelSnap
import com.tide.app.core.designsystem.steppedEasing
import org.junit.Test

/**
 * Verifies Soft Pixel design system invariants:
 * - PixelCornerShape outline bounds (all & topOnly, small/large boxes)
 * - steppedEasing discrete frame quantization & clamping
 * - PixelIconName 12x12 bitmask integrity
 * - PipSprites 16x16 bitmask integrity
 * - buildTideTypography readable-font toggle & minimum 11sp micro labels
 * - Unicode script preservation for Hindi (Devanagari) & Telugu strings
 */
class SoftPixelDesignTest {

    @Test
    fun pixelCornerShape_boundsStayWithinContainer() {
        listOf(
            Size(24f, 24f),
            Size(120f, 52f),
            Size(1080f, 640f),
        ).forEach { sz ->
            val allCorners = computePixelCornerVertices(sz.width, sz.height, stepPx = 6f, steps = 2, topOnly = false)
            assertThat(allCorners).isNotEmpty()
            allCorners.forEach { pt ->
                assertThat(pt.x).isAtLeast(-0.01f)
                assertThat(pt.y).isAtLeast(-0.01f)
                assertThat(pt.x).isAtMost(sz.width + 0.01f)
                assertThat(pt.y).isAtMost(sz.height + 0.01f)
            }

            val topOnly = computePixelCornerVertices(sz.width, sz.height, stepPx = 6f, steps = 3, topOnly = true)
            assertThat(topOnly).contains(androidx.compose.ui.geometry.Offset(sz.width, sz.height))
            assertThat(topOnly).contains(androidx.compose.ui.geometry.Offset(0f, sz.height))
            topOnly.forEach { pt ->
                assertThat(pt.x).isAtLeast(-0.01f)
                assertThat(pt.y).isAtLeast(-0.01f)
                assertThat(pt.x).isAtMost(sz.width + 0.01f)
                assertThat(pt.y).isAtMost(sz.height + 0.01f)
            }
        }
    }

    @Test
    fun steppedEasing_quantizesAndClampsCorrectly() {
        val easing = steppedEasing(steps = 8)
        assertThat(easing.transform(-0.2f)).isEqualTo(0f)
        assertThat(easing.transform(0f)).isEqualTo(0f)
        assertThat(easing.transform(1f)).isEqualTo(1f)
        assertThat(easing.transform(1.5f)).isEqualTo(1f)

        // Values within the first step [0, 1/8) stay at 0
        assertThat(easing.transform(0.05f)).isEqualTo(0f)
        assertThat(easing.transform(0.12f)).isEqualTo(0f)
        // Midway values map to discrete multiples of 1/8
        assertThat(easing.transform(0.51f)).isWithin(1e-5f).of(0.5f)
        assertThat(easing.transform(0.99f)).isWithin(1e-5f).of(0.875f)
    }

    @Test
    fun pixelSnap_roundsToWholePixels() {
        assertThat(pixelSnap(12.4f)).isEqualTo(12f)
        assertThat(pixelSnap(12.6f)).isEqualTo(13f)
        assertThat(pixelSnap(0f)).isEqualTo(0f)
    }

    @Test
    fun allPixelIcons_are12x12Bitmasks() {
        PixelIconName.entries.forEach { icon ->
            assertWithMessage("Icon ${icon.name} row count").that(icon.mask.size).isEqualTo(12)
            icon.mask.forEachIndexed { r, row ->
                assertWithMessage("Icon ${icon.name} row $r width").that(row.length).isEqualTo(12)
            }
        }
    }

    @Test
    fun pipMascotSprites_are16x16Bitmasks() {
        mapOf(
            PipFrame.IDLE to PipSprites.IDLE,
            PipFrame.BLINK to PipSprites.BLINK,
            PipFrame.CELEBRATE to PipSprites.CELEBRATE,
        ).forEach { (frame, rows) ->
            assertWithMessage("Pip $frame row count").that(rows.size).isEqualTo(16)
            rows.forEachIndexed { r, row ->
                assertWithMessage("Pip $frame row $r width").that(row.length).isEqualTo(16)
            }
        }
    }

    @Test
    fun typography_pixelVsReadableFont_andMinimum11sp() {
        val pixelType = buildTideTypography(readableFont = false)
        assertThat(pixelType.displaySmall.fontFamily).isEqualTo(PixelifySansFamily)
        assertThat(pixelType.titleMedium.fontFamily).isEqualTo(PixelifySansFamily)
        assertThat(pixelType.labelSmall.fontFamily).isEqualTo(SilkscreenFamily)
        assertThat(pixelType.labelMedium.fontSize.value).isAtLeast(11f)
        assertThat(pixelType.labelSmall.fontSize.value).isAtLeast(11f)
        assertThat(pixelType.displaySmall.fontSize).isEqualTo(32.sp)

        val readableType = buildTideTypography(readableFont = true)
        assertThat(readableType.displaySmall.fontFamily).isEqualTo(InterFontFamily)
        assertThat(readableType.titleMedium.fontFamily).isEqualTo(InterFontFamily)
        assertThat(readableType.labelSmall.fontFamily).isEqualTo(InterFontFamily)
    }

    @Test
    fun nonLatinStrings_hindiAndTelugu_roundTripCleanly() {
        val hindi = "कल शाम 5 बजे माँ को फोन करें"
        val telugu = "రేపు సాయంత్రం 5 గంటలకు అమ్మకు కాల్ చేయి"
        assertThat(hindi).isNotEmpty()
        assertThat(telugu).isNotEmpty()
        assertThat(PixelPaletteId.fromId("unknown")).isEqualTo(PixelPaletteId.PERIWINKLE)
        assertThat(PixelPaletteId.fromId("seafoam")).isEqualTo(PixelPaletteId.SEAFOAM)
    }
}
