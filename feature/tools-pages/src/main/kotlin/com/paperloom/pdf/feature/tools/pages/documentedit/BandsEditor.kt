/**
 * Header and footer slots, token insertion, and upright first-page preview.
 */
package com.paperloom.pdf.feature.tools.pages.documentedit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.model.tool.HeaderTokens
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Edits [state]'s six independent slots and previews the expanded first page.
 *
 * @param onEvent mutates the edit draft.
 * @param modifier controls editor placement.
 */
@Composable
internal fun BandsEditor(
    state: DocumentEditState,
    onEvent: (DocumentEditEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        BandPreview(state)
        Text(stringResource(R.string.doc_edit_header), style = PaperloomTheme.typography.titleSmall)
        BandFields(state.bands, start = 0, onEvent = onEvent)
        Text(stringResource(R.string.doc_edit_footer), style = PaperloomTheme.typography.titleSmall)
        BandFields(state.bands, start = BAND_COLUMNS, onEvent = onEvent)
        Text(stringResource(R.string.doc_edit_insert), style = PaperloomTheme.typography.labelLarge)
        val tokens = listOf(HeaderTokens.NUMBER, HeaderTokens.TOTAL, HeaderTokens.DATE, HeaderTokens.NAME)
        ChipRow(
            labels = listOf(
                stringResource(R.string.doc_edit_page_token),
                stringResource(R.string.doc_edit_total_token),
                stringResource(R.string.doc_edit_date_token),
                stringResource(R.string.doc_edit_file_token)
            ),
            selectedIndex = -1,
            onSelect = { onEvent(DocumentEditEvent.Token(tokens[it])) }
        )
    }
}

/** Renders three fields from [start] and makes the field's focus the token target. */
@Composable
private fun BandFields(bands: List<String>, start: Int, onEvent: (DocumentEditEvent) -> Unit) {
    val labels = listOf(R.string.doc_edit_left, R.string.doc_edit_centre, R.string.doc_edit_right)
    Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
        labels.forEachIndexed { offset, label ->
            val index = start + offset
            OutlinedTextField(
                value = bands[index],
                onValueChange = { onEvent(DocumentEditEvent.Band(index, it)) },
                label = { Text(stringResource(label)) },
                singleLine = true,
                modifier = Modifier.weight(1f).onFocusChanged {
                    if (it.isFocused) onEvent(DocumentEditEvent.Focus(index))
                }
            )
        }
    }
}

/** Draws a bounded preview of the first page with the same token values and alignments. */
@Composable
private fun BandPreview(state: DocumentEditState) {
    val file = state.file ?: return
    val ratio = (file.firstPageSize?.aspectRatio ?: DEFAULT_ASPECT).coerceIn(MIN_ASPECT, MAX_ASPECT)
    val date = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).format(LocalDate.now()) }
    val text = state.bands.map { HeaderTokens.expand(it, 1, state.pages, date, file.name) }
    val width = PaperloomTheme.sizes.cropPreviewHeight * ratio
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.widthIn(max = width).fillMaxWidth()) {
            PdfPageImage(
                model = PdfPageRequest(state.ref, 0, PREVIEW_PIXELS),
                aspectRatio = ratio,
                contentDescription = stringResource(R.string.doc_edit_preview)
            )
            BandPreviewRow(text.take(BAND_COLUMNS), Modifier.align(Alignment.TopCenter))
            BandPreviewRow(text.drop(BAND_COLUMNS), Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** Left, centre and right text slots shown over PDF paper. */
@Composable
private fun BandPreviewRow(text: List<String>, modifier: Modifier) {
    val alignments = listOf(TextAlign.Left, TextAlign.Center, TextAlign.Right)
    Row(modifier.fillMaxWidth().padding(PaperloomTheme.spacing.xs)) {
        text.forEachIndexed { index, value ->
            Text(
                text = value,
                modifier = Modifier.weight(1f),
                color = Color.Black,
                style = PaperloomTheme.typography.labelSmall,
                textAlign = alignments[index],
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private const val PREVIEW_PIXELS = 480
private const val DEFAULT_ASPECT = 0.707f
private const val MIN_ASPECT = 0.125f
private const val MAX_ASPECT = 8f
