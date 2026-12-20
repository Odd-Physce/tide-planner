package com.tide.app.core.designsystem

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Strict Soft Pixel spacing scale (multiples of 2dp pixel unit).
 */
object TideSpacing {
    val s4 = 4.dp
    val s8 = 8.dp
    val s12 = 12.dp
    val s16 = 16.dp
    val s24 = 24.dp
    val s32 = 32.dp

    val xs = s4
    val sm = s8
    val md = s16
    val lg = s24
    val xl = s32
    val xxl = 48.dp

    val marginCompact = 20.dp
    val marginWide = 24.dp
    val maxCenteredWidth = 640.dp

    val touchTarget = 48.dp
    val topBarHeight = 56.dp
    val bottomBarHeight = 64.dp
    val fabSize = 56.dp
    val minRowHeight = 56.dp
    val frostedButtonSize = 40.dp
    val borderWidth = 2.dp // Exactly 1 logical pixel = 2dp
    val taskTextInset = 56.dp

    fun horizontalMargin(isWide: Boolean): Dp = if (isWide) marginWide else marginCompact
}

val PixelCardShape = PixelCornerShape(stepDp = PIXEL_UNIT, steps = 2)
val PixelPillShape = PixelCornerShape(stepDp = PIXEL_UNIT, steps = 2)
val PixelSheetShape = PixelCornerShape(stepDp = PIXEL_UNIT, steps = 3, topOnly = true)
val PixelSmallShape = PixelCornerShape(stepDp = PIXEL_UNIT, steps = 1)

val PillShape = PixelPillShape
val ContainerShape = PixelCardShape
val SheetShape = PixelSheetShape

// Material3 Shapes requires CornerBasedShape; TIDE composables use PixelCornerShape directly.
val TideShapes = Shapes(
    small = CutCornerShape(2.dp),
    medium = CutCornerShape(4.dp),
    large = CutCornerShape(4.dp),
    extraLarge = CutCornerShape(topStart = 6.dp, topEnd = 6.dp),
)
