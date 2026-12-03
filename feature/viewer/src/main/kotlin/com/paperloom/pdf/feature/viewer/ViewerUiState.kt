/**
 * Screen state of the viewer (`feature:viewer`, P6.1).
 *
 * Built only by `ViewerViewModel`; `ViewerScreen` renders it as is. Zoom and pan change every
 * frame during a gesture, so they live in the screen's `ViewerZoomState`; only the settled zoom is
 * reported back (to be remembered with the page).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.ui.error.UiMessage

/**
 * Everything the viewer shows.
 *
 * @property document the open PDF.
 * @property title file name for the top bar (user data, shown as is); empty if unknown.
 * @property subtitle "3 pages · 2.4 MB", or null before the document is open.
 * @property pages size of every page, in order; empty until open.
 * @property isLoading the document is being opened.
 * @property error why it couldn't be opened, or null.
 * @property initialPage zero-based page to start on (the remembered one).
 * @property initialZoom zoom to start with (the remembered one; 1 = fit width).
 * @property currentPage zero-based page in the middle of the screen.
 * @property barsVisible top bar, dock, page pill and fast-scroll handle are shown (a tap hides
 *   them, with the system bars).
 */
data class ViewerUiState(
    val document: PdfDocumentRef,
    val title: String = "",
    val subtitle: UiText? = null,
    val pages: List<PageSize> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiMessage? = null,
    val initialPage: Int = 0,
    val initialZoom: Float = 1f,
    val currentPage: Int = 0,
    val barsVisible: Boolean = true
) {
    /** Number of pages; 0 until open. */
    val pageCount: Int get() = pages.size

    /** What fills the screen. */
    val body: ViewerBody
        get() = when {
            isLoading -> ViewerBody.Loading
            error != null -> ViewerBody.Error
            else -> ViewerBody.Pages
        }

    /**
     * Image model for page [index] rendered [widthPx] wide (the app's fetcher renders it).
     */
    fun pageImage(index: Int, widthPx: Int): PdfPageRequest = PdfPageRequest(document, index, widthPx)

    /** Hides the name (ADR-007). */
    override fun toString(): String =
        "ViewerUiState(pages=$pageCount, loading=$isLoading, error=${error?.code}, page=$currentPage)"
}

/** The states of the viewer's main area. */
enum class ViewerBody { Loading, Error, Pages }
