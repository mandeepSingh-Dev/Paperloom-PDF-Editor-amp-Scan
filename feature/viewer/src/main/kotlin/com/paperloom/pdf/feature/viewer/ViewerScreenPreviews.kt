/**
 * `@Preview`s of the viewer (`feature:viewer`, P6.1): pages with the bars, immersive (bars
 * hidden), loading and error, light and dark. Sample data only; page images don't load in
 * previews, so pages show their blank sheets.
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

private val previewDocument = PdfDocumentRef("file:///preview/invoice.pdf")

private val previewOpen = ViewerUiState(
    document = previewDocument,
    title = "Invoice_March_2026.pdf",
    subtitle = UiText.Raw("3 pages · 2.4 MB"),
    pages = List(PreviewValues.PAGES) {
        PageSize(widthPt = PreviewValues.A4_WIDTH_PT, heightPt = PreviewValues.A4_HEIGHT_PT)
    },
    isLoading = false
)

/** Sample numbers (in an object so Detekt sees named constants, not magic numbers). */
private object PreviewValues {
    const val PAGES = 3
    const val A4_WIDTH_PT = 595f
    const val A4_HEIGHT_PT = 842f
}

@Composable
private fun ViewerPreview(state: ViewerUiState) {
    PaperloomTheme { Surface { ViewerContent(state = state, onEvent = {}) } }
}

@PreviewLightDark
@Composable
private fun ViewerPagesPreview() {
    ViewerPreview(previewOpen)
}

@PreviewLightDark
@Composable
private fun ViewerImmersivePreview() {
    ViewerPreview(previewOpen.copy(barsVisible = false, currentPage = 1, initialPage = 1))
}

@PreviewLightDark
@Composable
private fun ViewerLoadingPreview() {
    ViewerPreview(ViewerUiState(document = previewDocument, title = "Invoice_March_2026.pdf"))
}

@PreviewLightDark
@Composable
private fun ViewerErrorPreview() {
    ViewerPreview(
        ViewerUiState(
            document = previewDocument,
            title = "Invoice_March_2026.pdf",
            isLoading = false,
            error = AppError.Corrupt().toUiMessage()
        )
    )
}

private val previewThumbnailsOpen = ViewerUiState(
    document = previewDocument,
    title = "Invoice_March_2026.pdf",
    subtitle = UiText.Raw("9 pages · 2.4 MB"),
    pages = List(9) {
        PageSize(widthPt = PreviewValues.A4_WIDTH_PT, heightPt = PreviewValues.A4_HEIGHT_PT)
    },
    isLoading = false,
    currentPage = 3,
    showThumbnails = true
)

@PreviewLightDark
@Composable
private fun ViewerThumbnailsPreview() {
    PaperloomTheme { Surface { ViewerThumbnails(state = previewThumbnailsOpen, onEvent = {}) } }
}
