package com.tide.app.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tide.app.R
import com.tide.app.core.designsystem.FrostedIconButton
import com.tide.app.core.designsystem.MonochromeTaskRow
import com.tide.app.core.designsystem.PixelDialog
import com.tide.app.core.designsystem.PixelEmptyState
import com.tide.app.core.designsystem.PixelIcon
import com.tide.app.core.designsystem.PixelIconName
import com.tide.app.core.designsystem.PixelSmallShape
import com.tide.app.core.designsystem.TideBackIcon
import com.tide.app.core.designsystem.TidePrimaryButton
import com.tide.app.core.designsystem.TideSecondaryButton
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideTextAction
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.time.DateTimeFormatters
import com.tide.app.ui.capture.InlineAddReminderRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border

const val SPECIAL_LIST_INBOX = -1L
const val SPECIAL_LIST_COMPLETED = -2L

@Composable
fun TasksHomeScreen(
    state: TasksHomeUiState,
    contentPadding: PaddingValues,
    horizontalMargin: Dp,
    onOpenList: (Long) -> Unit,
    onCreateList: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TideThemeTokens.colors
    var showNewListField by rememberSaveable { mutableStateOf(false) }
    var newListName by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.background).imePadding(),
        contentPadding = contentPadding,
    ) {
        item(key = "list_inbox", contentType = "list_row") {
            Text(
                text = "INBOX",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
                modifier = Modifier.padding(horizontal = horizontalMargin, vertical = TideSpacing.s8),
            )
            ListRow(
                name = "Inbox",
                count = state.inboxOpenCount,
                bold = true,
                pixelIcon = PixelIconName.INBOX,
                horizontalMargin = horizontalMargin,
                onClick = { onOpenList(SPECIAL_LIST_INBOX) },
            )
        }

        if (state.lists.isNotEmpty()) {
            item(key = "lists_section_hdr") {
                Text(
                    text = "LISTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(
                        start = horizontalMargin,
                        end = horizontalMargin,
                        top = TideSpacing.s16,
                        bottom = TideSpacing.s4,
                    ),
                )
            }
        }

        items(state.lists, key = { "list_${it.id}" }, contentType = { "list_row" }) { list ->
            val iconChoices = PixelIconName.listChoices
            val listIcon = iconChoices[(list.id.toInt().let { if (it < 0) -it else it }) % iconChoices.size]
            ListRow(
                name = list.name,
                count = state.openCountsByListId[list.id] ?: 0,
                bold = false,
                pixelIcon = listIcon,
                horizontalMargin = horizontalMargin,
                onClick = { onOpenList(list.id) },
            )
        }

        if (state.canCreateList) {
            item(key = "list_new") {
                Column(modifier = Modifier.fillMaxWidth().background(colors.background)) {
                    if (showNewListField) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = TideSpacing.minRowHeight)
                                .padding(horizontal = horizontalMargin, vertical = TideSpacing.s8),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicTextField(
                                value = newListName,
                                onValueChange = { newListName = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.ink),
                                cursorBrush = SolidColor(colors.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    if (newListName.isNotBlank()) onCreateList(newListName)
                                    newListName = ""
                                    showNewListField = false
                                }),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (newListName.isEmpty()) {
                                        Text(
                                            text = "List name",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.ghostText,
                                        )
                                    }
                                    inner()
                                },
                            )
                            TideTextAction(
                                text = "Add",
                                onClick = {
                                    if (newListName.isNotBlank()) onCreateList(newListName)
                                    newListName = ""
                                    showNewListField = false
                                },
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = TideSpacing.minRowHeight)
                                .clickable { showNewListField = true }
                                .padding(horizontal = horizontalMargin, vertical = TideSpacing.s12),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PixelIcon(
                                name = PixelIconName.PLUS,
                                tint = colors.ghostText,
                                size = 18.dp,
                            )
                            Spacer(modifier = Modifier.width(TideSpacing.s12))
                            Text(
                                text = "NEW LIST",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ghostText,
                            )
                        }
                    }
                    HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                }
            }
        }

        item(key = "list_completed", contentType = "list_row") {
            Spacer(modifier = Modifier.height(TideSpacing.s16))
            Text(
                text = "ARCHIVE",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
                modifier = Modifier.padding(horizontal = horizontalMargin, vertical = TideSpacing.s4),
            )
            ListRow(
                name = "Completed",
                count = state.completedCount,
                bold = false,
                pixelIcon = PixelIconName.CHECK,
                horizontalMargin = horizontalMargin,
                onClick = { onOpenList(SPECIAL_LIST_COMPLETED) },
            )
        }
    }
}

@Composable
private fun ListRow(
    name: String,
    count: Int,
    bold: Boolean,
    pixelIcon: PixelIconName,
    horizontalMargin: Dp,
    onClick: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    Column(modifier = Modifier.fillMaxWidth().background(colors.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.minRowHeight)
                .clickable(onClick = onClick)
                .padding(horizontal = horizontalMargin, vertical = TideSpacing.s12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelIcon(
                name = pixelIcon,
                tint = if (bold) colors.accent else colors.secondaryText,
                size = 20.dp,
            )
            Spacer(modifier = Modifier.width(TideSpacing.s12))
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                ),
                color = colors.ink,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText,
                modifier = Modifier.padding(end = TideSpacing.s8),
            )
            PixelIcon(
                name = PixelIconName.CHEVRON_RIGHT,
                tint = colors.ghostText,
                size = 16.dp,
            )
        }
        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
    }
}

