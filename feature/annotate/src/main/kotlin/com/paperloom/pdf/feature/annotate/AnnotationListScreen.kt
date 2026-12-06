/**
 * Page-grouped annotation list (feature:annotate, P16.1).
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationId
import com.paperloom.pdf.core.model.annotation.AnnotationListKind
import com.paperloom.pdf.core.model.annotation.MarkupKind
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SettingsRow
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.system.PaperloomDialogBars
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import java.text.DateFormat
import java.util.Date

/**
 * Shows session edits and already saved PDF annotations, with page jumps.
 * @param state current editor data and annotation list status.
 * @param onEvent handles filters, page jumps, retry and dismissal.
 * @param modifier applied to the list content.
 */
@Composable
internal fun AnnotationListScreen(
    state: AnnotateUiState,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(
        onDismissRequest = { onEvent(AnnotatePanelEvent.Close) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PaperloomDialogBars()
        AnnotationListContent(state, onEvent, modifier)
    }
}

@Composable
private fun AnnotationListContent(
    state: AnnotateUiState,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = stampLabels()
    val rows = state.editor.document.annotations.map { it.listRow(labels) } +
        state.panels.stored.orEmpty().map {
            AnnotationRow(it.pageIndex, it.kind, it.contents, it.author, it.createdAtMillis)
        }
    val active = state.panels.filter
    val visible = rows.filter { it.kind.matches(active) }
    val pageCount = rows.asSequence().map { it.page }.toSet().size
    val pages = pluralStringResource(R.plurals.annotate_list_page_count, pageCount, pageCount)
    val spacing = PaperloomTheme.spacing
    Column(modifier.fillMaxSize().background(PaperloomTheme.colors.background).navigationBarsPadding()) {
        AppTopBar(
            title = stringResource(R.string.annotate_list_title),
            onBack = { onEvent(AnnotatePanelEvent.Close) }
        )
        Text(
            pluralStringResource(R.plurals.annotate_list_summary, rows.size, rows.size, pages),
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
            style = PaperloomTheme.typography.bodySmall,
            color = PaperloomTheme.colors.contentMuted
        )
        ChipRow(
            labels = listOf(
                stringResource(R.string.annotate_list_all),
                stringResource(R.string.annotate_list_highlights),
                stringResource(R.string.annotate_list_notes),
                stringResource(R.string.annotate_list_ink),
                stringResource(R.string.annotate_list_stamps)
            ),
            selectedIndex = active.ordinal,
            onSelect = { onEvent(AnnotatePanelEvent.Filter(AnnotationFilter.entries[it])) },
            modifier = Modifier.padding(spacing.md)
        )
        AnnotationRows(state, visible, onEvent, Modifier.weight(1f))
    }
}

@Composable
private fun AnnotationRows(
    state: AnnotateUiState,
    rows: List<AnnotationRow>,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val error = state.panels.error
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        if (error != null) item {
            ErrorView(
                error.copy(primaryAction = UiAction.Retry, secondaryAction = null),
                { onEvent(AnnotatePanelEvent.Open(AnnotationPanel.List)) }
            )
        } else if (state.panels.stored == null) {
            item { Text(stringResource(R.string.annotate_list_loading), color = PaperloomTheme.colors.contentMuted) }
        } else if (rows.isEmpty()) {
            item { EmptyView(stringResource(R.string.annotate_list_empty)) }
        }
        rows.groupBy { it.page }.toSortedMap().forEach { (page, annotations) ->
            item {
                Text(
                    stringResource(R.string.annotate_list_page, page + 1),
                    style = PaperloomTheme.textStyles.overline,
                    color = PaperloomTheme.colors.contentMuted
                )
            }
            items(annotations) {
                AnnotationListRow(it) { onEvent(AnnotatePanelEvent.Jump(it.page, it.id)) }
            }
        }
    }
}

@Composable
private fun AnnotationListRow(row: AnnotationRow, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val created = row.date?.let { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it)) }
    val label = stringResource(row.kind.label)
    val details = listOfNotNull(label, row.author.ifBlank { null }, created).joinToString(" · ")
    SettingsRow(
        title = details,
        modifier = modifier,
        onClick = onClick,
        subtitle = row.contents.ifBlank { null }
    )
}

private class AnnotationRow(
    val page: Int,
    val kind: AnnotationListKind,
    val contents: String = "",
    val author: String = "",
    val date: Long? = null,
    val id: AnnotationId? = null
)

private fun Annotation.listRow(labels: Map<StampKind, String>): AnnotationRow {
    val kind = when (this) {
        is Annotation.TextMarkup -> when (this.kind) {
            MarkupKind.Highlight -> AnnotationListKind.Highlight
            MarkupKind.Underline -> AnnotationListKind.Underline
            MarkupKind.StrikeOut -> AnnotationListKind.StrikeOut
        }
        is Annotation.FreeText -> AnnotationListKind.Text
        is Annotation.StickyNote -> AnnotationListKind.Note
        is Annotation.Stamp -> AnnotationListKind.Stamp
        is Annotation.Ink -> AnnotationListKind.Ink
        is Annotation.Shape -> AnnotationListKind.Shape
        is Annotation.Image -> AnnotationListKind.Picture
    }
    val contents = when (this) {
        is Annotation.FreeText -> text
        is Annotation.StickyNote -> text
        is Annotation.Stamp -> label ?: labels[this.kind].orEmpty()
        else -> ""
    }
    return AnnotationRow(pageIndex, kind, contents.take(SNIPPET_LIMIT), id = id)
}

private fun AnnotationListKind.matches(filter: AnnotationFilter): Boolean = when (filter) {
    AnnotationFilter.All -> true
    AnnotationFilter.Highlights -> this in MARKUP_KINDS
    AnnotationFilter.Notes -> this == AnnotationListKind.Note
    AnnotationFilter.Ink -> this == AnnotationListKind.Ink
    AnnotationFilter.Stamps -> this == AnnotationListKind.Stamp
}

private val AnnotationListKind.label: Int get() = when (this) {
    AnnotationListKind.Highlight -> R.string.annotate_markup_highlight
    AnnotationListKind.Underline -> R.string.annotate_markup_underline
    AnnotationListKind.StrikeOut -> R.string.annotate_markup_strike
    AnnotationListKind.Note -> R.string.annotate_place_note
    AnnotationListKind.Text -> R.string.annotate_tool_text
    AnnotationListKind.Ink -> R.string.annotate_list_ink
    AnnotationListKind.Shape -> R.string.annotate_tool_shapes
    AnnotationListKind.Stamp -> R.string.annotate_stamp_single
    AnnotationListKind.Picture -> R.string.annotate_place_image
}

@Preview
@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EmptyAnnotationListPreview() {
    PaperloomTheme {
        AnnotationListContent(
            AnnotateUiState(
                document = PdfDocumentRef("content://preview/document"),
                panels = AnnotatePanels(stored = emptyList())
            ),
            {}
        )
    }
}

private const val SNIPPET_LIMIT = 160

private val MARKUP_KINDS = setOf(
    AnnotationListKind.Highlight, AnnotationListKind.Underline, AnnotationListKind.StrikeOut
)
