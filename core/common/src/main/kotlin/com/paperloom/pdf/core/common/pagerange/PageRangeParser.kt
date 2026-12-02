/**
 * Parses page-range text such as "1-3, 7, 10-12" (`core:common`, P3.2).
 *
 * Used by ViewModels behind `PageRangeField` (core:ui) to validate what the user typed, and later
 * by the page tools (split, extract, delete; Phase 8) to turn the same text into page numbers.
 * Pure Kotlin with no Android types, so it is unit-tested on the JVM.
 */
package com.paperloom.pdf.core.common.pagerange

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult

/** Turns user-typed page ranges into a sorted list of 1-based page numbers. */
object PageRangeParser {

    /**
     * Parses [text] for a document with [pageCount] pages.
     *
     * Accepted: single pages ("7") and inclusive ranges ("1-3") separated by commas. Spaces are
     * ignored, an en dash or em dash counts as a hyphen (keyboards and autocorrect insert them),
     * and empty items between commas ("1,,3" or a trailing comma) are skipped. Overlaps and
     * duplicates are merged.
     *
     * @param text what the user typed.
     * @param pageCount pages in the document, at least 1.
     * @return [AppResult.Success] with distinct page numbers in ascending order, or
     *   [AppResult.Failure] with [AppError.InvalidRange] (E43) when the text is blank, has an item
     *   that isn't a page or range, a page outside 1..[pageCount], or a backwards range ("5-2").
     */
    fun parse(text: String, pageCount: Int): AppResult<List<Int>> {
        // A sorted set merges overlaps ("1-5, 3-7") and keeps ascending order for the tools.
        // Any invalid item makes the whole input invalid (null), as does a blank input.
        val ranges = if (pageCount < 1) {
            listOf(null)
        } else {
            normalise(text).split(ITEM_SEPARATOR).filter { it.isNotEmpty() }.map { parseItem(it, pageCount) }
        }
        val pages = if (ranges.any { it == null }) {
            emptySet()
        } else {
            ranges.filterNotNull().flatMapTo(sortedSetOf()) { it }
        }
        return if (pages.isEmpty()) {
            AppResult.Failure(AppError.InvalidRange(maxPage = pageCount))
        } else {
            AppResult.Success(pages.toList())
        }
    }

    /** Strips whitespace and maps dash look-alikes to '-'. */
    private fun normalise(text: String): String = buildString(text.length) {
        for (char in text) {
            when {
                char.isWhitespace() -> Unit
                char in DASHES -> append(RANGE_SEPARATOR)
                else -> append(char)
            }
        }
    }

    /**
     * One item: "7" or "1-3". Returns null if it isn't valid for [pageCount].
     * `toIntOrNull` also rejects numbers too large for an Int, so huge input can't overflow.
     */
    private fun parseItem(item: String, pageCount: Int): IntRange? {
        val bounds = item.split(RANGE_SEPARATOR)
        val range = when (bounds.size) {
            1 -> bounds[0].toIntOrNull()?.let { it..it }

            2 -> {
                val start = bounds[0].toIntOrNull()
                val end = bounds[1].toIntOrNull()
                if (start == null || end == null || start > end) null else start..end
            }

            else -> null
        } ?: return null
        return range.takeIf { it.first >= 1 && it.last <= pageCount }
    }

    private const val ITEM_SEPARATOR = ','
    private const val RANGE_SEPARATOR = '-'

    /** En dash and em dash, which some keyboards substitute for a typed hyphen. */
    private val DASHES = setOf('-', '–', '—')
}
