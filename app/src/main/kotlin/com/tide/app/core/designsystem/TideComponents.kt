package com.tide.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tide.parser.Priority

/**
 * Pixel icon button: notched square container with 2dp (1 logical pixel) border and hard offset shadow.
 * Pressing sinks the button cleanly by removing the offset shadow.
 */
@Composable
fun FrostedIconButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pixelIcon: PixelIconName? = null,
    size: Dp = TideSpacing.frostedButtonSize,
    tint: Color = TideThemeTokens.colors.ink,
    filledAccent: Boolean = false,
) {
    val colors = TideThemeTokens.colors
    val haptics = TideThemeTokens.haptics
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val bgColor = if (filledAccent) colors.accent else colors.surface
    val effectiveTint = if (filledAccent) colors.onAccent else tint
    val borderColor = if (filledAccent) colors.ink else colors.hairline

    Box(
        modifier = modifier
            .size(maxOf(size, TideSpacing.touchTarget))
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
            ) {
                haptics.softTap()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .pixelHardShadow(colors.shadowTone, PIXEL_UNIT, pressed = pressed)
                .clip(PixelSmallShape)
                .background(bgColor)
                .border(TideSpacing.borderWidth, borderColor, PixelSmallShape),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(
                name = pixelIcon ?: inferPixelIcon(iconRes),
                tint = effectiveTint,
                size = 20.dp,
            )
        }
    }
}

private fun inferPixelIcon(resId: Int): PixelIconName = when (resId) {
    com.tide.app.R.drawable.ic_tide_plus -> PixelIconName.PLUS
    com.tide.app.R.drawable.ic_tide_more -> PixelIconName.MORE
    com.tide.app.R.drawable.ic_tide_search -> PixelIconName.SEARCH
    com.tide.app.R.drawable.ic_tide_check -> PixelIconName.CHECK
    com.tide.app.R.drawable.ic_tide_chevron_left -> PixelIconName.CHEVRON_LEFT
    com.tide.app.R.drawable.ic_tide_chevron_right -> PixelIconName.CHEVRON_RIGHT
    com.tide.app.R.drawable.ic_tide_chevron_down -> PixelIconName.CHEVRON_DOWN
    com.tide.app.R.drawable.ic_tide_settings -> PixelIconName.SETTINGS
    com.tide.app.R.drawable.ic_tide_inbox -> PixelIconName.INBOX
    com.tide.app.R.drawable.ic_tide_bell -> PixelIconName.BELL
    com.tide.app.R.drawable.ic_tide_trash -> PixelIconName.TRASH
    com.tide.app.R.drawable.ic_tide_pin -> PixelIconName.PIN
    com.tide.app.R.drawable.ic_tide_send -> PixelIconName.SEND
    com.tide.app.R.drawable.ic_tide_close -> PixelIconName.CLOSE
    com.tide.app.R.drawable.ic_tide_repeat -> PixelIconName.REPEAT
    com.tide.app.R.drawable.ic_tide_clock -> PixelIconName.CLOCK
    com.tide.app.R.drawable.ic_tide_calendar -> PixelIconName.CALENDAR
    com.tide.app.R.drawable.ic_tide_notes -> PixelIconName.NOTES
    com.tide.app.R.drawable.ic_tide_tasks -> PixelIconName.TASKS
    else -> PixelIconName.WEEK
}

/**
 * 24dp notched square pixel checkbox.
 * On complete: fills accent with a crisp pixel check + 4-pixel pop burst + haptic + optional blip.
 */
