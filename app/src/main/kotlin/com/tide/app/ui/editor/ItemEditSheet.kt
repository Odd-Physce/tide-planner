package com.tide.app.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tide.app.core.designsystem.ContainerShape
import com.tide.app.core.designsystem.PixelCardShape
import com.tide.app.core.designsystem.PixelChip
import com.tide.app.core.designsystem.PixelSheet
import com.tide.app.core.designsystem.PixelSheetHandle
import com.tide.app.core.designsystem.PixelSmallShape
import com.tide.app.core.designsystem.TidePrimaryButton
import com.tide.app.core.designsystem.TideSecondaryButton
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideTextAction
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.model.TaskList
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TimeFormatPref
import com.tide.app.core.time.DateTimeFormatters
import com.tide.parser.Priority
import com.tide.parser.ReminderOffset
import com.tide.parser.RepeatFrequency
import com.tide.parser.RepeatRule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * Edit sheet (28dp radius): drag handle, 22sp title field, scrollable form with
 * 56dp label-left/value-right rows, and a pinned Cancel / Save footer (48dp pills, 12dp gap)
 * sitting ABOVE navigation bar inset and keyboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditSheet(
    initialItem: TideItem,
    availableLists: List<TaskList>,
    timeFormatPref: TimeFormatPref,
    onDismiss: () -> Unit,
    onSave: (TideItem) -> Unit,
    onDelete: ((TideItem) -> Unit)? = null,
    isInlinePane: Boolean = false,
) {
    val content: @Composable () -> Unit = {
        ItemEditorContent(
            initialItem = initialItem,
            availableLists = availableLists,
            timeFormatPref = timeFormatPref,
            onDismiss = onDismiss,
            onSave = onSave,
            onDelete = onDelete,
            showDragHandle = !isInlinePane,
        )
    }

    if (isInlinePane) {
        Surface(
            color = TideThemeTokens.colors.surface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            content()
        }
    } else {
        PixelSheet(onDismissRequest = onDismiss) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemEditorContent(
    initialItem: TideItem,
    availableLists: List<TaskList>,
    timeFormatPref: TimeFormatPref,
    onDismiss: () -> Unit,
    onSave: (TideItem) -> Unit,
    onDelete: ((TideItem) -> Unit)?,
    showDragHandle: Boolean,
) {
    val colors = TideThemeTokens.colors
    val context = LocalContext.current
    val use24Hour = DateTimeFormatters.use24Hour(context, timeFormatPref)
    val today = remember { LocalDate.now() }

    var title by rememberSaveable(initialItem.id, initialItem.title) { mutableStateOf(initialItem.title) }
    var notes by rememberSaveable(initialItem.id, initialItem.notes) { mutableStateOf(initialItem.notes) }
    var dueDateIso by rememberSaveable(initialItem.id, initialItem.dueDate?.toString()) {
        mutableStateOf(initialItem.dueDate?.toString())
    }
    var dueTimeIso by rememberSaveable(initialItem.id, initialItem.dueTime?.toString()) {
        mutableStateOf(initialItem.dueTime?.toString())
    }
    var isAllDay by rememberSaveable(initialItem.id, initialItem.isAllDay) {
        mutableStateOf(initialItem.isAllDay || initialItem.dueTime == null)
    }
    var listId by rememberSaveable(initialItem.id, initialItem.listId) { mutableStateOf(initialItem.listId) }
    var priorityName by rememberSaveable(initialItem.id, initialItem.priority.name) { mutableStateOf(initialItem.priority.name) }
    var repeatFreqName by rememberSaveable(initialItem.id, initialItem.repeatRule?.frequency?.name) {
        mutableStateOf(initialItem.repeatRule?.frequency?.name ?: RepeatFrequency.NONE.name)
    }
    var reminderOffsetName by rememberSaveable(initialItem.id, initialItem.reminderOffset.name) {
        mutableStateOf(initialItem.reminderOffset.name)
    }

    val dueDate = dueDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val dueTime = dueTimeIso?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
    val priority = runCatching { Priority.valueOf(priorityName) }.getOrDefault(Priority.NONE)
    val repeatFreq = runCatching { RepeatFrequency.valueOf(repeatFreqName) }.getOrDefault(RepeatFrequency.NONE)
    val reminderOffset = runCatching { ReminderOffset.valueOf(reminderOffsetName) }.getOrDefault(ReminderOffset.NONE)

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showListMenu by remember { mutableStateOf(false) }
    var showRepeatMenu by remember { mutableStateOf(false) }
    var showReminderMenu by remember { mutableStateOf(false) }
    var showPriorityMenu by remember { mutableStateOf(false) }

    val selectedListName = remember(listId, availableLists) {
        listId?.let { id -> availableLists.firstOrNull { it.id == id }?.name } ?: "Inbox"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // PixelSheet already draws its 3-pixel handle in modal mode.
        if (showDragHandle && isInlinePanePlaceholder()) {
            PixelSheetHandle()
        }

        // Scrollable form body (scrolls behind pinned footer)
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TideSpacing.s24),
        ) {
            // Large 22sp title field
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    color = colors.ink,
                ),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth().padding(top = TideSpacing.s8, bottom = TideSpacing.s8),
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text(
                            text = "Reminder title",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp, lineHeight = 28.sp),
                            color = colors.ghostText,
                        )
                    }
                    inner()
                },
            )

            BasicTextField(
                value = notes,
                onValueChange = { notes = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth().padding(bottom = TideSpacing.s12),
                decorationBox = { inner ->
                    if (notes.isEmpty()) {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ghostText,
                        )
                    }
                    inner()
                },
            )

            HorizontalDivider(color = colors.hairline)

            EditorFieldRow(
                label = "Date",
                value = dueDate?.let { DateTimeFormatters.formatShortDate(it, today) } ?: "None",
                onClick = { showDatePicker = true },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = TideSpacing.s8),
                horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
            ) {
                PlainOptionText("Today", dueDate == today) { dueDateIso = today.toString() }
                PlainOptionText("Tomorrow", dueDate == today.plusDays(1)) { dueDateIso = today.plusDays(1).toString() }
                PlainOptionText("Next week", dueDate == today.plusWeeks(1)) { dueDateIso = today.plusWeeks(1).toString() }
                PlainOptionText("Clear", dueDate == null) {
                    dueDateIso = null
                    dueTimeIso = null
                    isAllDay = true
                }
            }
            HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)

            EditorFieldRow(
                label = "Time",
                value = if (!isAllDay && dueTime != null) {
                    DateTimeFormatters.formatTime(dueTime, use24Hour)
                } else {
                    "None"
                },
                onClick = {
                    if (dueDate == null) dueDateIso = today.toString()
                    showTimePicker = true
                },
            )
            HorizontalDivider(color = colors.hairline)

            Box {
                EditorFieldRow(
                    label = "List",
                    value = selectedListName,
                    onClick = { showListMenu = true },
                )
                DropdownMenu(
                    expanded = showListMenu,
                    onDismissRequest = { showListMenu = false },
                    containerColor = colors.surface,
                ) {
                    DropdownMenuItem(
                        text = { Text("Inbox", color = colors.ink) },
                        onClick = {
                            listId = null
                            showListMenu = false
                        },
                    )
                    availableLists.forEach { list ->
                        DropdownMenuItem(
                            text = { Text(list.name, color = colors.ink) },
                            onClick = {
                                listId = list.id
                                showListMenu = false
                            },
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.hairline)

            Box {
                EditorFieldRow(
                    label = "Repeat",
                    value = repeatFreq.displayName(),
                    onClick = { showRepeatMenu = true },
                )
                DropdownMenu(
                    expanded = showRepeatMenu,
                    onDismissRequest = { showRepeatMenu = false },
                    containerColor = colors.surface,
                ) {
                    RepeatFrequency.entries.forEach { freq ->
                        DropdownMenuItem(
                            text = { Text(freq.displayName(), color = colors.ink) },
                            onClick = {
                                repeatFreqName = freq.name
                                if (freq != RepeatFrequency.NONE && dueDate == null) {
                                    dueDateIso = today.toString()
                                }
                                showRepeatMenu = false
                            },
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.hairline)

            Box {
                EditorFieldRow(
                    label = "Reminder",
                    value = reminderOffset.label,
                    onClick = { showReminderMenu = true },
                )
                DropdownMenu(
                    expanded = showReminderMenu,
                    onDismissRequest = { showReminderMenu = false },
                    containerColor = colors.surface,
                ) {
                    ReminderOffset.entries.forEach { offset ->
                        DropdownMenuItem(
                            text = { Text(offset.label, color = colors.ink) },
                            onClick = {
                                reminderOffsetName = offset.name
                                if (offset != ReminderOffset.NONE && dueDate == null) {
                                    dueDateIso = today.toString()
                                }
                                showReminderMenu = false
                            },
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.hairline)

            Box {
                EditorFieldRow(
                    label = "Priority",
                    value = priority.displayName(),
                    onClick = { showPriorityMenu = true },
                )
                DropdownMenu(
                    expanded = showPriorityMenu,
                    onDismissRequest = { showPriorityMenu = false },
                    containerColor = colors.surface,
                ) {
                    Priority.entries.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.displayName(), color = colors.ink) },
                            onClick = {
                                priorityName = p.name
                                showPriorityMenu = false
                            },
                        )
                    }
                }
            }

            if (onDelete != null && initialItem.id != 0L) {
                HorizontalDivider(color = colors.hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = TideSpacing.minRowHeight)
                        .clickable {
                            onDelete(initialItem)
                            onDismiss()
                        }
                        .padding(vertical = TideSpacing.s12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Delete reminder",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.danger,
                    )
                }
            }
            Spacer(modifier = Modifier.height(TideSpacing.s16))
        }

        // Pinned footer: Cancel & Save 48dp pills, 12dp gap, above nav bar and keyboard
        HorizontalDivider(color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = TideSpacing.s24, vertical = TideSpacing.s12),
            horizontalArrangement = Arrangement.spacedBy(TideSpacing.s12),
        ) {
            TideSecondaryButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            TidePrimaryButton(
                text = "Save",
                enabled = title.trim().isNotEmpty(),
                onClick = {
                    val rule = if (repeatFreq == RepeatFrequency.NONE) null else RepeatRule(
                        frequency = repeatFreq,
                        interval = 1,
                        dayOfMonth = if (repeatFreq == RepeatFrequency.MONTHLY) dueDate?.dayOfMonth else null,
                        dayOfWeek = if (repeatFreq == RepeatFrequency.WEEKLY) dueDate?.dayOfWeek else null,
                    )
                    onSave(
                        initialItem.copy(
                            title = title.trim(),
                            notes = notes.trim(),
                            dueDate = dueDate,
                            dueTime = if (isAllDay) null else dueTime,
                            isAllDay = isAllDay || dueTime == null,
                            listId = listId,
                            priority = priority,
                            repeatRule = rule,
                            reminderOffset = reminderOffset,
                            anchorDayOfMonth = dueDate?.dayOfMonth,
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = (dueDate ?: today)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TideTextAction(text = "OK", onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        dueDateIso = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                })
            },
            dismissButton = {
                TideTextAction(text = "Cancel", color = colors.secondaryText, onClick = { showDatePicker = false })
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val t = dueTime ?: LocalTime.of(9, 0)
        val timePickerState = rememberTimePickerState(
            initialHour = t.hour,
            initialMinute = t.minute,
            is24Hour = use24Hour,
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Surface(
                shape = PixelCardShape,
                color = colors.surface,
                border = BorderStroke(TideSpacing.borderWidth, colors.ink),
            ) {
                Column(
                    modifier = Modifier.padding(TideSpacing.s24),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(TideSpacing.s16),
                ) {
                    TimePicker(state = timePickerState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TideTextAction(
                            text = "Clear",
                            color = colors.secondaryText,
                            onClick = {
                                dueTimeIso = null
                                isAllDay = true
                                showTimePicker = false
                            },
                        )
                        Row {
                            TideTextAction(
                                text = "Cancel",
                                color = colors.secondaryText,
                                onClick = { showTimePicker = false },
                            )
                            TideTextAction(
                                text = "Set",
                                onClick = {
                                    dueTimeIso = LocalTime.of(timePickerState.hour, timePickerState.minute).toString()
                                    isAllDay = false
                                    showTimePicker = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorFieldRow(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TideSpacing.minRowHeight)
            .clickable(onClick = onClick)
            .padding(vertical = TideSpacing.s12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun PlainOptionText(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    PixelChip(
        text = label.uppercase(),
        selected = active,
        onClick = onClick,
    )
}

private fun isInlinePanePlaceholder(): Boolean = false

private fun RepeatFrequency.displayName(): String = when (this) {
    RepeatFrequency.NONE -> "None"
    RepeatFrequency.DAILY -> "Daily"
    RepeatFrequency.WEEKLY -> "Weekly"
    RepeatFrequency.MONTHLY -> "Monthly"
    RepeatFrequency.YEARLY -> "Yearly"
}

private fun Priority.displayName(): String = when (this) {
    Priority.NONE -> "None"
    Priority.LOW -> "Low  !"
    Priority.MEDIUM -> "Medium  !!"
    Priority.HIGH -> "High  !!!"
}
