/**
 * Turns page numbers back into compact range text such as "1-3,7" (`core:common`, session 8B).
 *
 * The other direction of [PageRangeParser]: Extract (P8.4) keeps its page grid and its range
 * field in step by formatting the grid's selection, and Split (P8.3) stores each part as range
 * text in `ToolOptions`. Pure Kotlin, no Android types.
 */
package com.paperloom.pdf.core.common.pagerange

/** Formats sorted page numbers as ranges. */
object PageRangeFormatter {

    /** Range separator readers see ("1–3"); [PageRangeParser] reads it as a hyphen. */
    const val DISPLAY_DASH: String = "–"

    /**
     * Joins runs of consecutive pages into ranges.
     *
     * @param pages 1-based page numbers in any order; duplicates are ignored.
     * @param dash text between the first and last page of a run: "-" (default) for stored options,
     *   [DISPLAY_DASH] for text shown in a field.
     * @param separator text between items: "," (default) for stored options, ", " for display.
     * @return e.g. "1-3,7", or "" for no pages.
     */
    fun format(pages: Collection<Int>, dash: String = "-", separator: String = ","): String {
        val sorted = pages.toSortedSet()
        if (sorted.isEmpty()) return ""
        val items = ArrayList<String>()
        var start = sorted.first()
        var previous = start
        // One pass over the sorted pages: a gap closes the current run.
        for (page in sorted.drop(1)) {
            if (page != previous + 1) {
                items += item(start, previous, dash)
                start = page
            }
            previous = page
        }
        items += item(start, previous, dash)
        return items.joinToString(separator)
    }

    /** "7" for a single page, "1-3" for a run. */
    private fun item(first: Int, last: Int, dash: String): String =
        if (first == last) first.toString() else "$first$dash$last"
}
