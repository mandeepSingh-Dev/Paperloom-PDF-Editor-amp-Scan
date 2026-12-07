/**
 * Screen state of the Home tab (`feature:home`, P5.4).
 *
 * Built only by `HomeViewModel`; `HomeScreen` renders it as is. Texts are [UiText] so the
 * ViewModel stays free of `Context`.
 */
package com.paperloom.pdf.feature.home

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.UiMessage

/**
 * Everything the Home screen shows.
 *
 * @property greeting "Good morning / afternoon / evening".
 * @property continueReading the last opened document with a saved page, or null (card hidden).
 * @property recent rows of the Recent card: recently opened files, or the newest PDFs on the
 *   phone while nothing has been opened yet.
 * @property isLoading nothing to show in the Recent card yet → skeleton rows.
 * @property error why the Recent card is empty because listing failed, or null.
 * @property showCreateSheet the Create sheet (FAB) is open.
 * @property pinnedTools tools explicitly pinned to Home.
 */
data class HomeUiState(
    val greeting: Greeting = Greeting.Morning,
    val continueReading: ContinueItem? = null,
    val recent: List<RecentItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiMessage? = null,
    val showCreateSheet: Boolean = false,
    val pinnedTools: List<ToolId> = emptyList()
) {
    /** What the Recent card shows. */
    val recentBody: RecentBody
        get() = when {
            recent.isNotEmpty() -> RecentBody.Files
            isLoading -> RecentBody.Loading
            error != null -> RecentBody.Error
            else -> RecentBody.Empty
        }
}

/** The states of the Recent card. */
enum class RecentBody { Loading, Error, Empty, Files }

/**
 * The "Continue reading" card.
 *
 * @property ref the document.
 * @property name display name (user data, shown as is).
 * @property page 1-based page the user was on.
 * @property pageCount page count if known; without it the card shows "Page 14" and no progress.
 */
data class ContinueItem(val ref: PdfDocumentRef, val name: String, val page: Int, val pageCount: Int?) {
    /** Reading progress 0–1 for the card's bar; 0 when the page count is unknown. */
    val progress: Float
        get() = if (pageCount == null || pageCount <= 0) 0f else (page.toFloat() / pageCount).coerceIn(0f, 1f)

    /** Hides the name (ADR-007). */
    override fun toString(): String = "ContinueItem(<redacted>, page=$page of $pageCount)"
}

/**
 * One row of the Recent card.
 *
 * @property ref the document (list key, and what taps act on).
 * @property name display name (user data, shown as is).
 * @property details "2.4 MB · Today" (date = last opened, or last changed for library files).
 * @property thumbnail image model for `PdfThumbnail`.
 */
data class RecentItem(
    val ref: PdfDocumentRef,
    val name: String,
    val details: UiText,
    val thumbnail: PdfThumbnailRequest
) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "RecentItem(<redacted>)"
}
