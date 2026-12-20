# TIDE — Soft Pixel Design System

TIDE v1.2 uses the **Soft Pixel** identity: calm, minimal, warm, and unmistakably pixelated. Pixels appear in typography, icons, notched corners, checkboxes, stepped animation timing, and Pip (our optional 16×16 hermit crab mascot).

## Foundations
- **Pixel grid**: `1 logical pixel = 2dp` (`PIXEL_UNIT = 2.dp`). Spacing scale: `4, 8, 12, 16, 24, 32dp`. Screen margins: `20dp` phones, `24dp` tablets.
- **Notched corners**: `PixelCornerShape(stepDp = 2.dp, steps = 2)` builds stepped corners from straight segments with no curves (`PixelSmallShape`, `PixelCardShape`, `PixelPillShape`, `PixelSheetShape`).
- **Borders & shadows**: `2dp` (`1px`) solid borders, zero blur/gradients/soft shadows. Raised elements use a solid `2dp` offset shadow (`Modifier.pixelHardShadow`) that disappears ("sinks") on press.
- **Crispness**: Canvas drawings snap to integer device pixels via `pixelSnap`.
- **Fonts**:
  - Headings & body: **Pixelify Sans** (Regular, Medium, SemiBold, Bold), bundled locally.
  - Micro labels (≥ 11sp, uppercase): **Silkscreen** (Regular, Bold), bundled locally.
  - Automatic system fallback for scripts outside Latin pixel coverage (Devanagari, Telugu, Arabic, CJK).
  - Accessibility toggle: **Settings → Appearance → Readable font** swaps all roles to **Inter**.
- **Motion**: `steppedEasing(steps)` quantizes progress into 6–10 discrete frames (200–300ms). Respects system reduce-motion.
- **Dither**: 2-tone checkerboard dither (`drawCheckerDither`) used only for modal scrims.
- **Haptics & Sound**: Haptic ticks for checks and week steps. Optional soft chip-tune blips (`PixelSound`, off by default, follows system volume & silent mode).

## Palettes
All tokens live in `app/src/main/kotlin/com/tide/app/core/designsystem/Palette.kt`:
`background`, `surface`, `surfaceSunken`, `ink`, `secondaryText`, `ghostText`, `hairline`, `accent`, `onAccent`, `danger`, `shadowTone`.

Included palettes (light + dark, all WCAG contrast-checked in `PaletteContrastTest`):
1. **Periwinkle** (default)
2. **Bubblegum**
3. **Seafoam**
4. **Peach Fizz**
5. **Cartridge**
6. **Grape Soda**
7. **Mono Pixel**

Contrast floors enforced in CI:
- `ink / background` ≥ **7.0:1**
- `secondaryText / background` and `surface` ≥ **4.5:1**
- `ghostText / background` and `surface` ≥ **3.0:1**
- `accent / background` and `surface` ≥ **3.0:1**
- `onAccent / accent` ≥ **4.5:1**
- `danger / background` and `surface` ≥ **4.5:1**

### Adding a new palette
1. Add an entry to `PixelPaletteId` in `Palette.kt`.
2. Create `Light<Name>` and `Dark<Name>` `TidePalette` instances using `Palette.build(...)`.
3. Register them in `Palette.allLight`, `Palette.allDark`, and `Palette.resolve(...)`.
4. Run `:app:testDebugUnitTest` to verify every WCAG contrast floor passes.

## Pixel Icons & Mascot
- **12×12 icons**: Defined as bitmask string lists in `PixelIcons.kt` (`PixelIconName` enum) and rendered with `PixelIcon(name, tint, size)`.
  - To add an icon: append a `PixelIconName` entry with exactly 12 strings of 12 chars (`#` = filled, `.` = empty) and add it to `listChoices` if intended for task lists.
- **Pip mascot**: 16×16 hermit crab sprite (`IDLE`, `BLINK`, `CELEBRATE`) in `PixelMascot.kt`. Shown only in empty states, onboarding, and Settings → About. Toggleable via **Settings → Appearance → Show Pip**.

## Shared Components
- `PixelScaffold` / `Scaffold` with explicit `statusBars + displayCutout` and `navigationBars + displayCutout + imePadding`
- `PixelTopBar` (56dp, 32sp left title, single `MORE` icon)
- `PixelBottomNav` (4 tabs, pixel icons + Silkscreen labels + 3-block accent underline)
- `PixelCaptureField` (52dp notched container, `>` accent prompt, 500ms blinking block cursor, send appears with text)
- `PixelCheckbox` / `TideCircleCheckbox` (24dp notched square, accent fill + pixel check + 4-pixel pop burst)
- `PixelChip`, `PixelSegmentedControl`, `PixelSheet` (notched top corners, 3-pixel handle, dither scrim, pinned footer), `PixelDialog`, `PixelSnackbar`, `PixelEmptyState`
