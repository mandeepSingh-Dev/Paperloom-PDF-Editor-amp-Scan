/**
 * Page-aware sticky note entry in feature:annotate.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Edits note text on [page] before confirming it as one undoable change.
 * @param entry current note entry.
 * @param page zero-based page number, when known.
 * @param onEvent receives edits, confirmation and dismissal.
 * @param modifier applied to the sheet.
 */
@Composable
internal fun NoteEditor(entry: TextEntry, page: Int?, onEvent: (AnnotateEvent) -> Unit, modifier: Modifier = Modifier) {
    AppBottomSheet(
        title = if (page == null) stringResource(R.string.annotate_note_title)
        else stringResource(R.string.annotate_note_page, page + 1),
        onDismissRequest = { onEvent(AnnotatePlaceEvent.TextEntryDismissed) },
        modifier = modifier
    ) {
        NoteEditorContent(entry.text, entry.canConfirm, onEvent)
    }
}

@Composable
private fun NoteEditorContent(
    text: String,
    canConfirm: Boolean,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        OutlinedTextField(
            value = text,
            onValueChange = { onEvent(AnnotatePlaceEvent.TextEntryChanged(it)) },
            label = { Text(stringResource(R.string.annotate_note_hint)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = MIN_NOTE_LINES,
            maxLines = MAX_NOTE_LINES
        )
        PrimaryButton(
            text = stringResource(R.string.annotate_text_done),
            enabled = canConfirm,
            onClick = { onEvent(AnnotatePlaceEvent.TextEntryConfirmed) },
            modifier = Modifier.fillMaxWidth().padding(top = PaperloomTheme.spacing.md)
        )
    }
}

@Preview
@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NoteEditorPreview() {
    PaperloomTheme { NoteEditorContent("", false, {}) }
}

private const val MIN_NOTE_LINES = 4
private const val MAX_NOTE_LINES = 8
