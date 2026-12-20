package com.tide.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

enum class PipFrame {
    IDLE,
    BLINK,
    CELEBRATE,
}

/**
 * Pip: 16x16 pixel hermit crab mascot.
 * Legend:
 *  'S' = shell (accent)
 *  'D' = shell shade (secondaryText)
 *  'B' = crab body / legs (ink)
 *  'E' = eye highlight (surface)
 */
object PipSprites {
    val IDLE: List<String> = listOf(
        "................",
        "......####......",
        ".....#SSSS#.....",
        "....#SSDDSS#....",
        "...#SSSSDDSS#...",
        "..#SSDDSSSSSS#..",
        "..#SSSSSSSSSS#..",
        "...#BBBBBBBB#...",
        "..#BB#E##E#BB#..",
        ".#BB#BBBBBB#BB#.",
        ".#B.#BBBBBB#.B#.",
        "....#B.##.B#....",
        "...#B..##..B#...",
        "...##..##..##...",
        "................",
        "................",
    )

    val BLINK: List<String> = listOf(
        "................",
        "......####......",
        ".....#SSSS#.....",
        "....#SSDDSS#....",
        "...#SSSSDDSS#...",
        "..#SSDDSSSSSS#..",
        "..#SSSSSSSSSS#..",
        "...#BBBBBBBB#...",
        "..#BB######BB#..",
        ".#BB#BBBBBB#BB#.",
        ".#B.#BBBBBB#.B#.",
        "....#B.##.B#....",
        "...#B..##..B#...",
        "...##..##..##...",
        "................",
        "................",
    )

    val CELEBRATE: List<String> = listOf(
        "..#..........#..",
        ".#B#..####..#B#.",
        "..#..#SSSS#..#..",
        "....#SSDDSS#....",
        "...#SSSSDDSS#...",
        "..#SSDDSSSSSS#..",
        "..#SSSSSSSSSS#..",
        "...#BBBBBBBB#...",
        "..#BB#E##E#BB#..",
        "..#B#BBBBBB#B#..",
        "....#BBBBBB#....",
        "...#B..##..B#...",
        "..#B...##...B#..",
        "..##...##...##..",
        "................",
        "................",
    )

    fun maskFor(frame: PipFrame): List<String> = when (frame) {
        PipFrame.IDLE -> IDLE
        PipFrame.BLINK -> BLINK
        PipFrame.CELEBRATE -> CELEBRATE
    }
}

@Composable
fun PipMascot(
    modifier: Modifier = Modifier,
    frame: PipFrame = PipFrame.IDLE,
    animateIdle: Boolean = true,
    size: Dp = 48.dp,
) {
    val colors = TideThemeTokens.colors
    val reduceMotion = TideThemeTokens.reduceMotion
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(animateIdle, reduceMotion, frame) {
        if (animateIdle && !reduceMotion && frame == PipFrame.IDLE) {
            while (true) {
                delay(2400L)
                tick = 1 // blink
                delay(220L)
                tick = 0 // idle
            }
        } else {
            tick = 0
        }
    }

    val activeFrame = when {
        frame == PipFrame.CELEBRATE -> PipFrame.CELEBRATE
        frame == PipFrame.BLINK || tick == 1 -> PipFrame.BLINK
        else -> PipFrame.IDLE
    }
    val mask = remember(activeFrame) { PipSprites.maskFor(activeFrame) }

    Canvas(modifier = modifier.size(size)) {
        val cell = pixelSnap(this.size.minDimension / 16f).coerceAtLeast(1f)
        mask.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch ->
                val color: Color? = when (ch) {
                    'S' -> colors.accent
                    'D' -> colors.secondaryText
                    'B' -> colors.ink
                    'E' -> colors.surface
                    '#' -> colors.ink
                    else -> null
                }
                if (color != null) {
                    drawRect(
                        color = color,
                        topLeft = Offset(pixelSnap(x * cell), pixelSnap(y * cell)),
                        size = Size(cell, cell),
                    )
                }
            }
        }
    }
}
