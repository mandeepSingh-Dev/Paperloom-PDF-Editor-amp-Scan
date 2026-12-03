/**
 * `@Preview`s of search mode (`feature:viewer`, P6.5, canvas `ViewerSearch`): results with the
 * current match, still searching, and a scanned PDF with the "Run OCR" prompt, light and dark.
 * Sample data only; page images don't load in previews, so pages show their blank sheets with
 * the highlights on top.
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.model.search.SearchMatch
import com.paperloom.pdf.core.model.search.SearchQuery
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** A sample match on [page], [line] lines down the page. */
private fun previewMatch(page: Int, line: Int) = SearchMatch(
    pageIndex = page,
    rects = listOf(
        NormalizedRect(
            left = SearchPreviewValues.LEFT,
            top = SearchPreviewValues.FIRST_TOP + line * SearchPreviewValues.LINE_STEP,
            right = SearchPreviewValues.RIGHT,
            bottom = SearchPreviewValues.FIRST_TOP + line * SearchPreviewValues.LINE_STEP + SearchPreviewValues.HEIGHT
        )
    ),
    before = "the total amount due on this ",
    match = "invoice",
    after = " is payable within 30 days"
)

private val previewResults = SearchUiState(
    query = SearchQuery("invoice"),
    matches = listOf(previewMatch(0, 0), previewMatch(0, 2), previewMatch(1, 1), previewMatch(2, 0)),
    currentIndex = 1
)

private fun previewState(search: SearchUiState) = ViewerUiState(
    document = PdfDocumentRef("file:///preview/invoice.pdf"),
    title = "Invoice_March_2026.pdf",
    pages = List(SearchPreviewValues.PAGES) {
        PageSize(widthPt = SearchPreviewValues.A4_WIDTH_PT, heightPt = SearchPreviewValues.A4_HEIGHT_PT)
    },
    isLoading = false,
    search = search
)

/** Sample numbers (in an object so Detekt sees named constants, not magic numbers). */
private object SearchPreviewValues {
    const val PAGES = 3
    const val A4_WIDTH_PT = 595f
    const val A4_HEIGHT_PT = 842f
    const val LEFT = 0.12f
    const val RIGHT = 0.3f
    const val FIRST_TOP = 0.1f
    const val LINE_STEP = 0.06f
    const val HEIGHT = 0.025f
}

@Composable
private fun SearchPreview(search: SearchUiState) {
    PaperloomTheme { Surface { ViewerContent(state = previewState(search), onEvent = {}) } }
}

@PreviewLightDark
@Composable
private fun ViewerSearchResultsPreview() {
    SearchPreview(previewResults)
}

@PreviewLightDark
@Composable
private fun ViewerSearchSearchingPreview() {
    SearchPreview(SearchUiState(query = SearchQuery("quarterly"), isSearching = true))
}

@PreviewLightDark
@Composable
private fun ViewerSearchNoTextPreview() {
    SearchPreview(
        SearchUiState(query = SearchQuery("invoice"), noText = true, error = AppError.NoText().toUiMessage())
    )
}
