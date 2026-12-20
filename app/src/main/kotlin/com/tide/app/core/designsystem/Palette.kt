package com.tide.app.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Single source of truth for TIDE's Soft Pixel palettes.
 * Default palette: Periwinkle.
 *
 * Enforced by PaletteContrastTest across ALL 7 palettes (light + dark):
 * - ink on background >= 7.0:1
 * - secondaryText on background & surface >= 4.5:1
 * - ghostText on background & surface >= 3.0:1
 * - accent on background & surface >= 3.0:1
 * - onAccent on accent >= 4.5:1
 * - danger on background & surface >= 4.5:1
 */
@Immutable
data class TidePalette(
    val id: String,
    val displayName: String,
    val background: Color,
    val surface: Color,
    val surfaceSunken: Color,
    val ink: Color,
    val secondaryText: Color,
    val ghostText: Color,
    val hairline: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val shadowTone: Color,
    val isDark: Boolean,
) {
    val onInk: Color get() = if (isDark) background else surface
    val frostedSurface: Color get() = surface
}

enum class PixelPaletteId(val id: String, val displayName: String) {
    PERIWINKLE("periwinkle", "Periwinkle"),
    BUBBLEGUM("bubblegum", "Bubblegum"),
    SEAFOAM("seafoam", "Seafoam"),
    PEACH_FIZZ("peach_fizz", "Peach Fizz"),
    CARTRIDGE("cartridge", "Cartridge"),
    GRAPE_SODA("grape_soda", "Grape Soda"),
    MONO_PIXEL("mono_pixel", "Mono Pixel");

    companion object {
        fun fromId(raw: String?): PixelPaletteId =
            entries.firstOrNull { it.id == raw } ?: PERIWINKLE
    }
}

object Palette {
    val PeriwinkleLight = TidePalette(
        id = "periwinkle", displayName = "Periwinkle",
        background = Color(0xFFF4F3FA), surface = Color(0xFFFFFFFF), surfaceSunken = Color(0xFFEBE9F5),
        ink = Color(0xFF1B1A2E), secondaryText = Color(0xFF53526A), ghostText = Color(0xFF7B7A93),
        hairline = Color(0xFFD5D3E6), accent = Color(0xFF5B63E6), onAccent = Color(0xFFFFFFFF),
        danger = Color(0xFFB3323E), shadowTone = Color(0xFFC8C5DE), isDark = false,
    )
    val PeriwinkleDark = TidePalette(
        id = "periwinkle", displayName = "Periwinkle",
        background = Color(0xFF0F0E1A), surface = Color(0xFF181729), surfaceSunken = Color(0xFF0A0912),
        ink = Color(0xFFECEBFA), secondaryText = Color(0xFFA6A4C2), ghostText = Color(0xFF767494),
        hairline = Color(0xFF2D2B45), accent = Color(0xFF9AA2FF), onAccent = Color(0xFF111229),
        danger = Color(0xFFFF8A95), shadowTone = Color(0xFF07060D), isDark = true,
    )

    val BubblegumLight = TidePalette(
        id = "bubblegum", displayName = "Bubblegum",
        background = Color(0xFFFCF4F7), surface = Color(0xFFFFFFFF), surfaceSunken = Color(0xFFF5E7ED),
        ink = Color(0xFF2A1520), secondaryText = Color(0xFF6A4858), ghostText = Color(0xFF8C6B7A),
        hairline = Color(0xFFE5CFD8), accent = Color(0xFFC43C77), onAccent = Color(0xFFFFFFFF),
        danger = Color(0xFFA82C2C), shadowTone = Color(0xFFD9B8C6), isDark = false,
    )
    val BubblegumDark = TidePalette(
        id = "bubblegum", displayName = "Bubblegum",
        background = Color(0xFF160C11), surface = Color(0xFF21131A), surfaceSunken = Color(0xFF0F080C),
        ink = Color(0xFFF9EDF2), secondaryText = Color(0xFFC29FAD), ghostText = Color(0xFF8D6C7A),
        hairline = Color(0xFF3A2430), accent = Color(0xFFF48BB9), onAccent = Color(0xFF240D18),
        danger = Color(0xFFFF8E8E), shadowTone = Color(0xFF0A0508), isDark = true,
    )

