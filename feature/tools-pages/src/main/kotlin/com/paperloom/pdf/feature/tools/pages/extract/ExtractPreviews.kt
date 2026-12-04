/**
 * Light/dark previews of the Extract pages screen (`feature:tools-pages`, P8.4): pages 1–3 and 7
 * selected (canvas sample), nothing selected (disabled button with the reason), a file that
 * needs a password (error view) and loading. Sample data only (canvas `Extract`).
 */
package com.paperloom.pdf.feature.tools.pages.extract

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

private val previewRef = PdfDocumentRef("content://preview/budget")

/** The canvas sample file (named arguments: detekt MagicNumber). */
private val previewFile =
    PagesToolFile(ref = previewRef, name = "Budget_Estimate.pdf", sizeBytes = 900_000, pageCount = 12)

/** A state for [previewFile]. */
private fun previewState(selected: Set<Int> = emptySet(), rangeText: String = "") = ExtractUiState(
    tool = ToolRegistry[ToolId.ExtractPages],
    ref = previewRef,
    file = previewFile,
    selected = selected,
    rangeText = rangeText
)

/** Wraps the Extract layout in the theme. */
@Composable
private fun ExtractPreview(state: ExtractUiState) {
    PaperloomTheme { ExtractContent(state = state, onEvent = {}, onBack = {}) }
}

@PreviewLightDark
@Composable
private fun ExtractSelectedPreview() {
    ExtractPreview(previewState(selected = setOf(1, 2, 3, 7), rangeText = "1–3, 7"))
}

@PreviewLightDark
@Composable
private fun ExtractNothingSelectedPreview() {
    ExtractPreview(previewState())
}

@PreviewLightDark
@Composable
private fun ExtractErrorPreview() {
    ExtractPreview(
        ExtractUiState(
            tool = ToolRegistry[ToolId.ExtractPages],
            ref = previewRef,
            loadError = AppError.PasswordRequired().toUiMessage()
        )
    )
}

@PreviewLightDark
@Composable
private fun ExtractLoadingPreview() {
    ExtractPreview(ExtractUiState(tool = ToolRegistry[ToolId.ExtractPages], ref = previewRef))
}
