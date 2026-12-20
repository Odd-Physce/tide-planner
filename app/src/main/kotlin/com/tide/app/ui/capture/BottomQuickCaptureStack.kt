package com.tide.app.ui.capture

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tide.app.core.designsystem.PIXEL_UNIT
import com.tide.app.core.designsystem.PixelCardShape
import com.tide.app.core.designsystem.PixelChip
import com.tide.app.core.designsystem.PixelIcon
import com.tide.app.core.designsystem.PixelIconName
import com.tide.app.core.designsystem.PixelPillShape
import com.tide.app.core.designsystem.PixelSmallShape
import com.tide.app.core.designsystem.TideCircleCheckbox
import com.tide.app.core.designsystem.TidePrimaryButton
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideTextAction
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.designsystem.pixelHardShadow
import com.tide.app.core.model.TideItem
import com.tide.app.core.model.TideNote
import com.tide.app.core.model.TimeFormatPref
import com.tide.app.core.time.DateTimeFormatters
import com.tide.parser.ChoiceAction
import com.tide.parser.ClarificationChoice
import com.tide.parser.DraftKind
import com.tide.parser.ParsedDraft
import com.tide.parser.QuickCaptureParser
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Soft Pixel bottom stack:
 * - Above field: multi-item review card OR ambiguity clarification card OR live PixelChip preview row
 * - PixelCaptureField (52dp notched container, accent '>' prompt, 500ms blinking block cursor, send appears with text)
 * - 8dp gap
 * - PixelBottomNav (four items with 12x12 pixel icons + Silkscreen labels + 3-block accent underline) — hidden when keyboard open
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun BottomQuickCaptureStack(
    navLabels: List<String>,
    selectedNavIndex: Int,
    onSelectNav: (Int) -> Unit,
    onLongPressWeek: () -> Unit,
    showCaptureField: Boolean,
    timeFormatPref: TimeFormatPref,
    horizontalMargin: Dp,
    onCommitItems: (List<TideItem>) -> Unit,
    onCommitNote: (TideNote) -> Unit,
    onOpenFullEditor: (TideItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TideThemeTokens.colors
    val haptics = TideThemeTokens.haptics
    val reduceMotion = TideThemeTokens.reduceMotion
    val context = LocalContext.current
    val use24Hour = DateTimeFormatters.use24Hour(context, timeFormatPref)
    val keyboardOpen = WindowInsets.isImeVisible

    val clock = remember { Clock.systemDefaultZone() }
    val today = remember { LocalDate.now(clock) }
    val parser = remember { QuickCaptureParser(clock = clock) }

    var input by rememberSaveable { mutableStateOf("") }
    var showClarification by remember { mutableStateOf(false) }
    var showMultiReview by remember { mutableStateOf(false) }
    var pickDateForDraft by remember { mutableStateOf<ParsedDraft?>(null) }

    // 500ms blinking block cursor (disabled with reduce-motion)
    var cursorVisible by remember { mutableStateOf(true) }
    LaunchedEffect(reduceMotion, keyboardOpen) {
        if (reduceMotion) {
            cursorVisible = true
        } else {
            while (true) {
                cursorVisible = true
                delay(500)
                cursorVisible = false
                delay(500)
            }
        }
    }

    val multiResults = remember(input) { parser.parseMultiple(input) }
    val isMulti = multiResults.size > 1
    val singleResult = remember(multiResults) { multiResults.firstOrNull() }
    val selectedMultiIndices = remember(input) {
        mutableStateListOf<Int>().apply { addAll(multiResults.indices) }
    }

    val previewChips = remember(singleResult, use24Hour) {
        if (singleResult == null || singleResult.isEmpty) emptyList()
        else {
            val base = singleResult.draft.previewChips(today, use24Hour)
            if (singleResult.draft.kind != DraftKind.NOTE) base + "Inbox" else base
        }
    }

    fun commitSingle(draft: ParsedDraft) {
        haptics.confirmSave()
        if (draft.kind == DraftKind.NOTE) {
            onCommitNote(TideNote(title = draft.title, body = "", linkedDate = draft.date))
        } else {
            onCommitItems(listOf(draft.toTideItem()))
        }
        input = ""
        showClarification = false
        showMultiReview = false
    }

    fun commitSelectedMulti() {
        val chosen = multiResults.filterIndexed { idx, res ->
            idx in selectedMultiIndices && res.isReadyToCommit
        }
        if (chosen.isEmpty()) return
        haptics.confirmSave()
        val notes = chosen.filter { it.draft.kind == DraftKind.NOTE }
        val items = chosen.filter { it.draft.kind != DraftKind.NOTE }.map { it.draft.toTideItem() }
        if (items.isNotEmpty()) onCommitItems(items)
        notes.forEach { onCommitNote(TideNote(title = it.draft.title, body = "", linkedDate = it.draft.date)) }
        input = ""
        showMultiReview = false
    }

    fun handleSend() {
        if (input.isBlank()) return
        if (isMulti) {
            if (!showMultiReview) {
                showMultiReview = true
            } else {
                commitSelectedMulti()
            }
            return
        }
        val single = singleResult ?: return
        if (!single.isReadyToCommit) return
        if (single.ambiguity != null && !showClarification) {
            showClarification = true
        } else {
            commitSingle(single.draft)
        }
    }

    val bottomInsets = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    val navIcons = remember {
        listOf(
            PixelIconName.WEEK,
            PixelIconName.TASKS,
            PixelIconName.CALENDAR,
            PixelIconName.NOTES,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .windowInsetsPadding(bottomInsets)
            .imePadding(),
    ) {
        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)

        if (showCaptureField) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalMargin, vertical = TideSpacing.s8),
                verticalArrangement = Arrangement.spacedBy(TideSpacing.s8),
            ) {
                // 1. Multi-item review card
                AnimatedVisibility(
                    visible = showMultiReview && isMulti,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pixelHardShadow(colors.shadowTone, PIXEL_UNIT)
                            .clip(PixelCardShape)
                            .background(colors.surface)
                            .border(TideSpacing.borderWidth, colors.ink, PixelCardShape)
                            .padding(TideSpacing.s12),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(TideSpacing.s4)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Add ${selectedMultiIndices.size} items?",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.ink,
                                )
                                TideTextAction(
                                    text = "Cancel",
                                    color = colors.secondaryText,
                                    onClick = { showMultiReview = false },
                                )
                            }
                            multiResults.forEachIndexed { idx, res ->
                                val isChecked = idx in selectedMultiIndices
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TideCircleCheckbox(
                                        checked = isChecked,
                                        onToggle = {
                                            if (isChecked) selectedMultiIndices.remove(idx)
                                            else selectedMultiIndices.add(idx)
                                        },
                                        circleSize = 20.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = res.draft.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = res.draft.previewChips(today, use24Hour).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(TideSpacing.s4))
                            TidePrimaryButton(
                                text = "Add selected (${selectedMultiIndices.size})",
                                enabled = selectedMultiIndices.isNotEmpty(),
                                onClick = ::commitSelectedMulti,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // 2. Inline ambiguity clarification card (one question at a time)
                AnimatedVisibility(
                    visible = !isMulti && showClarification && singleResult?.ambiguity != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    singleResult?.ambiguity?.let { prompt ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pixelHardShadow(colors.shadowTone, PIXEL_UNIT)
                                .clip(PixelCardShape)
                                .background(colors.surface)
                                .border(TideSpacing.borderWidth, colors.ink, PixelCardShape)
                                .padding(TideSpacing.s12),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(TideSpacing.s8)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = prompt.question,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clickable { showClarification = false },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        PixelIcon(
                                            name = PixelIconName.CLOSE,
                                            tint = colors.secondaryText,
                                            size = 16.dp,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
                                ) {
                                    prompt.choices.forEach { choice: ClarificationChoice ->
                                        PixelChip(
                                            text = choice.label.uppercase(),
                                            onClick = {
                                                if (choice.action is ChoiceAction.OpenDatePicker) {
                                                    pickDateForDraft = singleResult.draft
                                                } else {
                                                    val resolved = parser.applyChoice(singleResult.draft, choice)
                                                    commitSingle(resolved)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Live parsed preview PixelChip row (tap to open full edit sheet)
                AnimatedVisibility(
                    visible = input.isNotBlank() && !showMultiReview && !showClarification && (isMulti || previewChips.isNotEmpty()),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .clickable {
                                if (!isMulti && singleResult != null && singleResult.draft.kind != DraftKind.NOTE) {
                                    onOpenFullEditor(singleResult.draft.toTideItem())
                                    input = ""
                                } else if (isMulti) {
                                    showMultiReview = true
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
                    ) {
                        if (isMulti) {
                            PixelChip(text = "${multiResults.size} ITEMS · TAP TO REVIEW")
                        } else {
                            previewChips.forEach { chip ->
                                PixelChip(text = chip.uppercase())
                            }
                        }
                    }
                }

                // 4. PixelCaptureField (52dp notched container, '>' accent prompt, blinking block cursor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .pixelHardShadow(colors.shadowTone, PIXEL_UNIT)
                        .clip(PixelPillShape)
                        .background(colors.surface)
                        .border(TideSpacing.borderWidth, colors.ink, PixelPillShape)
                        .padding(start = TideSpacing.s12, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
                ) {
                    Text(
                        text = ">",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                    )
                    BasicTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            showClarification = false
                            showMultiReview = false
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                        cursorBrush = SolidColor(if (cursorVisible) colors.accent else Color.Transparent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { handleSend() }),
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 10.dp)
                            .semantics { contentDescription = "Quick capture field" },
                        decorationBox = { inner ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (input.isEmpty()) {
                                    if (cursorVisible) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 8.dp, height = 16.dp)
                                                .background(colors.accent.copy(alpha = 0.65f)),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = "type to add, e.g. call mom tomorrow 5pm",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.ghostText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                        },
                    )

                    // Send notched button appears ONLY when there is text
                    AnimatedVisibility(visible = input.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(PixelSmallShape)
                                .background(colors.accent)
                                .border(TideSpacing.borderWidth, colors.ink, PixelSmallShape)
                                .semantics { contentDescription = "Send quick capture" }
                                .clickable(role = Role.Button, onClick = ::handleSend),
                            contentAlignment = Alignment.Center,
                        ) {
                            PixelIcon(
                                name = PixelIconName.SEND,
                                tint = colors.onAccent,
                                size = 18.dp,
                            )
                        }
                    }
                }
            }
        }

        // PixelBottomNav: 4 items with pixel icons + Silkscreen labels + 3-block accent underline
        AnimatedVisibility(
            visible = !keyboardOpen,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = horizontalMargin,
                        end = horizontalMargin,
                        top = if (showCaptureField) 2.dp else TideSpacing.s8,
                        bottom = TideSpacing.s8,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                navLabels.forEachIndexed { idx, label ->
                    val isSelected = idx == selectedNavIndex
                    val tint = if (isSelected) colors.accent else colors.secondaryText
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = TideSpacing.touchTarget)
                            .semantics { selected = isSelected }
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    haptics.softTap()
                                    onSelectNav(idx)
                                },
                                onLongClick = if (idx == 0) {
                                    {
                                        haptics.pinTick()
                                        onLongPressWeek()
                                    }
                                } else null,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        PixelIcon(
                            name = navIcons.getOrElse(idx) { PixelIconName.WEEK },
                            tint = tint,
                            size = 20.dp,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        // 3-block pixel underline in accent
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 6.dp, height = 3.dp)
                                        .background(if (isSelected) colors.accent else Color.Transparent),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pickDateForDraft?.let { pendingDraft ->
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDateForDraft = null },
            confirmButton = {
                TideTextAction(text = "OK", onClick = {
                    val picked = datePickerState.selectedDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    commitSingle(pendingDraft.copy(date = picked))
                    pickDateForDraft = null
                })
            },
            dismissButton = {
                TideTextAction(text = "Cancel", color = colors.secondaryText, onClick = { pickDateForDraft = null })
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