    val SeafoamLight = TidePalette(
        id = "seafoam", displayName = "Seafoam",
        background = Color(0xFFF1F8F6), surface = Color(0xFFFFFFFF), surfaceSunken = Color(0xFFE3F0EC),
        ink = Color(0xFF122622), secondaryText = Color(0xFF42615B), ghostText = Color(0xFF63827C),
        hairline = Color(0xFFC6DDD7), accent = Color(0xFF247A68), onAccent = Color(0xFFFFFFFF),
        danger = Color(0xFFAE362C), shadowTone = Color(0xFFB3CFC8), isDark = false,
    )
    val SeafoamDark = TidePalette(
        id = "seafoam", displayName = "Seafoam",
        background = Color(0xFF0A1513), surface = Color(0xFF12211E), surfaceSunken = Color(0xFF060E0D),
        ink = Color(0xFFE9F5F2), secondaryText = Color(0xFF97B8B0), ghostText = Color(0xFF688A82),
        hairline = Color(0xFF223A35), accent = Color(0xFF7AD6C2), onAccent = Color(0xFF0A1C18),
        danger = Color(0xFFFF8F85), shadowTone = Color(0xFF040908), isDark = true,
    )

    val PeachFizzLight = TidePalette(
        id = "peach_fizz", displayName = "Peach Fizz",
        background = Color(0xFFFCF6F1), surface = Color(0xFFFFFFFF), surfaceSunken = Color(0xFFF4E9E0),
        ink = Color(0xFF2C1A12), secondaryText = Color(0xFF6E5042), ghostText = Color(0xFF8C6E60),
        hairline = Color(0xFFE6D4C6), accent = Color(0xFFC05528), onAccent = Color(0xFFFFFFFF),
        danger = Color(0xFFA62929), shadowTone = Color(0xFFD9C0AE), isDark = false,
    )
    val PeachFizzDark = TidePalette(
        id = "peach_fizz", displayName = "Peach Fizz",
        background = Color(0xFF160F0B), surface = Color(0xFF221712), surfaceSunken = Color(0xFF0E0907),
        ink = Color(0xFFFAF0EA), secondaryText = Color(0xFFC7A898), ghostText = Color(0xFF917364),
        hairline = Color(0xFF3C2B22), accent = Color(0xFFF69B72), onAccent = Color(0xFF261209),
        danger = Color(0xFFFF8A8A), shadowTone = Color(0xFF0A0604), isDark = true,
    )

    val CartridgeLight = TidePalette(
        id = "cartridge", displayName = "Cartridge",
        background = Color(0xFFECF1E4), surface = Color(0xFFF7FAF2), surfaceSunken = Color(0xFFDFE8D4),
        ink = Color(0xFF1A2616), secondaryText = Color(0xFF475C40), ghostText = Color(0xFF617859),
        hairline = Color(0xFFC2D1B2), accent = Color(0xFF3A6A2C), onAccent = Color(0xFFFFFFFF),
        danger = Color(0xFFA32E24), shadowTone = Color(0xFFAEBF9C), isDark = false,
    )
    val CartridgeDark = TidePalette(
        id = "cartridge", displayName = "Cartridge",
        background = Color(0xFF0E140C), surface = Color(0xFF172014), surfaceSunken = Color(0xFF090D08),
        ink = Color(0xFFEBF3E6), secondaryText = Color(0xFFA0B896), ghostText = Color(0xFF708A66),
        hairline = Color(0xFF2A3A25), accent = Color(0xFF8FD476), onAccent = Color(0xFF0F1A0C),
        danger = Color(0xFFFF8F85), shadowTone = Color(0xFF050804), isDark = true,
    )

