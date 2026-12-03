/**
 * `@Preview`s of the Home tab (`feature:home`, P5.4): full screen with the continue-reading card,
 * loading, empty, error and the first-launch look (no card), light and dark. Sample data only.
 */
package com.paperloom.pdf.feature.home

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

private const val PREVIEW_PAGE = 14
private const val PREVIEW_PAGES = 40

private fun previewRecent(count: Int) = List(count) { index ->
    val ref = PdfDocumentRef("file:///preview/$index.pdf")
    RecentItem(
        ref = ref,
        name = "Document_${index + 1}.pdf",
        details = UiText.Raw("1.2 MB · Today"),
        thumbnail = PdfThumbnailRequest(ref)
    )
}

@Composable
private fun HomePreview(state: HomeUiState) {
    PaperloomTheme { Surface { HomeContent(state = state, onEvent = {}) } }
}

@PreviewLightDark
@Composable
private fun HomeFullPreview() {
    HomePreview(
        HomeUiState(
            greeting = Greeting.Evening,
            continueReading = ContinueItem(
                ref = PdfDocumentRef("file:///preview/rental.pdf"),
                name = "Rental_Agreement.pdf",
                page = PREVIEW_PAGE,
                pageCount = PREVIEW_PAGES
            ),
            recent = previewRecent(3),
            isLoading = false
        )
    )
}

@PreviewLightDark
@Composable
private fun HomeFirstLaunchPreview() {
    HomePreview(HomeUiState(greeting = Greeting.Morning, recent = previewRecent(3), isLoading = false))
}

@PreviewLightDark
@Composable
private fun HomeLoadingPreview() {
    HomePreview(HomeUiState())
}

@PreviewLightDark
@Composable
private fun HomeEmptyPreview() {
    HomePreview(HomeUiState(isLoading = false))
}

@PreviewLightDark
@Composable
private fun HomeErrorPreview() {
    HomePreview(HomeUiState(isLoading = false, error = AppError.ReadFailed().toUiMessage()))
}