@Composable
fun ListDetailScreen(
    listId: Long,
    state: TasksHomeUiState,
    horizontalMargin: Dp,
    onBack: () -> Unit,
    onToggleComplete: (TideItem) -> Unit,
    onEditItem: (TideItem) -> Unit,
    onCommitItem: (TideItem) -> Unit,
    onCommitNote: (TideNote) -> Unit,
    onRenameList: (Long, String) -> Unit,
    onDeleteList: (Long) -> Unit,
    onClearCompleted: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    val isInbox = listId == SPECIAL_LIST_INBOX
    val isCompleted = listId == SPECIAL_LIST_COMPLETED
    val listObj = remember(listId, state.lists) { state.lists.firstOrNull { it.id == listId } }

    val screenTitle = when {
        isInbox -> "Inbox"
        isCompleted -> "Completed"
        else -> listObj?.name ?: "List"
    }

    val items = remember(listId, state.allItems) {
        when {
            isInbox -> state.allItems
                .filter { it.listId == null && !it.completed }
                .sortedWith(compareBy({ it.dueDate == null }, { it.dueDate }, { it.dueTime }))
            isCompleted -> state.allItems
                .filter { it.completed }
                .sortedByDescending { it.completedAt ?: it.updatedAt }
            else -> state.allItems
                .filter { it.listId == listId && !it.completed }
                .sortedWith(compareBy({ it.dueDate == null }, { it.dueDate }, { it.dueTime }))
        }
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(screenTitle) { mutableStateOf(screenTitle) }
    var inlineActive by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        // Real 56dp top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.topBarHeight)
                .padding(horizontal = TideSpacing.s8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TideBackIcon(onClick = onBack)
            Text(
                text = screenTitle,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = TideSpacing.s8),
            )
            Box {
                FrostedIconButton(
                    iconRes = R.drawable.ic_tide_more,
                    contentDescription = "List options",
                    onClick = { menuExpanded = true },
                )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.surface,
                        shape = PixelSmallShape,
                    ) {
                    if (!isInbox && !isCompleted && listObj != null) {
                        DropdownMenuItem(
                            text = { Text("Rename list", color = colors.ink) },
                            onClick = {
                                menuExpanded = false
                                renameText = listObj.name
                                showRenameDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete list", color = colors.danger) },
                            onClick = {
                                menuExpanded = false
                                onDeleteList(listObj.id)
                                onBack()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Clear completed", color = colors.ink) },
                        onClick = {
                            menuExpanded = false
                            onClearCompleted()
                        },
                    )
                }
            }
        }
        HorizontalDivider(color = colors.hairline)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = TideSpacing.s24),
        ) {
            if (items.isEmpty() && isCompleted) {
                item(key = "completed_empty") {
                    PixelEmptyState("no completed reminders yet.")
                }
            } else {
                items(items, key = { "ld_${it.id}" }, contentType = { "task_row" }) { item ->
                    val dueLabel = item.dueDate?.let { DateTimeFormatters.formatCompactDueDate(it) }
                    val isOverdue = !item.completed && item.dueDate != null && item.dueDate.isBefore(state.today)
                    MonochromeTaskRow(
                        title = item.title,
                        checked = item.completed,
                        onToggle = { onToggleComplete(item) },
                        onClick = { onEditItem(item) },
                        horizontalMargin = horizontalMargin,
                        subtitleParts = listOfNotNull(dueLabel),
                        isOverdue = isOverdue,
                        priority = item.priority,
                    )
                }
                if (!isCompleted) {
                    item(key = "ld_add") {
                        InlineAddReminderRow(
                            isActive = inlineActive,
                            onActivate = { inlineActive = true },
                            onDeactivate = { inlineActive = false },
                            onCommitItem = onCommitItem,
                            onCommitNote = onCommitNote,
                            timeFormatPref = state.settings.timeFormat,
                            horizontalMargin = horizontalMargin,
                            defaultDate = null,
                            defaultListId = if (isInbox) null else listId,
                        )
                    }
                }
            }
        }
    }

    if (showRenameDialog && listObj != null) {
        PixelDialog(
            onDismissRequest = { showRenameDialog = false },
            title = "Rename list",
            body = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(TideSpacing.borderWidth, colors.hairline, PixelSmallShape)
                        .background(colors.background)
                        .padding(TideSpacing.s12),
                ) {
                    BasicTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            actions = {
                TideSecondaryButton(
                    text = "Cancel",
                    onClick = { showRenameDialog = false },
                )
                TidePrimaryButton(
                    text = "Save",
                    onClick = {
                        if (renameText.isNotBlank()) onRenameList(listObj.id, renameText)
                        showRenameDialog = false
                    },
                )
            },
        )
    }
}
