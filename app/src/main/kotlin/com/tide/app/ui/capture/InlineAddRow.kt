package com.tide.app.ui.capture

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tide.app.core.designsystem.GhostDashedCircle
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.model.ItemType
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.model.TimeFormatPref
import com.tide.app.core.time.DateTimeFormatters
import com.tide.parser.DraftKind
import com.tide.parser.ParsedDraft
import com.tide.parser.QuickCaptureParser
import java.time.Clock
import java.time.LocalDate

@Composable
fun InlineAddReminderRow(
    isActive: Boolean,
    onActivate: () -> Unit,
    onDeactivate: () -> Unit,
    onCommitItem: (TideItem) -> Unit,
    onCommitNote: (TideNote) -> Unit,
    timeFormatPref: TimeFormatPref,
    modifier: Modifier = Modifier,
    horizontalMargin: Dp = TideSpacing.marginCompact,
    defaultDate: LocalDate? = null,
    defaultListId: Long? = null,
    showDivider: Boolean = true,
) {
    val colors = TideThemeTokens.colors
    val haptics = TideThemeTokens.haptics
    val context = LocalContext.current
    val use24Hour = DateTimeFormatters.use24Hour(context, timeFormatPref)
    val parser = remember { QuickCaptureParser(clock = Clock.systemDefaultZone()) }
    val today = remember { LocalDate.now() }
    val focusRequester = remember { FocusRequester() }

    var input by remember(isActive) { mutableStateOf("") }
    val parseResult = remember(input) { parser.parse(input) }
    val startPad = (horizontalMargin - 12.dp).coerceAtLeast(4.dp)

    LaunchedEffect(isActive) {
        if (isActive) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    fun submitCurrent() {
        if (!parseResult.isReadyToCommit) {
            onDeactivate()
            return
        }
        val draft = parseResult.draft
        haptics.confirmSave()
        if (draft.kind == DraftKind.NOTE) {
            onCommitNote(
                TideNote(
                    title = draft.title,
                    body = "",
                    linkedDate = draft.date ?: defaultDate,
                )
            )
        } else {
            onCommitItem(draft.toTideItem(defaultDateHint = defaultDate, defaultListId = defaultListId))
        }
        input = ""
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.minRowHeight)
                .clickable(enabled = !isActive, onClick = onActivate)
                .padding(start = startPad, end = horizontalMargin, top = TideSpacing.s4, bottom = TideSpacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GhostDashedCircle()
            if (isActive) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.ink),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitCurrent() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .padding(vertical = TideSpacing.s8)
                        .semantics { contentDescription = "Add reminder input" },
                    decorationBox = { inner ->
                        if (input.isEmpty()) {
                            Text(
                                text = "Add reminder",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ghostText,
                            )
                        }
                        inner()
                    },
                )
                Text(
                    text = if (parseResult.isReadyToCommit) "Add" else "Done",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (parseResult.isReadyToCommit) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (parseResult.isReadyToCommit) colors.accent else colors.secondaryText,
                    modifier = Modifier
                        .clickable { submitCurrent() }
                        .padding(horizontal = TideSpacing.s8, vertical = TideSpacing.s12),
                )
            } else {
                Text(
                    text = "Add reminder",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ghostText,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = TideSpacing.s12),
                )
            }
        }

        AnimatedVisibility(visible = isActive && !parseResult.isEmpty) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(
                        start = startPad + TideSpacing.touchTarget,
                        end = horizontalMargin,
                        bottom = TideSpacing.s8,
                    ),
                horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
            ) {
                Text(
                    text = parseResult.draft.previewChips(today, use24Hour).joinToString("  ·  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
        }
    }
}

fun ParsedDraft.toTideItem(
    defaultDateHint: LocalDate? = null,
    defaultListId: Long? = null,
): TideItem = TideItem(
    type = ItemType.fromDraftKind(kind),
    title = title.ifBlank { rawInput.trim() },
    dueDate = date ?: defaultDateHint,
    dueTime = time,
    isAllDay = isAllDay || time == null,
    priority = priority,
    repeatRule = repeat,
    reminderOffset = reminderOffset,
    listId = defaultListId,
)
