package com.tide.app.ui.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.app.R
import com.tide.app.core.designsystem.FrostedIconButton
import com.tide.app.core.designsystem.PixelIcon
import com.tide.app.core.designsystem.PixelIconName
import com.tide.app.core.designsystem.TideBackIcon
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideTextAction
import com.tide.app.core.designsystem.TideThemeTokens
import com.tide.app.core.time.DateTimeFormatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    onBack: () -> Unit,
    onDeleted: (Long) -> Unit,
    viewModel: NoteEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = TideThemeTokens.colors
    val haptics = TideThemeTokens.haptics
    val today = remember { LocalDate.now() }
    var showDatePicker by remember { mutableStateOf(false) }
    val keyboardOpen = WindowInsets.isImeVisible

    var bodyField by remember(state.loaded) {
        mutableStateOf(TextFieldValue(text = state.body, selection = TextRange(state.body.length)))
    }

    fun wrapSelection(marker: String) {
        val t = bodyField.text
        val sel = bodyField.selection
        val start = sel.min.coerceIn(0, t.length)
        val end = sel.max.coerceIn(0, t.length)
        val newText = if (start == end) {
            t.substring(0, start) + marker + marker + t.substring(end)
        } else {
            t.substring(0, start) + marker + t.substring(start, end) + marker + t.substring(end)
        }
        val cursor = if (start == end) start + marker.length else end + marker.length * 2
        bodyField = TextFieldValue(newText, TextRange(cursor))
        viewModel.updateBody(newText)
    }

    fun prefixCurrentLine(prefix: String) {
        val t = bodyField.text
        val pos = bodyField.selection.start.coerceIn(0, t.length)
        val lineStart = t.lastIndexOf('\n', pos - 1).let { if (it == -1) 0 else it + 1 }
        val newText = t.substring(0, lineStart) + prefix + t.substring(lineStart)
        bodyField = TextFieldValue(newText, TextRange(pos + prefix.length))
        viewModel.updateBody(newText)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.topBarHeight)
                .padding(horizontal = TideSpacing.s8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TideBackIcon(onClick = onBack)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FrostedIconButton(
                    iconRes = R.drawable.ic_tide_pin,
                    contentDescription = stringResource(R.string.cd_pin_note),
                    filledAccent = state.pinned,
                    onClick = {
                        haptics.pinTick()
                        viewModel.togglePin()
                    },
                )
                FrostedIconButton(
                    iconRes = R.drawable.ic_tide_trash,
                    contentDescription = stringResource(R.string.cd_delete_note),
                    tint = colors.danger,
                    onClick = {
                        viewModel.flushAndDelete { id ->
                            onDeleted(id)
                            onBack()
                        }
                    },
                )
            }
        }
        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TideSpacing.s24, vertical = TideSpacing.s16),
        ) {
            state.linkedDate?.let { date ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TideSpacing.s12),
                    modifier = Modifier.padding(bottom = TideSpacing.s8),
                ) {
                    Text(
                        text = DateTimeFormatters.formatCompactDueDate(date),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accent,
                        modifier = Modifier.clickable { showDatePicker = true },
                    )
                    Text(
                        text = "Unlink",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        modifier = Modifier.clickable { viewModel.setLinkedDate(null) },
                    )
                }
            }

            BasicTextField(
                value = state.title,
                onValueChange = viewModel::updateTitle,
                textStyle = MaterialTheme.typography.displaySmall.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (state.title.isEmpty()) {
                        Text(
                            text = "Title",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.ghostText,
                        )
                    }
                    inner()
                },
            )

            Spacer(modifier = Modifier.height(TideSpacing.s16))

            BasicTextField(
                value = bodyField,
                onValueChange = {
                    bodyField = it
                    viewModel.updateBody(it.text)
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = colors.ink,
                    fontSize = 18.sp,
                    lineHeight = 27.sp,
                ),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth().heightIn(min = 320.dp),
                decorationBox = { inner ->
                    if (bodyField.text.isEmpty()) {
                        Text(
                            text = "Write here",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                            color = colors.ghostText,
                        )
                    }
                    inner()
                },
            )
        }

        AnimatedVisibility(visible = keyboardOpen) {
            Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
                HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TideSpacing.s16, vertical = TideSpacing.s4),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TideSpacing.s8),
                ) {
                    SlimFormatText("B", "Bold") { wrapSelection("**") }
                    SlimFormatText("I", "Italic") { wrapSelection("*") }
                    SlimFormatIcon(PixelIconName.NOTES, "Bullet list") { prefixCurrentLine("• ") }
                    SlimFormatIcon(PixelIconName.CHECK, "Checklist") { prefixCurrentLine("☐ ") }
                    Spacer(modifier = Modifier.weight(1f))
                    SlimFormatIcon(PixelIconName.CALENDAR, stringResource(R.string.cd_link_date)) {
                        showDatePicker = true
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = (state.linkedDate ?: today)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TideTextAction(text = "Link", onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.setLinkedDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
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
}

@Composable
private fun SlimFormatIcon(
    pixelIcon: PixelIconName,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(TideSpacing.touchTarget)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PixelIcon(name = pixelIcon, tint = colors.ink, size = 18.dp)
    }
}

@Composable
private fun SlimFormatText(
    glyph: String,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(TideSpacing.touchTarget)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
    }
}
