package com.tide.app.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tide.app.R
import com.tide.app.core.designsystem.PIXEL_UNIT
import com.tide.app.core.designsystem.PixelEmptyState
import com.tide.app.core.designsystem.PixelIcon
import com.tide.app.core.designsystem.PixelIconName
import com.tide.app.core.designsystem.PixelSegmentedControl
import com.tide.app.core.designsystem.PixelSmallShape
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.designsystem.pixelHardShadow
import com.tide.app.core.model.TideItem
import com.tide.app.core.time.DateTimeFormatters
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    contentPadding: PaddingValues,
    horizontalMargin: Dp,
    onSetMode: (CalendarViewMode) -> Unit,
    onStepMonth: (Long) -> Unit,
    onOpenDateInWeek: (LocalDate) -> Unit,
    onSlotTap: (LocalDate, Int) -> Unit,
    onEditItem: (TideItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TideThemeTokens.colors
    val context = LocalContext.current
    val use24Hour = DateTimeFormatters.use24Hour(context, state.settings.timeFormat)
    val weekStart = DateTimeFormatters.effectiveWeekStart(state.settings.weekStartDay)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(top = contentPadding.calculateTopPadding()),
    ) {
        // Month switcher + PixelSegmentedControl (List / Month / Week / Day)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalMargin, vertical = TideSpacing.s8),
            verticalArrangement = Arrangement.spacedBy(TideSpacing.s8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { onStepMonth(-1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        PixelIcon(PixelIconName.CHEVRON_LEFT, tint = colors.ink, size = 18.dp)
                    }
                    Text(
                        text = DateTimeFormatters.formatMonthYear(state.displayedMonth),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = TideSpacing.s8),
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { onStepMonth(1) },
                        contentAlignment = Alignment.Center,
                    ) {
                        PixelIcon(PixelIconName.CHEVRON_RIGHT, tint = colors.ink, size = 18.dp)
                    }
                }
            }
            PixelSegmentedControl(
                options = CalendarViewMode.entries,
                selectedOption = state.mode,
                onOptionSelected = onSetMode,
                label = { mode ->
                    when (mode) {
                        CalendarViewMode.OVERVIEW -> "List"
                        CalendarViewMode.MONTH -> "Month"
                        CalendarViewMode.WEEK_GRID -> "Week"
                        CalendarViewMode.DAY_GRID -> "Day"
                    }
                },
            )
        }
        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)

        val bottomPad = contentPadding.calculateBottomPadding()
        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "calendarMode",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { mode ->
            when (mode) {
                CalendarViewMode.OVERVIEW -> CompactOverviewList(
                    state = state,
                    bottomPadding = bottomPad,
                    horizontalMargin = horizontalMargin,
                    onDateTap = onOpenDateInWeek,
                )
                CalendarViewMode.MONTH -> PlainMonthGrid(
                    state = state,
                    weekStart = weekStart,
                    bottomPadding = bottomPad,
                    horizontalMargin = horizontalMargin,
                    onDateTap = onOpenDateInWeek,
                )
                CalendarViewMode.WEEK_GRID -> MonochromeWeekGrid(
                    state = state,
                    weekStart = weekStart,
                    use24Hour = use24Hour,
                    bottomPadding = bottomPad,
                    onDateTap = onOpenDateInWeek,
                    onSlotTap = onSlotTap,
                    onEditItem = onEditItem,
                )
                CalendarViewMode.DAY_GRID -> MonochromeDayGrid(
                    state = state,
                    use24Hour = use24Hour,
                    bottomPadding = bottomPad,
                    horizontalMargin = horizontalMargin,
                    onSlotTap = { h -> onSlotTap(state.selectedDate, h) },
                    onEditItem = onEditItem,
                )
            }
        }
    }
}

@Composable
private fun CalendarModeText(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        ),
        color = if (active) colors.accent else colors.secondaryText,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = TideSpacing.s8),
    )
}

