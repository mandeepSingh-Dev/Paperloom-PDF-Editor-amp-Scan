/**
 * Shared tool scaffold for Header & footer, Metadata and Bookmarks editing.
 */
package com.paperloom.pdf.feature.tools.pages.documentedit

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.DetailField
import com.paperloom.pdf.core.model.tool.DocumentDetailsDraft
import com.paperloom.pdf.core.model.tool.OutlineDraftRow
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

/**
 * Configures one document edit before starting Processing.
 *
 * @param onBack returns to the picker.
 * @param onStart hands the selected tool, file and private handle to Processing.
 * @param viewModel holds the in-memory edit draft.
 */
@Composable
internal fun DocumentEditScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: DocumentEditViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            DocumentEditEffect.Back -> onBack()
            is DocumentEditEffect.Run -> onStart(state.tool.id, listOf(state.ref), effect.options)
        }
    }
    EditContent(state, viewModel::onEvent, onBack)
}

/** Shows the requested editor, loader or catalogue error. */
@Composable
private fun EditContent(
    state: DocumentEditState,
    onEvent: (DocumentEditEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tool = state.tool.id
    val title = when (tool) {
        ToolId.Metadata -> R.string.doc_edit_details
        ToolId.Bookmarks -> R.string.doc_edit_bookmarks
        else -> R.string.doc_edit_bands
    }
    val action = if (tool == ToolId.HeaderFooter) {
        pluralStringResource(R.plurals.doc_edit_apply, state.pages, state.pages)
    } else {
        stringResource(R.string.doc_edit_save)
    }
    ToolScaffold(
        title = stringResource(title),
        subtitle = state.file?.name,
        cta = ToolCta(text = action, enabled = state.edit != null),
        onBack = onBack,
        onCta = { onEvent(DocumentEditEvent.Save) },
        gradient = state.tool.group.gradient,
        scrollable = tool != ToolId.Bookmarks,
        modifier = modifier
    ) {
        val error = state.error
        when {
            error != null -> ErrorView(error, { onEvent(DocumentEditEvent.Error(it)) }, Modifier.fillMaxWidth())
            state.file == null -> SkeletonLoader()
            tool == ToolId.Metadata -> DetailsEditor(state, onEvent)
            tool == ToolId.Bookmarks -> BookmarksEditor(state, onEvent)
            else -> BandsEditor(state, onEvent)
        }
    }
}

@PreviewLightDark
@Composable
private fun BandsPreview() {
    PaperloomTheme {
        EditContent(exampleState(ToolId.HeaderFooter).copy(bands = listOf("Studio", "", "", "", "", "{n}")), {}, {})
    }
}

@PreviewLightDark
@Composable
private fun DetailsPreview() {
    PaperloomTheme {
        val fields = mapOf(DetailField.Title to "Project")
        val details = DocumentDetailsDraft(fields, null, null, 1.7f, "PDF", true)
        EditContent(exampleState(ToolId.Metadata).copy(details = details, fields = fields), {}, {})
    }
}

@PreviewLightDark
@Composable
private fun BookmarksPreview() {
    PaperloomTheme {
        val rows = listOf(OutlineDraftRow(0, "Overview", 0, 0), OutlineDraftRow(1, "Goals", 1, 1))
        EditContent(exampleState(ToolId.Bookmarks).copy(rows = rows, originalRows = rows, selectedId = 0), {}, {})
    }
}

/** Preview data for [tool]. */
private fun exampleState(tool: ToolId): DocumentEditState {
    val ref = PdfDocumentRef("file:///preview.pdf")
    return DocumentEditState(ToolRegistry[tool], ref, PagesToolFile(ref, "Preview.pdf", -1L, 2))
}
