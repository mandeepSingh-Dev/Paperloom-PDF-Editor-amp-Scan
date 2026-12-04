/**
 * Compact text form of a page order (`core:model`, P8.2 Page organizer, session 8C).
 *
 * The organizer's result (which original page goes where, and how far it is turned) travels as
 * one short string inside `ToolOptions.Organize`, through the Processing route and the
 * WorkManager job input (10 KB `Data` limit), so it must stay small even for long files. Pages
 * are written 1-based, as runs: "1-12" (in order), "12-1" (reversed), "5,5" (duplicated), with
 * `r90` / `r180` / `r270` after a page or run for extra clockwise rotation ("3-4r90"). A typical
 * edit of a 300-page file stays under 100 characters; only a fully shuffled and rotated file of
 * about 1,000 pages comes near the job limit.
 *
 * Pure Kotlin, used by the organizer screen (`feature:tools-pages`) to encode and by
 * `core:pdf` `OrganizeProcessor` to decode. The format is stored in queued jobs: only ever extend it.
 */
package com.paperloom.pdf.core.model.tool

import com.paperloom.pdf.core.model.pages.PageSource
import com.paperloom.pdf.core.model.pages.PlannedPage

/** Encoder and decoder of the organizer's page text. All functions are pure. */
object OrganizePages {

    private const val QUARTER_TURN = 90
    private const val FULL_TURN = 360
    private const val SEPARATOR = ","
    private const val RANGE = '-'
    private const val ROTATION = 'r'

    /**
     * @param pages the planned result; every page must come from the edited file
     *   ([PageSource.Original]); rotations are 0, 90, 180 or 270.
     * @return the text, or null if [pages] is empty or holds a blank / imported page (the organizer
     *   never makes those).
     */
    fun encode(pages: List<PlannedPage>): String? {
        if (pages.isEmpty()) return null
        val entries = pages.map { page ->
            val source = page.source as? PageSource.Original ?: return null
            source.pageIndex to page.rotationDelta
        }
        val tokens = ArrayList<String>()
        var start = 0
        while (start < entries.size) {
            val end = runEnd(entries, start)
            tokens += token(entries[start].first, entries[end].first, entries[start].second)
            start = end + 1
        }
        return tokens.joinToString(SEPARATOR)
    }

    /**
     * @param text text from [encode].
     * @param pageCount pages in the file the text was made for.
     * @return the planned pages, or null if [text] is malformed, empty, names a page outside
     *   1..[pageCount] or a rotation that isn't a quarter turn.
     */
    fun decode(text: String, pageCount: Int): List<PlannedPage>? {
        if (text.isBlank() || pageCount < 1) return null
        val result = ArrayList<PlannedPage>()
        for (raw in text.split(SEPARATOR)) {
            val parsed = parseToken(raw.trim(), pageCount) ?: return null
            result += parsed
        }
        return result.ifEmpty { null }
    }

    /**
     * The last index of the run that starts at [start]: following entries with the same rotation
     * whose page goes on by exactly +1 (or exactly −1) each step.
     */
    private fun runEnd(entries: List<Pair<Int, Int>>, start: Int): Int {
        val (firstPage, rotation) = entries[start]
        if (start + 1 >= entries.size) return start
        val step = entries[start + 1].first - firstPage
        // Only +1 / −1 steps form a run; anything else (incl. a duplicate, step 0) is its own token.
        if ((step != 1 && step != -1) || entries[start + 1].second != rotation) return start
        var end = start + 1
        while (end + 1 < entries.size &&
            entries[end + 1].second == rotation &&
            entries[end + 1].first - entries[end].first == step
        ) {
            end++
        }
        return end
    }

    /** "3", "3-7", "7-3", each with an optional "r90" suffix (0-based in, 1-based out). */
    private fun token(fromIndex: Int, toIndex: Int, rotation: Int): String {
        val pages = if (fromIndex == toIndex) "${fromIndex + 1}" else "${fromIndex + 1}$RANGE${toIndex + 1}"
        return if (rotation == 0) pages else "$pages$ROTATION$rotation"
    }

    /** One token back to pages; null if anything about it is off. */
    private fun parseToken(token: String, pageCount: Int): List<PlannedPage>? {
        val rotationAt = token.indexOf(ROTATION)
        val pagesPart = if (rotationAt >= 0) token.substring(0, rotationAt) else token
        val rotation = (if (rotationAt >= 0) token.substring(rotationAt + 1).toIntOrNull() else 0) ?: return null
        if (rotation < 0 || rotation >= FULL_TURN || rotation % QUARTER_TURN != 0) return null
        val bounds = pagesPart.split(RANGE)
        if (bounds.size > 2) return null
        val from = bounds.first().toIntOrNull() ?: return null
        val to = (if (bounds.size == 2) bounds[1].toIntOrNull() else from) ?: return null
        if (from !in 1..pageCount || to !in 1..pageCount) return null
        val pages = if (from <= to) (from..to) else (from downTo to)
        return pages.map { PlannedPage(PageSource.Original(it - 1), rotation) }
    }
}
