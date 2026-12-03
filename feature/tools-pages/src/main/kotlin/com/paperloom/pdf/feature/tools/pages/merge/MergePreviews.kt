/**
 * Light/dark previews of the Merge screen (`feature:tools-pages`, P8.1): three files ready (one
 * with picked pages), too few files (disabled button with the reason), a file that can't be opened
 * with the inline error, and loading. Sample data only (canvas `Merge`).
 */
package com.paperloom.pdf.feature.tools.pages.merge

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Wraps the Merge layout in the theme. */
@Composable
private fun MergePreview(state: MergeUiState) {
    PaperloomTheme { MergeContent(state = state, onEvent = {}, onBack = {}) }
}

/** The canvas sample: three files, the second limited to pages 1–3 (named arguments: detekt MagicNumber). */
private val sampleItems = listOf(
    MergeItem(
        ref = PdfDocumentRef("content://preview/1"),
        name = "Project_Proposal_v3.pdf",
        sizeBytes = 4_200_000,
        pageCount = 24,
        selectedPages = 24
    ),
    MergeItem(
        ref = PdfDocumentRef("content://preview/2"),
        name = "Budget_Estimate.pdf",
        sizeBytes = 900_000,
        pageCount = 8,
        pages = "1-3",
        selectedPages = 3
    ),
    MergeItem(
        ref = PdfDocumentRef("content://preview/3"),
        name = "Signed_Agreement.pdf",
        sizeBytes = 2_000_000,
        pageCount = 9,
        selectedPages = 9
    )
)

@PreviewLightDark
@Composable
private fun MergeReadyPreview() {
    MergePreview(MergeUiState(tool = ToolRegistry[ToolId.Merge], items = sampleItems, isLoading = false))
}

@PreviewLightDark
@Composable
private fun MergeTooFewPreview() {
    MergePreview(MergeUiState(tool = ToolRegistry[ToolId.Merge], items = sampleItems.take(1), isLoading = false))
}

@PreviewLightDark
@Composable
private fun MergeErrorPreview() {
    val locked = MergeItem(
        ref = PdfDocumentRef("content://preview/4"),
        name = "Locked_Statement.pdf",
        sizeBytes = 1_100_000,
        error = AppError.PasswordRequired().toUiMessage().title
    )
    MergePreview(
        MergeUiState(
            tool = ToolRegistry[ToolId.Merge],
            items = sampleItems.take(2) + locked,
            isLoading = false,
            validationError = locked.error,
            makeA4 = true
        )
    )
}

@PreviewLightDark
@Composable
private fun MergeLoadingPreview() {
    MergePreview(MergeUiState(tool = ToolRegistry[ToolId.Merge], items = sampleItems.map { MergeItem(it.ref) }))
}
