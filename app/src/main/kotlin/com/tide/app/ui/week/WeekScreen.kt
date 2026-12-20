package com.tide.app.ui.week

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tide.app.core.designsystem.MonochromeTaskRow
import com.tide.app.core.designsystem.PIXEL_UNIT
import com.tide.app.core.designsystem.PixelEmptyState
import com.tide.app.core.designsystem.PixelPillShape
import com.tide.app.core.designsystem.PixelSmallShape
import com.tide.app.core.designsystem.PixelSound
import com.tide.app.core.designsystem.TideMotion
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.designsystem.WeekDayHeaderRow
import com.tide.app.core.designsystem.pixelHardShadow
import com.tide.app.core.designsystem.steppedEasing
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.LaunchedEffect
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.time.DateTimeFormatters
import com.tide.app.ui.capture.InlineAddReminderRow
import java.time.LocalDate
import kotlin.math.roundToInt

const val WEEK_CENTER_PAGE = 500
const val WEEK_TOTAL_PAGES = 1000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekScreen(
    state: WeekUiState,
    pagerState: PagerState,
    contentPadding: PaddingValues,
    horizontalMargin: Dp,
    onToggleDay: (LocalDate) -> Unit,
    onToggleComplete: (TideItem) -> Unit,
    onEditItem: (TideItem) -> Unit,
    onCommitInlineItem: (TideItem) -> Unit,
    onCommitInlineNote: (TideNote) -> Unit,
    onRescheduleItem: (Long, LocalDate) -> Unit,
    onDeleteItem: (TideItem) -> Unit,
    onOpenNote: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TideThemeTokens.colors
    val haptics = TideThemeTokens.haptics
    val reduceMotion = TideThemeTokens.reduceMotion
    val chipSound = TideThemeTokens.chipSoundEnabled
    val context = LocalContext.current
    val use24Hour = DateTimeFormatters.use24Hour(context, state.settings.timeFormat)

    // Stepped tick / blip when user swipes between weeks
    var lastSettledPage by remember { mutableStateOf(pagerState.currentPage) }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != lastSettledPage) {
            lastSettledPage = pagerState.currentPage
            haptics.softTap()
            PixelSound.playStep(context, chipSound)
        }
    }

    // At most one inline add field open at a time across the week
    var activeInlineDate by remember { mutableStateOf<LocalDate?>(null) }

    // Long-press drag-to-reschedule state
    var draggedItem by remember { mutableStateOf<TideItem?>(null) }
    var dragPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var hoveredTargetDate by remember { mutableStateOf<LocalDate?>(null) }
    val dayHeaderBounds = remember { mutableStateMapOf<LocalDate, Rect>() }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = draggedItem == null,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val offsetWeeks = (page - WEEK_CENTER_PAGE).toLong()
            val weekStart = state.currentWeekStart.plusWeeks(offsetWeeks)
            val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
            ) {
                // 7-tile Pixel Week Strip (navigation only: tap a tile to expand/jump)
                item(key = "week_strip_$weekStart", contentType = "week_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.background)
                            .padding(horizontal = horizontalMargin, vertical = TideSpacing.s12),
                        horizontalArrangement = Arrangement.spacedBy(TideSpacing.s4),
                    ) {
                        weekDays.forEach { stripDate ->
                            val tileIsToday = stripDate == state.today
                            val tileIsSelected = stripDate == state.expandedDate
                            val tileHasItems = state.itemsForDate(stripDate).any { !it.completed }
                            val bg = if (tileIsToday) colors.accent else colors.surface
                            val fg = if (tileIsToday) colors.onAccent else colors.ink
                            val border = when {
                                tileIsSelected -> colors.ink
                                tileIsToday -> colors.ink
                                else -> colors.hairline
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .then(
                                        if (tileIsToday || tileIsSelected) {
                                            Modifier.pixelHardShadow(colors.shadowTone, PIXEL_UNIT)
                                        } else Modifier
                                    )
                                    .clip(PixelSmallShape)
                                    .background(bg)
                                    .border(TideSpacing.borderWidth, border, PixelSmallShape)
                                    .semantics {
                                        contentDescription = DateTimeFormatters.formatDayDate(stripDate)
                                    }
                                    .clickable {
                                        haptics.softTap()
                                        if (activeInlineDate != null && activeInlineDate != stripDate) {
                                            activeInlineDate = null
                                        }
                                        onToggleDay(stripDate)
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = DateTimeFormatters.formatDayShortName(stripDate).take(1).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (tileIsToday) colors.onAccent else colors.secondaryText,
                                    maxLines = 1,
                                )
                                Text(
                                    text = stripDate.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = fg,
                                    maxLines = 1,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .background(
                                            when {
                                                !tileHasItems -> androidx.compose.ui.graphics.Color.Transparent
                                                tileIsToday -> colors.onAccent
                                                else -> colors.accent
                                            }
                                        ),
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                }

                weekDays.forEach { date ->
                    val items = state.itemsForDate(date)
                    val notes = state.notesForDate(date)
                    val isExpanded = state.expandedDate == date
                    val isToday = date == state.today
                    val isDropTarget = hoveredTargetDate == date && draggedItem != null

                    item(key = "day_header_$date", contentType = "day_header") {
                        WeekDayHeaderRow(
                            dayName = DateTimeFormatters.formatDayShortName(date),
                            dateLabel = DateTimeFormatters.formatDayDate(date),
                            isToday = isToday,
                            isExpanded = isExpanded,
                            itemCount = items.count { !it.completed },
                            horizontalMargin = horizontalMargin,
                            onToggle = {
                                if (activeInlineDate != null && activeInlineDate != date) {
                                    activeInlineDate = null
                                }
                                onToggleDay(date)
                            },
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    dayHeaderBounds[date] = coords.boundsInRoot()
                                }
                                .then(
                                    if (isDropTarget) Modifier.background(colors.surface) else Modifier
                                ),
                        )
                    }

                    item(key = "day_body_$date", contentType = "day_body") {
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = fadeIn(
                                androidx.compose.animation.core.tween(
                                    if (reduceMotion) 0 else TideMotion.DefaultMs,
                                    easing = steppedEasing(6),
                                )
                            ) + expandVertically(
                                androidx.compose.animation.core.tween(
                                    if (reduceMotion) 0 else TideMotion.ExpandMs,
                                    easing = steppedEasing(6),
                                )
                            ),
                            exit = fadeOut(
                                androidx.compose.animation.core.tween(
                                    if (reduceMotion) 0 else TideMotion.FastMs,
                                    easing = steppedEasing(6),
                                )
                            ) + shrinkVertically(
                                androidx.compose.animation.core.tween(
                                    if (reduceMotion) 0 else TideMotion.ExpandMs,
                                    easing = steppedEasing(6),
                                )
                            ),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (items.isEmpty() && notes.isEmpty()) {
                                    PixelEmptyState(
                                        message = "nothing planned. enjoy the tide.",
                                        modifier = Modifier.padding(vertical = TideSpacing.s16),
                                    )
                                    HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                                }
                                items.forEach { item ->
                                    val listName = item.listId?.let { state.listNamesById[it] } ?: "Inbox"
                                    val timePart = if (!item.isAllDay && item.dueTime != null) {
                                        DateTimeFormatters.formatCompactTime(item.dueTime, use24Hour)
                                    } else ""
                                    val subtitle = listOf(listName, timePart).filter { it.isNotBlank() }
                                    val isOverdue = !item.completed && item.dueDate != null && item.dueDate.isBefore(state.today)

                                    val dismissState = rememberSwipeToDismissBoxState()
                                    SwipeToDismissBox(
                                        state = dismissState,
                                        backgroundContent = {
                                            val dir = dismissState.dismissDirection
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(colors.surface)
                                                    .padding(horizontal = horizontalMargin),
                                                contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                                    Alignment.CenterStart
                                                } else {
                                                    Alignment.CenterEnd
                                                },
                                            ) {
                                                Text(
                                                    text = if (dir == SwipeToDismissBoxValue.StartToEnd) "Done" else "Delete",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (dir == SwipeToDismissBoxValue.StartToEnd) colors.accent else colors.danger,
                                                )
                                            }
                                        },
                                        onDismiss = { value ->
                                            when (value) {
                                                SwipeToDismissBoxValue.StartToEnd -> {
                                                    haptics.checkTick()
                                                    onToggleComplete(item)
                                                }
                                                SwipeToDismissBoxValue.EndToStart -> onDeleteItem(item)
                                                SwipeToDismissBoxValue.Settled -> Unit
                                            }
                                        },
                                        modifier = Modifier.pointerInput(item.id, date) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { start ->
                                                    haptics.pinTick()
                                                    draggedItem = item
                                                    val origin = dayHeaderBounds[date]?.topLeft ?: Offset.Zero
                                                    dragPositionInRoot = origin + start
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragPositionInRoot += dragAmount
                                                    hoveredTargetDate = dayHeaderBounds.entries
                                                        .firstOrNull { (_, bounds) ->
                                                            dragPositionInRoot.y in bounds.top..bounds.bottom
                                                        }?.key
                                                },
                                                onDragEnd = {
                                                    val target = hoveredTargetDate
                                                    val dragging = draggedItem
                                                    if (target != null && dragging != null && target != dragging.dueDate) {
                                                        haptics.confirmSave()
                                                        onRescheduleItem(dragging.id, target)
                                                    }
                                                    draggedItem = null
                                                    hoveredTargetDate = null
                                                },
                                                onDragCancel = {
                                                    draggedItem = null
                                                    hoveredTargetDate = null
                                                },
                                            )
                                        },
                                    ) {
                                        MonochromeTaskRow(
                                            title = item.title,
                                            checked = item.completed,
                                            onToggle = { onToggleComplete(item) },
                                            onClick = { onEditItem(item) },
                                            horizontalMargin = horizontalMargin,
                                            subtitleParts = subtitle,
                                            isOverdue = isOverdue,
                                            priority = item.priority,
                                            showDivider = true,
                                        )
                                    }
                                }

                                // Linked note rows (if any)
                                notes.forEach { note ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = TideSpacing.touchTarget)
                                            .clickable { onOpenNote(note.id) }
                                            .padding(
                                                start = (horizontalMargin - 12.dp).coerceAtLeast(4.dp) + TideSpacing.touchTarget,
                                                end = horizontalMargin,
                                                top = TideSpacing.s8,
                                                bottom = TideSpacing.s8,
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = note.title.ifBlank { "Untitled note" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "Note",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.ghostText,
                                        )
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(
                                            start = (horizontalMargin - 12.dp).coerceAtLeast(4.dp) + TideSpacing.touchTarget
                                        ),
                                        color = colors.hairline,
                                    )
                                }

                                // Ghost "Add reminder" row appears ONLY under the expanded day
                                InlineAddReminderRow(
                                    isActive = activeInlineDate == date,
                                    onActivate = { activeInlineDate = date },
                                    onDeactivate = { activeInlineDate = null },
                                    onCommitItem = onCommitInlineItem,
                                    onCommitNote = onCommitInlineNote,
                                    timeFormatPref = state.settings.timeFormat,
                                    horizontalMargin = horizontalMargin,
                                    defaultDate = date,
                                    showDivider = true,
                                )
                            }
                        }
                    }
                }

                item(key = "week_end_spacer") { Spacer(modifier = Modifier.height(TideSpacing.s16)) }
            }
        }

        // Minimal pixel drag chip during long-press reschedule
        draggedItem?.let { item ->
            Surface(
                shape = PixelPillShape,
                color = colors.ink,
                border = BorderStroke(TideSpacing.borderWidth, colors.ink),
                modifier = Modifier.offset {
                    IntOffset(
                        (dragPositionInRoot.x - 80f).roundToInt().coerceAtLeast(16),
                        (dragPositionInRoot.y - 120f).roundToInt().coerceAtLeast(80),
                    )
                },
            ) {
                Text(
                    text = hoveredTargetDate?.let { "${item.title}  →  ${DateTimeFormatters.formatDayShortName(it)}" }
                        ?: item.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onInk,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}
