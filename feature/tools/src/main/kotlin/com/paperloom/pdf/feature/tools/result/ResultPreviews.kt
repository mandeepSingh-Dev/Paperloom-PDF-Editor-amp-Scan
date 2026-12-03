/**
 * Light/dark previews of the Result screen (P7.6) and the Save as sheet body (P7.7) in
 * `feature:tools`: a compressed file with its size line, loading, several outputs, the delete
 * confirmation; Save as with a name conflict, a name error and the Replace original mode.
 * Sample data only.
 */
package com.paperloom.pdf.feature.tools.result

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.saveas.SaveAsRequest
import com.paperloom.pdf.feature.tools.saveas.SaveAsSheetContent
import com.paperloom.pdf.feature.tools.saveas.SaveAsUiState
import com.paperloom.pdf.feature.tools.saveas.SaveLocation
import com.paperloom.pdf.feature.tools.saveas.SaveMode

private val previewInput = PdfDocumentRef("content://preview/in")

private val compressed = ResultFile(
    ref = PdfDocumentRef("file:///preview/Project_Proposal_v3_compressed.pdf"),
    name = "Project_Proposal_v3_compressed.pdf",
    sizeBytes = 7_900_000,
    pageCount = 24
)

/** Wraps the Result layout in the theme. */
@Composable
private fun ResultPreview(state: ResultUiState) {
    PaperloomTheme { ResultContent(state = state, onEvent = {}) }
}

@PreviewLightDark
@Composable
private fun ResultCompressPreview() {
    ResultPreview(
        ResultUiState(
            tool = ToolRegistry[ToolId.Compress],
            inputs = listOf(previewInput),
            files = listOf(compressed),
            sizeChange = SizeChange(beforeBytes = 24_600_000, afterBytes = 7_900_000),
            continueWith = continueWithFor(ToolId.Compress, 1)
        )
    )
}

@PreviewLightDark
@Composable
private fun ResultLoadingPreview() {
    ResultPreview(
        ResultUiState(
            tool = ToolRegistry[ToolId.CopyPdf],
            inputs = listOf(previewInput),
            files = listOf(ResultFile(PdfDocumentRef("file:///preview/a.pdf"))),
            continueWith = continueWithFor(ToolId.CopyPdf, 1)
        )
    )
}

@PreviewLightDark
@Composable
private fun ResultMultiFilePreview() {
    ResultPreview(
        ResultUiState(
            tool = ToolRegistry[ToolId.Split],
            inputs = listOf(previewInput),
            files = listOf(
                compressed.copy(
                    ref = PdfDocumentRef("file:///preview/1.pdf"),
                    name = "Report_part1.pdf",
                    pageCount = 3
                ),
                compressed.copy(
                    ref = PdfDocumentRef("file:///preview/2.pdf"),
                    name = "Report_part2.pdf",
                    pageCount = 5,
                    saved = SavedCopy(PdfDocumentRef("content://preview/saved"), SaveLocation.Downloads)
                )
            ),
            continueWith = continueWithFor(ToolId.Split, 2)
        )
    )
}

@PreviewLightDark
@Composable
private fun ResultDeleteDialogPreview() {
    ResultPreview(
        ResultUiState(
            tool = ToolRegistry[ToolId.Compress],
            inputs = listOf(previewInput),
            files = listOf(compressed),
            deleteIndex = 0
        )
    )
}

/** Wraps the Save as body in the theme on the sheet's surface. */
@Composable
private fun SaveAsPreview(state: SaveAsUiState) {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            SaveAsSheetContent(
                state = state,
                onEvent = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.md)
            )
        }
    }
}

private val previewRequest = SaveAsRequest(
    source = compressed.ref,
    suggestedName = "Invoice_March_2026_compressed",
    original = previewInput
)

@PreviewLightDark
@Composable
private fun SaveAsConflictPreview() {
    SaveAsPreview(
        SaveAsUiState(
            request = previewRequest,
            name = "Invoice_March_2026_compressed",
            conflict = PdfDocumentRef("content://preview/existing")
        )
    )
}

@PreviewLightDark
@Composable
private fun SaveAsErrorPreview() {
    SaveAsPreview(
        SaveAsUiState(
            request = previewRequest.copy(original = null),
            name = "Invoice?",
            error = AppError.NameInvalid().toUiMessage().body
        )
    )
}

@PreviewLightDark
@Composable
private fun SaveAsReplaceOriginalPreview() {
    SaveAsPreview(
        SaveAsUiState(
            request = previewRequest,
            name = "Invoice_March_2026_compressed",
            mode = SaveMode.ReplaceOriginal,
            originalName = "Invoice_March_2026.pdf",
            isSaving = true
        )
    )
}
