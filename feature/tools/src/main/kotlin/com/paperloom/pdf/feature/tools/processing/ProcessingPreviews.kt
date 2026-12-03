/**
 * Light/dark previews of the Processing screen (`feature:tools`, P7.5 + P7.8): working on a page,
 * waiting to start (spinning ring), the cancel confirmation and the tool failure view. Sample data only.
 */
package com.paperloom.pdf.feature.tools.processing

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

private val previewFiles = listOf(PdfDocumentRef("content://preview/1"))

/** Wraps the Processing layout in the theme. */
@Composable
private fun ProcessingPreview(state: ProcessingUiState) {
    PaperloomTheme { ProcessingContent(state = state, onEvent = {}) }
}

@PreviewLightDark
@Composable
private fun ProcessingWorkingPreview() {
    ProcessingPreview(
        ProcessingUiState(
            tool = ToolRegistry[ToolId.Compress],
            files = previewFiles,
            phase = ProcessingPhase.Working(ToolProgress(ToolStep.Processing, 0.68f, page = 17, pageCount = 24))
        )
    )
}

@PreviewLightDark
@Composable
private fun ProcessingQueuedPreview() {
    ProcessingPreview(ProcessingUiState(tool = ToolRegistry[ToolId.CopyPdf], files = previewFiles))
}

@PreviewLightDark
@Composable
private fun ProcessingCancelDialogPreview() {
    ProcessingPreview(
        ProcessingUiState(
            tool = ToolRegistry[ToolId.Merge],
            files = previewFiles,
            phase = ProcessingPhase.Working(ToolProgress(ToolStep.Reading, null)),
            showCancelDialog = true
        )
    )
}

@PreviewLightDark
@Composable
private fun ProcessingFailedPreview() {
    ProcessingPreview(
        ProcessingUiState(
            tool = ToolRegistry[ToolId.Compress],
            files = previewFiles,
            phase = ProcessingPhase.Failed(AppError.ToolFailed().toUiMessage())
        )
    )
}
