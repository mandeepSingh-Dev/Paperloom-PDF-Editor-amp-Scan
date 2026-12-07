/**
 * Resize's file card, physical dimensions, content mode and margin controls.
 */
package com.paperloom.pdf.feature.tools.pages.sizing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.ResizeContent
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.SelectedFileCard
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.R
import kotlin.math.roundToInt

/**
 * Shows the Resize Canvas choices for [state].
 *
 * @param onEvent receives changes to the draft.
 * @param onChange returns to file selection.
 * @param modifier controls the width and position.
 */
@Composable
internal fun ResizeControls(
    state: PageSizingState,
    onEvent: (SizingEvent) -> Unit,
    onChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    val file = state.file ?: return
    val draft = state.resize
    val pages = pluralStringResource(R.plurals.pages_tool_pages, state.count, state.count)
    val mixed = state.geometries.map { it.displayedWidth to it.displayedHeight }.distinct().size > 1
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        SelectedFileCard(
            name = file.name,
            details = if (mixed) stringResource(R.string.sizing_mixed_sizes, pages) else pages,
            thumbnail = PdfThumbnailRequest(file.ref),
            changeLabel = stringResource(R.string.sizing_change),
            onChange = onChange
        )
        Text(stringResource(R.string.sizing_new_size), style = PaperloomTheme.typography.labelLarge)
        PaperChoices(draft.paper, onEvent)
        if (draft.paper == ResizePaper.Custom) {
            Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
                Millimetres(draft.width, R.string.sizing_width, Modifier.weight(1f)) {
                    onEvent(SizingEvent.Number(SizingField.Width, it))
                }
                Millimetres(draft.height, R.string.sizing_height, Modifier.weight(1f)) {
                    onEvent(SizingEvent.Number(SizingField.Height, it))
                }
            }
        }
        Text(stringResource(R.string.sizing_content), style = PaperloomTheme.typography.labelLarge)
        ChipRow(
            labels = listOf(
                stringResource(R.string.sizing_fit),
                stringResource(R.string.sizing_stretch),
                stringResource(R.string.sizing_keep)
            ),
            selectedIndex = draft.content.ordinal,
            onSelect = { onEvent(SizingEvent.Content(ResizeContent.entries[it])) }
        )
        Millimetres(draft.margin, R.string.sizing_margin, Modifier.fillMaxWidth()) {
            onEvent(SizingEvent.Number(SizingField.Margin, it))
        }
    }
}

/** Shows the two-column Canvas size grid with metric dimensions on each card. */
@Composable
private fun PaperChoices(selected: ResizePaper, onEvent: (SizingEvent) -> Unit) {
    val gap = PaperloomTheme.spacing.xs
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(gap)) {
        ResizePaper.entries.chunked(PAPER_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { paper ->
                    OptionCard(
                        title = stringResource(paper.label()),
                        description = paper.dimensions(),
                        selected = paper == selected,
                        onClick = { onEvent(SizingEvent.Paper(paper)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Displays rounded metric measurements while retaining the preset's exact stored size. */
@Composable
private fun ResizePaper.dimensions(): String {
    val w = width
    val h = height
    return if (w == null || h == null) {
        stringResource(R.string.sizing_custom_hint)
    } else {
        stringResource(R.string.sizing_dimensions_mm, w.roundToInt(), h.roundToInt())
    }
}

/** One decimal input with a localized millimetres label. */
@Composable
private fun Millimetres(value: String, label: Int, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

/** The user's preset label. */
private fun ResizePaper.label(): Int = when (this) {
    ResizePaper.A4 -> R.string.sizing_a4
    ResizePaper.Letter -> R.string.sizing_letter
    ResizePaper.Legal -> R.string.sizing_legal
    ResizePaper.A5 -> R.string.sizing_a5
    ResizePaper.A3 -> R.string.sizing_a3
    ResizePaper.Custom -> R.string.sizing_custom
}

/** Columns in the Canvas preset grid. */
private const val PAPER_COLUMNS = 2
