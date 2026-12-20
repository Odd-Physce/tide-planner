package com.tide.app.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.app.core.designsystem.PixelEmptyState
import com.tide.app.core.designsystem.TideSpacing
import com.tide.app.core.designsystem.TideThemeTokens
import androidx.compose.ui.unit.sp
import com.tide.app.core.model.TideNote
import com.tide.app.core.time.DateTimeFormatters

@Composable
fun NotesScreen(
    contentPadding: PaddingValues,
    horizontalMargin: Dp,
    onOpenNote: (Long) -> Unit,
    onShowUndoSnackbar: (String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = TideThemeTokens.colors

    val pinned = remember(state.notes) { state.notes.filter { it.pinned } }
    val others = remember(state.notes) { state.notes.filter { !it.pinned } }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(colors.background),
        contentPadding = contentPadding,
    ) {
        if (state.notes.isEmpty()) {
            item(key = "notes_empty") {
                PixelEmptyState(
                    message = "no notes yet. capture a quiet thought.",
                    actionLabel = "new note",
                    onAction = { onOpenNote(0L) },
                )
            }
        } else {
            if (pinned.isNotEmpty()) {
                item(key = "pinned_label") {
                    Text(
                        text = "PINNED",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(horizontal = horizontalMargin, vertical = TideSpacing.s8),
                    )
                    HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                }
                items(pinned, key = { "note_${it.id}" }, contentType = { "note_row" }) { note ->
                    NoteHairlineRow(note = note, horizontalMargin = horizontalMargin, onClick = { onOpenNote(note.id) })
                }
                if (others.isNotEmpty()) {
                    item(key = "all_label") {
                        Text(
                            text = "NOTES",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(
                                top = TideSpacing.s16,
                                bottom = TideSpacing.s8,
                                start = horizontalMargin,
                                end = horizontalMargin,
                            ),
                        )
                        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
                    }
                }
            }
            items(others, key = { "note_${it.id}" }, contentType = { "note_row" }) { note ->
                NoteHairlineRow(note = note, horizontalMargin = horizontalMargin, onClick = { onOpenNote(note.id) })
            }
        }
    }
}

@Composable
private fun NoteHairlineRow(
    note: TideNote,
    horizontalMargin: Dp,
    onClick: () -> Unit,
) {
    val colors = TideThemeTokens.colors
    val dateLabel = note.linkedDate?.let { DateTimeFormatters.formatCompactDueDate(it) }
        ?: DateTimeFormatters.formatRelativeEdited(note.updatedAt)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TideSpacing.minRowHeight)
                .padding(horizontal = horizontalMargin, vertical = TideSpacing.s12),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(TideSpacing.s12),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TideSpacing.s4),
            ) {
                Text(
                    text = note.title.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (note.body.isNotBlank()) {
                    Text(
                        text = note.body.replace("**", "").replace("*", "").replace('\n', ' '),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
                maxLines = 1,
            )
        }
        HorizontalDivider(thickness = TideSpacing.borderWidth, color = colors.hairline)
    }
}
