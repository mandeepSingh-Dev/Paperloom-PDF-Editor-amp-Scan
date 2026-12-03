/**
 * Page text with a box for every character (`core:pdf`, P6.5 search).
 *
 * [PageTextExtractor] fills it from PdfBox; `PageTextMatcher` finds the query in [PageText.text]
 * and turns character ranges into highlight rectangles with [PageText.box]. Kept in memory by
 * `PdfBoxDocumentSearchRepository` for the last document searched. Holds user content: never
 * logged (ADR-007).
 */
package com.paperloom.pdf.core.pdf.search

import com.paperloom.pdf.core.model.search.NormalizedRect

/**
 * The text of one page.
 *
 * @property text the page's characters in reading order (PdfBox "sort by position"), words and
 *   lines separated by single spaces.
 * @param boxes four floats per character of [text] (left, top, right, bottom as fractions of the
 *   displayed page); NaN for the separator spaces, which have no glyph.
 */
internal class PageText(val text: String, private val boxes: FloatArray) {

    /** True if the page has any visible character; false for scanned (image-only) pages. */
    val hasText: Boolean get() = text.any { !it.isWhitespace() }

    /**
     * Box of the character at [index] of [text], or null for a separator.
     *
     * @param index position in [text]; must be in range.
     */
    fun box(index: Int): NormalizedRect? {
        val base = index * FLOATS_PER_BOX
        if (boxes[base].isNaN()) return null
        return NormalizedRect(boxes[base], boxes[base + 1], boxes[base + 2], boxes[base + 3])
    }

    /** Box layout shared with the extractor. */
    companion object {
        /** left, top, right, bottom. */
        const val FLOATS_PER_BOX = 4
    }
}
