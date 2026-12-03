/**
 * Screen state of search mode in the viewer (`feature:viewer`, P6.5, canvas `ViewerSearch`).
 *
 * Built only by `DocumentSearcher`; the ViewModel copies it into `ViewerUiState.search` and the
 * screen renders it (search bar, highlights on the pages, results sheet). Holds the typed words
 * and page snippets, so `toString` hides them (ADR-007).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.model.search.SearchMatch
import com.paperloom.pdf.core.model.search.SearchQuery
import com.paperloom.pdf.core.ui.error.UiMessage

/**
 * Everything search mode shows.
 *
 * @property query typed text and the "Aa" / "Whole word" chips.
 * @property matches matches found so far, in page order.
 * @property currentIndex index into [matches] of the emphasised match; -1 when there is none.
 * @property isSearching pages are still being searched.
 * @property limitReached the search stopped at the match limit; the counter shows "1000+".
 * @property noText the search finished and no page has text: a scanned PDF; [error] then holds the
 *   E26 message and the sheet offers "Run OCR".
 * @property error why the search failed, or the E26 "no text" message (catalogue), or null.
 * @property resultsVisible the results list in the sheet is expanded.
 * @property navigation bumped each time the user moves to a match (next, previous, a result, the
 *   first match arriving), so the ViewModel scrolls to it once and not on every progress update.
 */
data class SearchUiState(
    val query: SearchQuery = SearchQuery(""),
    val matches: List<SearchMatch> = emptyList(),
    val currentIndex: Int = -1,
    val isSearching: Boolean = false,
    val limitReached: Boolean = false,
    val noText: Boolean = false,
    val error: UiMessage? = null,
    val resultsVisible: Boolean = true,
    val navigation: Int = 0
) {
    /** The emphasised match, or null. */
    val current: SearchMatch? get() = matches.getOrNull(currentIndex)

    /** Indices into [matches], grouped by page, for drawing each page's highlights. */
    val matchesByPage: Map<Int, List<Int>> = matches.indices.groupBy { matches[it].pageIndex }

    /** Number of pages with at least one match ("6 results in 3 pages"). */
    val pagesWithMatches: Int get() = matchesByPage.size

    /** True once something searchable is typed. */
    val hasQuery: Boolean get() = query.normalized.isNotEmpty()

    /** Hides the typed words and snippets (ADR-007). */
    override fun toString(): String =
        "SearchUiState(matches=${matches.size}, current=$currentIndex, searching=$isSearching, " +
            "noText=$noText, error=${error?.code})"
}