@Composable
fun TideCircleCheckbox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescriptionText: String = "Toggle completion",
    circleSize: Dp = 24.dp,
) {
    val colors = TideThemeTokens.colors
    val reduceMotion = TideThemeTokens.reduceMotion
    val haptics = TideThemeTokens.haptics
    val chipSound = TideThemeTokens.chipSoundEnabled
    val context = LocalContext.current

    val popProgress = remember { Animatable(0f) }

    LaunchedEffect(checked) {
        if (checked && !reduceMotion) {
            popProgress.snapTo(0f)
            popProgress.animateTo(1f, tween(durationMillis = 220, easing = steppedEasing(6)))
            popProgress.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .size(TideSpacing.touchTarget)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox,
            ) {
                haptics.checkTick()
                if (!checked) PixelSound.playPop(context, chipSound)
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(circleSize + 10.dp)) {
            val boxPx = pixelSnap(circleSize.toPx())
            val startX = pixelSnap((size.width - boxPx) / 2f)
            val startY = pixelSnap((size.height - boxPx) / 2f)
            val unit = pixelSnap(PIXEL_UNIT.toPx()).coerceAtLeast(2f)

            // Hard 1-pixel border notched square
            val fill = if (checked) colors.accent else colors.surface
            drawRect(fill, Offset(startX + unit, startY), Size(boxPx - unit * 2, boxPx))
            drawRect(fill, Offset(startX, startY + unit), Size(boxPx, boxPx - unit * 2))

            // 1-pixel stepped border segments
            val border = if (checked) colors.accent else colors.ink
            drawRect(border, Offset(startX + unit, startY), Size(boxPx - unit * 2, unit))
            drawRect(border, Offset(startX + unit, startY + boxPx - unit), Size(boxPx - unit * 2, unit))
            drawRect(border, Offset(startX, startY + unit), Size(unit, boxPx - unit * 2))
            drawRect(border, Offset(startX + boxPx - unit, startY + unit), Size(unit, boxPx - unit * 2))

            if (checked) {
                val cell = pixelSnap((boxPx - unit * 2) / 10f).coerceAtLeast(1f)
                val checkOrigin = Offset(startX + unit, startY + unit)
                val checkMask = listOf(
                    "..........",
                    "........##",
                    ".......##.",
                    "......##..",
                    ".#...##...",
                    ".##.##....",
                    "..###.....",
                    "...#......",
                    "..........",
                    "..........",
                )
                drawPixelMask(checkMask, colors.onAccent, checkOrigin, cell)
            }

            // 4-pixel burst pop animation on check
            val p = popProgress.value
            if (p > 0f && p < 1f) {
                val dist = unit * (1f + p * 2.5f)
                val dotSize = Size(unit, unit)
                drawRect(colors.accent, Offset(startX - dist, startY - dist), dotSize)
                drawRect(colors.accent, Offset(startX + boxPx + dist - unit, startY - dist), dotSize)
                drawRect(colors.accent, Offset(startX - dist, startY + boxPx + dist - unit), dotSize)
                drawRect(colors.accent, Offset(startX + boxPx + dist - unit, startY + boxPx + dist - unit), dotSize)
            }
        }
    }
}

/** Dashed pixel square ghost box for inline "add reminder" rows. */
@Composable
fun GhostDashedCircle(
    modifier: Modifier = Modifier,
    circleSize: Dp = 24.dp,
) {
    val ghost = TideThemeTokens.colors.ghostText
    Box(
        modifier = modifier.size(TideSpacing.touchTarget),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(circleSize)) {
            val u = pixelSnap(PIXEL_UNIT.toPx()).coerceAtLeast(2f)
            val w = size.width
            val h = size.height
            drawRect(ghost, Offset(u, 0f), Size(u * 2, u))
            drawRect(ghost, Offset(w - u * 3, 0f), Size(u * 2, u))
            drawRect(ghost, Offset(u, h - u), Size(u * 2, u))
            drawRect(ghost, Offset(w - u * 3, h - u), Size(u * 2, u))
            drawRect(ghost, Offset(0f, u), Size(u, u * 2))
            drawRect(ghost, Offset(0f, h - u * 3), Size(u, u * 2))
            drawRect(ghost, Offset(w - u, u), Size(u, u * 2))
            drawRect(ghost, Offset(w - u, h - u * 3), Size(u, u * 2))
        }
    }
}

@Composable
fun MonochromeTaskRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalMargin: Dp = TideSpacing.marginCompact,
    subtitleParts: List<String> = emptyList(),
    isOverdue: Boolean = false,
    priority: Priority = Priority.NONE,
    showDivider: Boolean = true,
) {
    val colors = TideThemeTokens.colors
    val reduceMotion = TideThemeTokens.reduceMotion
    val titleColor by animateColorAsState(
        targetValue = if (checked) colors.secondaryText else colors.ink,
        animationSpec = TideMotion.easeTween(TideMotion.DefaultMs, reduceMotion),
        label = "pixelTaskTitle",
    )

    val bangMarks = when (priority) {
        Priority.LOW -> "!"
        Priority.MEDIUM -> "!!"
        Priority.HIGH -> "!!!"
        Priority.NONE -> ""
    }
    val hasSubtitle = isOverdue || subtitleParts.any { it.isNotBlank() } || bangMarks.isNotEmpty()
    val startPad = (horizontalMargin - 12.dp).coerceAtLeast(4.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.minRowHeight)
                .clickable(onClick = onClick)
                .padding(start = startPad, end = horizontalMargin, top = TideSpacing.s4, bottom = TideSpacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TideCircleCheckbox(
                checked = checked,
                onToggle = onToggle,
                contentDescriptionText = if (checked) "Mark $title incomplete" else "Complete $title",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = TideSpacing.s4),
                verticalArrangement = Arrangement.spacedBy(TideSpacing.s4),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasSubtitle) {
                    val annotated = buildAnnotatedString {
                        if (isOverdue) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.danger)) {
                                append("OVERDUE")
                            }
                            if (subtitleParts.any { it.isNotBlank() }) append("  ")
                        }
                        append(subtitleParts.filter { it.isNotBlank() }.joinToString("  "))
                        if (bangMarks.isNotEmpty()) {
                            if (length > 0) append("  ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.ink)) {
                                append(bangMarks)
                            }
                        }
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = startPad + TideSpacing.touchTarget),
                thickness = TideSpacing.borderWidth,
                color = colors.hairline,
            )
        }
    }
}