    val GrapeSodaLight = TidePalette(
        id = "grape_soda", displayName = "Grape Soda",
        background = Color(0xFFF7F2FA), surface = Color(0xFFFFFFFF), surfaceSunken = Color(0xFFECE3F2),
        ink = Color(0xFF22142B), secondaryText = Color(0xFF5D466D), ghostText = Color(0xFF7E688F),
        hairline = Color(0xFFD8CBE2), accent = Color(0xFF7A3CB8), onAccent = Color(0xFFFFFFFF),
        danger = Color(0xFFB02C3D), shadowTone = Color(0xFFC7B5D4), isDark = false,
    )
    val GrapeSodaDark = TidePalette(
        id = "grape_soda", displayName = "Grape Soda",
        background = Color(0xFF120B17), surface = Color(0xFF1D1325), surfaceSunken = Color(0xFF0B070E),
        ink = Color(0xFFF2EAF7), secondaryText = Color(0xFFB49EC4), ghostText = Color(0xFF816D91),
        hairline = Color(0xFF332340), accent = Color(0xFFC695F5), onAccent = Color(0xFF1D0E2B),
        danger = Color(0xFFFF8A98), shadowTone = Color(0xFF07040A), isDark = true,
    )

    val MonoPixelLight = TidePalette(
        id = "mono_pixel", displayName = "Mono Pixel",
        background = Color(0xFFF4F4F4), surface = Color(0xFFFFFFFF), surfaceSunken = Color(0xFFE8E8E8),
        ink = Color(0xFF111111), secondaryText = Color(0xFF525252), ghostText = Color(0xFF767676),
        hairline = Color(0xFFD0D0D0), accent = Color(0xFF111111), onAccent = Color(0xFFFFFFFF),
        danger = Color(0xFFA62626), shadowTone = Color(0xFFBDBDBD), isDark = false,
    )
    val MonoPixelDark = TidePalette(
        id = "mono_pixel", displayName = "Mono Pixel",
        background = Color(0xFF0D0D0D), surface = Color(0xFF171717), surfaceSunken = Color(0xFF080808),
        ink = Color(0xFFF2F2F2), secondaryText = Color(0xFFABABAB), ghostText = Color(0xFF7A7A7A),
        hairline = Color(0xFF303030), accent = Color(0xFFF2F2F2), onAccent = Color(0xFF0D0D0D),
        danger = Color(0xFFFF8A8A), shadowTone = Color(0xFF040404), isDark = true,
    )

    // Backwards-compatible default aliases
    val Light = PeriwinkleLight
    val Dark = PeriwinkleDark

    fun resolve(id: PixelPaletteId, isDark: Boolean): TidePalette = when (id) {
        PixelPaletteId.PERIWINKLE -> if (isDark) PeriwinkleDark else PeriwinkleLight
        PixelPaletteId.BUBBLEGUM -> if (isDark) BubblegumDark else BubblegumLight
        PixelPaletteId.SEAFOAM -> if (isDark) SeafoamDark else SeafoamLight
        PixelPaletteId.PEACH_FIZZ -> if (isDark) PeachFizzDark else PeachFizzLight
        PixelPaletteId.CARTRIDGE -> if (isDark) CartridgeDark else CartridgeLight
        PixelPaletteId.GRAPE_SODA -> if (isDark) GrapeSodaDark else GrapeSodaLight
        PixelPaletteId.MONO_PIXEL -> if (isDark) MonoPixelDark else MonoPixelLight
    }

    val allLight: List<TidePalette> = listOf(
        PeriwinkleLight, BubblegumLight, SeafoamLight, PeachFizzLight, CartridgeLight, GrapeSodaLight, MonoPixelLight
    )
    val allDark: List<TidePalette> = listOf(
        PeriwinkleDark, BubblegumDark, SeafoamDark, PeachFizzDark, CartridgeDark, GrapeSodaDark, MonoPixelDark
    )
}

val LocalTidePalette = staticCompositionLocalOf { Palette.PeriwinkleLight }
