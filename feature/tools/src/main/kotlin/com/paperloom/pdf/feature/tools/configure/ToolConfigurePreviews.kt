/**
 * Light/dark previews of the generic configure screen (`feature:tools`, P7.4): an unbuilt tool
 * (disabled button with the reason), an inline validation error, and loading. Sample data only.
 */
package com.paperloom.pdf.feature.tools.configure

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Wraps the configure layout in the theme. */
@Composable
private fun ConfigurePreview(state: ToolConfigureUiState) {
    PaperloomTheme { ToolConfigureContent(state = state, onEvent = {}, onBack = {}) }
}

@PreviewLightDark
@Composable
private fun ConfigureComingSoonPreview() {
    ConfigurePreview(
        ToolConfigureUiState(
            tool = ToolRegistry[ToolId.Compress],
            files = listOf(PdfDocumentRef("content://preview/1")),
            isLoading = false,
            singleName = "Project_Proposal_v3.pdf",
            totalBytes = 24_600_000,
            totalPages = 24
        )
    )
}

@PreviewLightDark
@Composable
private fun ConfigureErrorPreview() {
    ConfigurePreview(
        ToolConfigureUiState(
            tool = ToolRegistry[ToolId.Merge],
            files = listOf(PdfDocumentRef("content://preview/1"), PdfDocumentRef("content://preview/2")),
            isLoading = false,
            totalBytes = 3_100_000,
            validationError = AppError.FileNotFound().toUiMessage().title
        )
    )
}

@PreviewLightDark
@Composable
private fun ConfigureLoadingPreview() {
    ConfigurePreview(
        ToolConfigureUiState(tool = ToolRegistry[ToolId.Split], files = listOf(PdfDocumentRef("content://preview/1")))
    )
}