@Composable
fun WeekDayHeaderRow(
    dayName: String,
    dateLabel: String,
    isToday: Boolean,
    isExpanded: Boolean,
    itemCount: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalMargin: Dp = TideSpacing.marginCompact,
) {
    val colors = TideThemeTokens.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.minRowHeight)
                .clickable(onClick = onToggle)
                .padding(horizontal = horizontalMargin, vertical = TideSpacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isToday) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(colors.accent),
                )
                Spacer(modifier = Modifier.width(TideSpacing.s8))
            }
            Text(
                text = dayName,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(TideSpacing.s8))
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (itemCount > 0 && !isExpanded) {
                Text(
                    text = itemCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(end = TideSpacing.s8),
                )
            }
            PixelIcon(
                name = if (isExpanded) PixelIconName.CHEVRON_DOWN else PixelIconName.CHEVRON_RIGHT,
                tint = colors.secondaryText,
                size = 18.dp,
            )
        }
        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
    }
}

@Composable
fun PixelChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = TideThemeTokens.colors
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(PixelSmallShape).clickable(onClick = onClick) else Modifier
        ),
        shape = PixelSmallShape,
        color = if (selected) colors.accent else colors.surface,
        border = BorderStroke(TideSpacing.borderWidth, if (selected) colors.ink else colors.hairline),
        shadowElevation = 0.dp,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onAccent else colors.ink,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = TideSpacing.s12, vertical = 6.dp),
        )
    }
}

@Composable
fun <T> PixelSegmentedControl(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = TideThemeTokens.colors
    val haptics = TideThemeTokens.haptics
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(PixelSmallShape)
            .background(colors.surfaceSunken)
            .border(TideSpacing.borderWidth, colors.hairline, PixelSmallShape)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selectedOption
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(PixelSmallShape)
                    .background(if (isSelected) colors.surface else Color.Transparent)
                    .then(
                        if (isSelected) Modifier.border(TideSpacing.borderWidth, colors.ink, PixelSmallShape)
                        else Modifier
                    )
                    .clickable {
                        if (!isSelected) {
                            haptics.softTap()
                            onOptionSelected(option)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) colors.ink else colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun TidePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = TideThemeTokens.colors
    val haptics = TideThemeTokens.haptics
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .heightIn(min = TideSpacing.touchTarget)
            .pixelHardShadow(colors.shadowTone, PIXEL_UNIT, pressed = pressed || !enabled)
            .clip(PixelSmallShape)
            .background(if (enabled) colors.accent else colors.surfaceSunken)
            .border(TideSpacing.borderWidth, if (enabled) colors.ink else colors.hairline, PixelSmallShape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button) {
                haptics.confirmSave()
                onClick()
            }
            .padding(horizontal = TideSpacing.s24, vertical = TideSpacing.s12),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (enabled) colors.onAccent else colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TideSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = TideThemeTokens.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .heightIn(min = TideSpacing.touchTarget)
            .pixelHardShadow(colors.shadowTone, PIXEL_UNIT, pressed = pressed || !enabled)
            .clip(PixelSmallShape)
            .background(colors.surface)
            .border(TideSpacing.borderWidth, colors.hairline, PixelSmallShape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = TideSpacing.s12),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) colors.ink else colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TideTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = TideThemeTokens.colors.accent,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = TideSpacing.touchTarget),
        colors = ButtonDefaults.textButtonColors(contentColor = color),
        shape = PixelSmallShape,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PixelEmptyState(
    message: String,
    modifier: Modifier = Modifier,
    mascotFrame: PipFrame = PipFrame.IDLE,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = TideThemeTokens.colors
    val showPip = TideThemeTokens.showPip
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TideSpacing.s24, vertical = TideSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (showPip) {
            PipMascot(frame = mascotFrame, size = 56.dp)
            Spacer(modifier = Modifier.height(TideSpacing.s12))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(TideSpacing.s16))
            TideSecondaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun TidePlainEmptyText(
    message: String,
    modifier: Modifier = Modifier,
) = PixelEmptyState(message = message, modifier = modifier)

@Composable
fun TideBackIcon(tint: Color = TideThemeTokens.colors.ink, onClick: () -> Unit) {
    FrostedIconButton(
        iconRes = com.tide.app.R.drawable.ic_tide_chevron_left,
        pixelIcon = PixelIconName.CHEVRON_LEFT,
        contentDescription = "Back",
        onClick = onClick,
        tint = tint,
    )
}
