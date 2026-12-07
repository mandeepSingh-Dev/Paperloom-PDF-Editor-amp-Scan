/**
 * Embedded bookmark tree editor with branch moves, rename, target selection and deletion.
 */
package com.paperloom.pdf.feature.tools.pages.documentedit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R

/**
 * Shows the editable embedded outline and row actions for [state].
 *
 * @param onEvent handles actions against the in-memory draft.
 * @param modifier controls placement.
 */
@Composable
internal fun BookmarksEditor(
    state: DocumentEditState,
    onEvent: (DocumentEditEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val index = state.rows.indexOfFirst { it.id == state.selectedId }
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs)
        ) {
            if (state.rows.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.doc_edit_bookmarks_empty),
                        style = PaperloomTheme.typography.bodyMedium
                    )
                }
            }
            items(state.rows, key = { it.id }) { row ->
                OptionCard(
                    title = row.title.ifBlank { stringResource(R.string.doc_edit_unnamed) },
                    description = row.page?.let { stringResource(R.string.doc_edit_page_label, it + 1) }
                        ?: stringResource(R.string.doc_edit_no_page),
                    selected = state.selectedId == row.id,
                    modifier = Modifier.padding(start = spacing.xs * row.depth.coerceAtMost(VISIBLE_DEPTH)),
                    onClick = { onEvent(DocumentEditEvent.Select(row.id)) }
                )
            }
        }
        if (index >= 0) BookmarkActions(state, index, onEvent)
        SecondaryButton(
            text = stringResource(R.string.doc_edit_add_bookmark),
            onClick = { onEvent(DocumentEditEvent.OpenBookmark()) },
            enabled = state.rows.size < MAX_BOOKMARKS,
            modifier = Modifier.fillMaxWidth()
        )
    }
    state.bookmarkForm?.let { BookmarkSheet(it, state.pages, onEvent) }
}

/** Moves whole branches or edits just the selected row. */
@Composable
private fun BookmarkActions(state: DocumentEditState, index: Int, onEvent: (DocumentEditEvent) -> Unit) {
    val gap = PaperloomTheme.spacing.xxs
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        listOf(
            listOf(OutlineMove.Up, OutlineMove.Down),
            listOf(OutlineMove.Outdent, OutlineMove.Indent)
        ).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { move ->
                    SecondaryButton(
                        text = stringResource(move.label()),
                        onClick = { onEvent(DocumentEditEvent.Move(move)) },
                        enabled = state.rows.canMove(index, move),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            SecondaryButton(
                text = stringResource(R.string.doc_edit_edit_bookmark),
                onClick = { onEvent(DocumentEditEvent.OpenBookmark(state.rows[index].id)) },
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = stringResource(R.string.doc_edit_delete_bookmark),
                onClick = { onEvent(DocumentEditEvent.DeleteBookmark) },
                color = PaperloomTheme.colors.error,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Allows any local page number with a short chip strip around the current page. */
@Composable
private fun BookmarkSheet(form: BookmarkForm, pages: Int, onEvent: (DocumentEditEvent) -> Unit) {
    val title = if (form.id == null) R.string.doc_edit_add_bookmark else R.string.doc_edit_edit_bookmark
    AppBottomSheet(
        title = stringResource(title),
        onDismissRequest = { onEvent(DocumentEditEvent.CloseBookmark) }
    ) {
        OutlinedTextField(
            value = form.name,
            onValueChange = { onEvent(DocumentEditEvent.BookmarkInput(it, form.page)) },
            label = { Text(stringResource(R.string.doc_edit_bookmark_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.page,
            onValueChange = { onEvent(DocumentEditEvent.BookmarkInput(form.name, it)) },
            label = { Text(stringResource(R.string.doc_edit_target_page)) },
            supportingText = { Text(stringResource(R.string.doc_edit_page_range, pages)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (pages > 0) {
            val selected = form.page.toIntOrNull()
            val centre = (selected ?: 1).coerceIn(1, pages)
            val nearby = ((centre - PAGE_CHIP_RADIUS).coerceAtLeast(1)..(centre + PAGE_CHIP_RADIUS).coerceAtMost(pages))
                .toList()
            ChipRow(
                labels = nearby.map(Int::toString),
                selectedIndex = selected?.let(nearby::indexOf) ?: -1,
                onSelect = { onEvent(DocumentEditEvent.BookmarkInput(form.name, nearby[it].toString())) }
            )
        }
        PrimaryButton(
            text = stringResource(if (form.id == null) R.string.doc_edit_add_bookmark else R.string.doc_edit_save),
            onClick = { onEvent(DocumentEditEvent.SaveBookmark) },
            enabled = form.canSave(pages),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Localized branch move label. */
private fun OutlineMove.label(): Int = when (this) {
    OutlineMove.Up -> R.string.doc_edit_move_up
    OutlineMove.Down -> R.string.doc_edit_move_down
    OutlineMove.Indent -> R.string.doc_edit_indent
    OutlineMove.Outdent -> R.string.doc_edit_outdent
}

private const val VISIBLE_DEPTH = 6
private const val PAGE_CHIP_RADIUS = 2
