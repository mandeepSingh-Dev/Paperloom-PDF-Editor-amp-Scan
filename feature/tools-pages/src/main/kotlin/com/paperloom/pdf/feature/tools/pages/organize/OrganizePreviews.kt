/**
 * Light/dark previews of the Page organizer (`feature:tools-pages`, P8.2): three pages selected
 * with one turned and one moved (canvas sample), nothing selected (dimmed dock), a file that
 * needs a password (error view) and loading. Sample data only (canvas `Organize`).
 */
package com.paperloom.pdf.feature.tools.pages.organize

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pages.PageOp
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

private val previewRef = PdfDocumentRef("content://preview/proposal")

/** The canvas sample file (named arguments: detekt MagicNumber). */
private val previewFile =
    PagesToolFile(ref = previewRef, name = "Project_Proposal_v3.pdf", sizeBytes = 2_400_000, pageCount = 24)

/** A loaded state after [ops], with [selected] keys. */
private fun previewState(ops: List<PageOp> = emptyList(), selected: Set<Long> = emptySet()) = OrganizeUiState(
    tool = ToolRegistry[ToolId.Organize],
    ref = previewRef,
    file = previewFile,
    ops = ops,
    pages = OrganizeEngine.replay(previewFile.pageCount, ops).orEmpty(),
    selected = selected
)

/** Wraps the organizer layout in the theme. */
@Composable
private fun OrganizePreview(state: OrganizeUiState) {
    PaperloomTheme { OrganizeContent(state = state, onEvent = {}) }
}

@PreviewLightDark
@Composable
private fun OrganizeSelectedPreview() {
    OrganizePreview(
        previewState(
            ops = listOf(PageOp.Rotate(positions = listOf(2), degrees = 90), PageOp.Move(from = 5, to = 1)),
            selected = setOf(1L, 3L, 4L)
        )
    )
}

@PreviewLightDark
@Composable
private fun OrganizeNothingSelectedPreview() {
    OrganizePreview(previewState())
}

@PreviewLightDark
@Composable
private fun OrganizeErrorPreview() {
    OrganizePreview(
        OrganizeUiState(
            tool = ToolRegistry[ToolId.Organize],
            ref = previewRef,
            loadError = AppError.PasswordRequired().toUiMessage()
        )
    )
}

@PreviewLightDark
@Composable
private fun OrganizeLoadingPreview() {
    OrganizePreview(OrganizeUiState(tool = ToolRegistry[ToolId.Organize], ref = previewRef))
}
