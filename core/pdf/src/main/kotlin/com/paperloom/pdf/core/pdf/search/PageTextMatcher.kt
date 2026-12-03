/**
 * Finding a query in one page's text (`core:pdf`, P6.5 search).
 *
 * Pure functions over [PageText]: find each occurrence (case and whole-word options), merge the
 * matched characters' boxes into one rectangle per line, and cut a short snippet for the results
 * sheet. Used by `PdfBoxDocumentSearchRepository`; no I/O.
 */
package com.paperloom.pdf.core.pdf.search

import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.model.search.SearchMatch
import com.paperloom.pdf.core.model.search.SearchQuery
import kotlin.math.max
import kotlin.math.min

/** Matches queries against page text. */
internal object PageTextMatcher {

    /** Characters of context on each side of a match in the results sheet. */
    private const val SNIPPET_CHARS = 32

    /** Two boxes are on the same line when they overlap vertically by this share of the shorter one. */
    private const val SAME_LINE_OVERLAP = 0.5f

    /**
     * Every occurrence of [query] on [page], in reading order, at most [limit].
     *
     * Occurrences don't overlap ("aa" in "aaaa" is found twice). Case-insensitive matching uses
     * `regionMatches` semantics (`indexOf(ignoreCase)`), which compares character by character and
     * so keeps match positions aligned with the boxes even for letters whose lower case is longer.
     *
     * @param pageIndex zero-based page, copied into each match.
     * @return the matches; empty for a blank query or `limit <= 0`.
     */
    fun find(page: PageText, pageIndex: Int, query: SearchQuery, limit: Int): List<SearchMatch> {
        val needle = query.normalized
        val text = page.text
        val found = ArrayList<SearchMatch>()
        var from = 0
        while (needle.isNotEmpty() && found.size < limit) {
            val start = text.indexOf(needle, from, ignoreCase = !query.matchCase)
            if (start < 0) break
            val end = start + needle.length
            val accepted = !query.wholeWord || isWholeWord(text, start, end)
            if (accepted) found += toMatch(page, pageIndex, start, end)
            from = if (accepted) end else start + 1
        }
        return found
    }

    /** No letter or digit touches the match on either side. */
    private fun isWholeWord(text: String, start: Int, end: Int): Boolean {
        val before = text.getOrNull(start - 1)
        val after = text.getOrNull(end)
        return (before == null || !before.isLetterOrDigit()) && (after == null || !after.isLetterOrDigit())
    }

    private fun toMatch(page: PageText, pageIndex: Int, start: Int, end: Int): SearchMatch {
        val text = page.text
        return SearchMatch(
            pageIndex = pageIndex,
            rects = rects(page, start, end),
            before = snippetBefore(text, start),
            match = text.substring(start, end),
            after = snippetAfter(text, end)
        )
    }

    /** Merges the boxes of characters [start] until [end] into one rectangle per line. */
    private fun rects(page: PageText, start: Int, end: Int): List<NormalizedRect> {
        val rects = ArrayList<NormalizedRect>()
        var current: NormalizedRect? = null
        for (index in start until end) {
            val box = page.box(index) ?: continue
            current = when {
                current == null -> box
                sameLine(current, box) -> union(current, box)
                else -> {
                    rects += current
                    box
                }
            }
        }
        current?.let { rects += it }
        return rects
    }

    private fun sameLine(a: NormalizedRect, b: NormalizedRect): Boolean {
        val overlap = min(a.bottom, b.bottom) - max(a.top, b.top)
        val shorter = min(a.bottom - a.top, b.bottom - b.top)
        return overlap > shorter * SAME_LINE_OVERLAP
    }

    private fun union(a: NormalizedRect, b: NormalizedRect) = NormalizedRect(
        left = min(a.left, b.left),
        top = min(a.top, b.top),
        right = max(a.right, b.right),
        bottom = max(a.bottom, b.bottom)
    )

    /** Up to [SNIPPET_CHARS] before [start], starting at a word boundary when cut. */
    private fun snippetBefore(text: String, start: Int): String {
        val from = max(0, start - SNIPPET_CHARS)
        val raw = text.substring(from, start)
        val cut = if (from > 0) raw.substringAfter(' ', raw) else raw
        return cut.trimStart()
    }

    /** Up to [SNIPPET_CHARS] after [end], ending at a word boundary when cut. */
    private fun snippetAfter(text: String, end: Int): String {
        val to = min(text.length, end + SNIPPET_CHARS)
        val raw = text.substring(end, to)
        val cut = if (to < text.length) raw.substringBeforeLast(' ', raw) else raw
        return cut.trimEnd()
    }
}
