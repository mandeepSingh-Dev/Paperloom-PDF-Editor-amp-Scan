/**
 * Light/dark previews of the Split screen (`feature:tools-pages`, P8.3): "By ranges" with three
 * parts (canvas sample), "Every 4 pages", "By file size" with One ZIP, a one-page file (disabled
 * button with the reason), a file that needs a password (error view) and loading. Sample data
 * only (canvas `Split`).
 */
package com.paperloom.pdf.feature.tools.pages.split

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

private val previewRef = PdfDocumentRef("content://preview/proposal")

/** The canvas sample file (named arguments: detekt MagicNumber). */
private val previewFile =
    PagesToolFile(ref = previewRef, name = "Project_Proposal_v3.pdf", sizeBytes = 5_800_000, pageCount = 12)

/** A loaded state for [file]. */
private fun previewState(
    choice: SplitChoice,
    file: PagesToolFile = previewFile,
    cuts: List<Int> = emptyList(),
    asZip: Boolean = false
) = SplitUiState(
    tool = ToolRegistry[ToolId.Split],
    ref = previewRef,
    file = file,
    choice = choice,
    cuts = cuts,
    asZip = asZip
)

/** Wraps the Split layout in the theme. */
@Composable
private fun SplitPreview(state: SplitUiState) {
    PaperloomTheme { SplitContent(state = state, onEvent = {}, onBack = {}) }
}

@PreviewLightDark
@Composable
private fun SplitRangesPreview() {
    SplitPreview(previewState(SplitChoice.Ranges, cuts = listOf(3, 8)))
}

@PreviewLightDark
@Composable
private fun SplitEveryPreview() {
    SplitPreview(previewState(SplitChoice.EveryN))
}

@PreviewLightDark
@Composable
private fun SplitBySizeZipPreview() {
    SplitPreview(previewState(SplitChoice.BySize, asZip = true))
}

@PreviewLightDark
@Composable
private fun SplitOnePagePreview() {
    SplitPreview(previewState(SplitChoice.Ranges, file = previewFile.copy(pageCount = 1), cuts = emptyList()))
}

@PreviewLightDark
@Composable
private fun SplitErrorPreview() {
    SplitPreview(
        SplitUiState(
            tool = ToolRegistry[ToolId.Split],
            ref = previewRef,
            loadError = AppError.PasswordRequired().toUiMessage()
        )
    )
}

@PreviewLightDark
@Composable
private fun SplitLoadingPreview() {
    SplitPreview(SplitUiState(tool = ToolRegistry[ToolId.Split], ref = previewRef))
}
