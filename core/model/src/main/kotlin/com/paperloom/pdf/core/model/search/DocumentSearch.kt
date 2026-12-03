/**
 * Values of "search in document" (`core:model`, P6.5, canvas `ViewerSearch`).
 *
 * `DocumentSearchRepository` (core:domain) takes a [SearchQuery] and streams [SearchProgress];
 * the viewer draws each [SearchMatch]'s [NormalizedRect]s over its page images and lists the
 * snippets in the results sheet. Pure Kotlin: rectangles are fractions of the displayed page, so
 * they work at any zoom and bitmap size. Matched text is user content, so every `toString` hides
 * it (ADR-007).
 */
package com.paperloom.pdf.core.model.search

/**
 * What to look for.
 *
 * @property text the words to find; leading/trailing spaces are ignored and runs of spaces count
 *   as one.
 * @property matchCase "Aa" chip: upper and lower case must match.
 * @property wholeWord "Whole word" chip: the match may not start or end inside a word.
 */
data class SearchQuery(val text: String, val matchCase: Boolean = false, val wholeWord: Boolean = false) {

    /** [text] trimmed with runs of whitespace collapsed to one space; what is actually searched. */
    val normalized: String get() = text.trim().replace(WHITESPACE, " ")

    /** Hides the typed words (ADR-007). */
    override fun toString(): String =
        "SearchQuery(length=${text.length}, matchCase=$matchCase, wholeWord=$wholeWord)"

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}

/**
 * A rectangle on a page as fractions of the displayed page (after rotation and crop box): 0,0 is
 * the top-left corner, 1,1 the bottom-right.
 *
 * @property left left edge, 0..1 of the page width.
 * @property top top edge, 0..1 of the page height.
 * @property right right edge, 0..1 of the page width.
 * @property bottom bottom edge, 0..1 of the page height.
 */
data class NormalizedRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * One place the query was found.
 *
 * @property pageIndex zero-based page.
 * @property rects highlight boxes, one per line the match spans.
 * @property before up to a few words of page text before the match (for the results sheet).
 * @property match the matched text as it appears on the page.
 * @property after up to a few words after the match.
 */
data class SearchMatch(
    val pageIndex: Int,
    val rects: List<NormalizedRect>,
    val before: String,
    val match: String,
    val after: String
) {
    /** Hides the page text (ADR-007). */
    override fun toString(): String = "SearchMatch(page=$pageIndex, rects=${rects.size})"
}

/**
 * Where a running search is. Emitted repeatedly while pages are searched; the last value has
 * [done] set.
 *
 * @property matches every match found so far, in page order.
 * @property pagesSearched pages looked at so far.
 * @property pageCount pages in the document.
 * @property pagesWithText pages searched so far that have any text; 0 when [done] means an
 *   image-only (scanned) PDF, which needs OCR (E26).
 * @property limitReached the search stopped early at the match limit; [matches] is not complete.
 * @property done every page has been searched (or the limit was reached).
 */
data class SearchProgress(
    val matches: List<SearchMatch>,
    val pagesSearched: Int,
    val pageCount: Int,
    val pagesWithText: Int,
    val limitReached: Boolean = false,
    val done: Boolean = false
) {
    /** Hides the matches' text (ADR-007). */
    override fun toString(): String =
        "SearchProgress(matches=${matches.size}, pages=$pagesSearched/$pageCount, text=$pagesWithText, done=$done)"
}