@Composable
private fun CompactOverviewList(
    state: CalendarUiState,
    bottomPadding: Dp,
    horizontalMargin: Dp,
    onDateTap: (LocalDate) -> Unit,
) {
    val colors = TideThemeTokens.colors
    val days = remember(state.displayedMonth) {
        (1..state.displayedMonth.lengthOfMonth()).map { state.displayedMonth.atDay(it) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        items(days, key = { "ov_$it" }, contentType = { "overview_row" }) { date ->
            val count = state.openCountFor(date)
            val isToday = date == state.today
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TideSpacing.minRowHeight)
                    .clickable { onDateTap(date) }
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
                    text = DateTimeFormatters.formatDayShortName(date),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                )
                Spacer(modifier = Modifier.width(TideSpacing.s8))
                Text(
                    text = DateTimeFormatters.formatDayDate(date),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.secondaryText,
                    modifier = Modifier.weight(1f),
                )
                if (count > 0) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(end = TideSpacing.s8),
                    )
                }
                PixelIcon(
                    name = PixelIconName.CHEVRON_RIGHT,
                    tint = colors.ghostText,
                    size = 16.dp,
                )
            }
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
        }
    }
}

@Composable
private fun PlainMonthGrid(
    state: CalendarUiState,
    weekStart: DayOfWeek,
    bottomPadding: Dp,
    horizontalMargin: Dp,
    onDateTap: (LocalDate) -> Unit,
) {
    val colors = TideThemeTokens.colors
    val orderedDays = remember(weekStart) { DateTimeFormatters.orderedDaysOfWeek(weekStart) }
    val firstOfMonth = state.displayedMonth.atDay(1)
    val leadingBlanks = (7 + firstOfMonth.dayOfWeek.value - weekStart.value) % 7
    val totalDays = state.displayedMonth.lengthOfMonth()
    val cellCount = ((leadingBlanks + totalDays + 6) / 7) * 7

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = horizontalMargin, end = horizontalMargin, top = TideSpacing.s16, bottom = bottomPadding),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            orderedDays.forEach { dow ->
                Text(
                    text = DateTimeFormatters.shortWeekday(dow),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(vertical = TideSpacing.s8),
                )
            }
        }

        for (rowStart in 0 until cellCount step 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val idx = rowStart + col
                    val dayNum = idx - leadingBlanks + 1
                    if (dayNum in 1..totalDays) {
                        val date = state.displayedMonth.atDay(dayNum)
                        val isToday = date == state.today
                        val hasItems = state.hasItemOn(date)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.92f)
                                .clickable { onDateTap(date) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .then(
                                        if (isToday) Modifier.pixelHardShadow(colors.shadowTone, PIXEL_UNIT) else Modifier
                                    )
                                    .clip(PixelSmallShape)
                                    .background(if (isToday) colors.accent else colors.surface)
                                    .border(
                                        width = TideSpacing.borderWidth,
                                        color = if (isToday) colors.ink else colors.hairline,
                                        shape = PixelSmallShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    fontSize = 16.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isToday) colors.onAccent else colors.ink,
                                )
                            }
                            Spacer(modifier = Modifier.height(TideSpacing.s4))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .background(if (hasItems) colors.ink else colors.background),
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MonochromeWeekGrid(
    state: CalendarUiState,
    weekStart: DayOfWeek,
    use24Hour: Boolean,
    bottomPadding: Dp,
    onDateTap: (LocalDate) -> Unit,
    onSlotTap: (LocalDate, Int) -> Unit,
    onEditItem: (TideItem) -> Unit,
) {
    val colors = TideThemeTokens.colors
    val firstDay = remember(state.selectedDate, weekStart) {
        DateTimeFormatters.startOfWeek(state.selectedDate, weekStart)
    }
    val days = remember(firstDay) { (0..6).map { firstDay.plusDays(it.toLong()) } }
    val scrollState = rememberScrollState()
    val nowHour = remember { LocalTime.now().hour }
    val hours = remember { (6..23).toList() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp, end = TideSpacing.s8, top = TideSpacing.s4, bottom = TideSpacing.s4),
        ) {
            days.forEach { d ->
                val isToday = d == state.today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onDateTap(d) }
                        .padding(vertical = TideSpacing.s4),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = DateTimeFormatters.shortWeekday(d.dayOfWeek),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isToday) colors.accent else colors.secondaryText,
                    )
                    Text(
                        text = d.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isToday) colors.accent else colors.ink,
                    )
                }
            }
        }
        HorizontalDivider(color = colors.hairline)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(bottom = bottomPadding),
        ) {
            hours.forEach { hour ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = TideSpacing.minRowHeight)
                        .padding(end = TideSpacing.s8),
                ) {
                    Text(
                        text = DateTimeFormatters.formatCompactTime(LocalTime.of(hour, 0), use24Hour),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(48.dp).padding(end = TideSpacing.s8, top = 2.dp),
                    )
                    days.forEach { d ->
                        val slotItems = state.itemsByDate[d]
                            ?.filter { !it.isAllDay && it.dueTime?.hour == hour }
                            ?: emptyList()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = TideSpacing.minRowHeight)
                                .clickable { onSlotTap(d, hour) },
                        ) {
                            HorizontalDivider(
                                color = if (d == state.today && hour == nowHour) colors.accent else colors.hairline,
                                thickness = if (d == state.today && hour == nowHour) 2.dp else 1.dp,
                            )
                            slotItems.firstOrNull()?.let { item ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp, end = 2.dp)
                                        .border(1.dp, colors.ink)
                                        .clickable { onEditItem(item) }
                                        .padding(3.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonochromeDayGrid(
    state: CalendarUiState,
    use24Hour: Boolean,
    bottomPadding: Dp,
    horizontalMargin: Dp,
    onSlotTap: (Int) -> Unit,
    onEditItem: (TideItem) -> Unit,
) {
    val colors = TideThemeTokens.colors
    val dayItems = state.itemsByDate[state.selectedDate] ?: emptyList()
    val scrollState = rememberScrollState()
    val nowTime = remember { LocalTime.now() }
    val hours = remember { (5..23).toList() }

    val allDayItems = dayItems.filter { it.isAllDay || it.dueTime == null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = bottomPadding),
    ) {
        if (allDayItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceSunken)
                    .padding(horizontal = horizontalMargin, vertical = TideSpacing.s8),
                horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ALL DAY",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                )
                allDayItems.forEach { item ->
                    Box(
                        modifier = Modifier
                            .clip(PixelSmallShape)
                            .background(colors.surface)
                            .border(TideSpacing.borderWidth, colors.ink, PixelSmallShape)
                            .clickable { onEditItem(item) }
                            .padding(horizontal = TideSpacing.s8, vertical = TideSpacing.s4),
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.ink,
                            maxLines = 1,
                        )
                    }
                }
            }
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
        }
        if (dayItems.isEmpty()) {
            PixelEmptyState(
                message = "nothing scheduled today. tap any hour below to add.",
                modifier = Modifier.padding(vertical = TideSpacing.s16),
            )
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
        }
        hours.forEach { hour ->
            val slotItems = dayItems.filter { !it.isAllDay && it.dueTime?.hour == hour }
            val isCurrentHour = state.selectedDate == state.today && nowTime.hour == hour
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TideSpacing.minRowHeight)
                    .clickable { onSlotTap(hour) }
                    .padding(horizontal = horizontalMargin),
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    modifier = Modifier.width(62.dp).padding(top = TideSpacing.s4),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = DateTimeFormatters.formatCompactTime(LocalTime.of(hour, 0), use24Hour),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrentHour) colors.accent else colors.secondaryText,
                    )
                    if (isCurrentHour) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Box(modifier = Modifier.size(6.dp).background(colors.accent))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    HorizontalDivider(
                        color = if (isCurrentHour) colors.accent else colors.hairline,
                        thickness = TideSpacing.borderWidth,
                    )
                    slotItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = TideSpacing.s4)
                                .clip(PixelSmallShape)
                                .background(colors.surface)
                                .border(TideSpacing.borderWidth, colors.ink, PixelSmallShape)
                                .clickable { onEditItem(item) }
                                .padding(horizontal = TideSpacing.s12, vertical = TideSpacing.s8),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            item.dueTime?.let {
                                Text(
                                    text = DateTimeFormatters.formatCompactTime(it, use24Hour),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
