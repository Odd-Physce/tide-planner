package com.tide.app

import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertWithMessage
import com.tide.app.core.designsystem.Palette
import com.tide.app.core.designsystem.TidePalette
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Automated WCAG contrast enforcement across ALL 7 Soft Pixel palettes
 * (light and dark = 14 themes). Fails the build if any token misses its target.
 */
class PaletteContrastTest {

    private fun linearize(channel: Float): Double =
        if (channel <= 0.03928f) channel / 12.92
        else ((channel + 0.055) / 1.055).pow(2.4)

    private fun relativeLuminance(color: Color): Double =
        0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun assertPaletteMeetsTargets(p: TidePalette) {
        val mode = if (p.isDark) "Dark" else "Light"
        val tag = "$mode ${p.displayName}"

        val inkBg = contrastRatio(p.ink, p.background)
        val secBg = contrastRatio(p.secondaryText, p.background)
        val secSurf = contrastRatio(p.secondaryText, p.surface)
        val ghostBg = contrastRatio(p.ghostText, p.background)
        val ghostSurf = contrastRatio(p.ghostText, p.surface)
        val accBg = contrastRatio(p.accent, p.background)
        val accSurf = contrastRatio(p.accent, p.surface)
        val onAccAcc = contrastRatio(p.onAccent, p.accent)
        val dangerBg = contrastRatio(p.danger, p.background)
        val dangerSurf = contrastRatio(p.danger, p.surface)

        assertWithMessage("$tag ink/bg").that(inkBg).isAtLeast(7.0)
        assertWithMessage("$tag sec/bg").that(secBg).isAtLeast(4.5)
        assertWithMessage("$tag sec/surf").that(secSurf).isAtLeast(4.5)
        assertWithMessage("$tag ghost/bg").that(ghostBg).isAtLeast(3.0)
        assertWithMessage("$tag ghost/surf").that(ghostSurf).isAtLeast(3.0)
        assertWithMessage("$tag acc/bg").that(accBg).isAtLeast(3.0)
        assertWithMessage("$tag acc/surf").that(accSurf).isAtLeast(3.0)
        assertWithMessage("$tag onAcc/acc").that(onAccAcc).isAtLeast(4.5)
        assertWithMessage("$tag danger/bg").that(dangerBg).isAtLeast(4.5)
        assertWithMessage("$tag danger/surf").that(dangerSurf).isAtLeast(4.5)

        println(
            "[$tag] ink/bg=%.2f sec/bg=%.2f ghost/bg=%.2f ghost/surf=%.2f acc/bg=%.2f onAcc/acc=%.2f danger/bg=%.2f"
                .format(inkBg, secBg, ghostBg, ghostSurf, accBg, onAccAcc, dangerBg)
        )
    }

    @Test
    fun allSevenLightPalettes_meetWcagTargets() {
        assertWithMessage("Expected 7 light palettes").that(Palette.allLight.size).isEqualTo(7)
        Palette.allLight.forEach(::assertPaletteMeetsTargets)
    }

    @Test
    fun allSevenDarkPalettes_meetWcagTargets() {
        assertWithMessage("Expected 7 dark palettes").that(Palette.allDark.size).isEqualTo(7)
        Palette.allDark.forEach(::assertPaletteMeetsTargets)
    }

    @Test
    fun allDarkSurfaces_areLighterThanBackground() {
        Palette.allDark.forEach { p ->
            assertWithMessage("Dark ${p.displayName} surface vs background")
                .that(relativeLuminance(p.surface))
                .isGreaterThan(relativeLuminance(p.background))
        }
    }
}
