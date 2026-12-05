/**
 * Snaps a finger drag to the text lines under it (`core:domain`, P11.4 text markup).
 *
 * Highlight, underline and strikethrough don't follow the finger like ink: they cover the
 * characters from where the drag started to where it ended, in reading order, one rectangle per
 * text line (the PDF `/QuadPoints` of the P11.5 writer). The Annotate screen gets the page's
 * character boxes from `AnnotationContentRepository.glyphBoxes`, converts them to page space and
 * calls [snapToTextLines] for the live preview and once more on finger up. Pure Kotlin.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * The text lines a drag from [start] to [end] covers.
 *
 * The drag must start on or near text ([reachPt]); the end snaps to the nearest character
 * wherever it is, so a drag that runs past the end of a line still stops at its last word.
 * Characters between the two (inclusive, in reading order) are merged per line.
 *
 * @param glyphs character boxes in page space, in reading order (empty-area boxes are ignored).
 * @param start where the finger went down, in page points.
 * @param end where it is now (or was lifted).
 * @param reachPt how far from the nearest character the drag may start, in page points.
 * @return one rectangle per line, top to bottom; empty when the drag didn't start on text or the
 *   page has none (a scanned page).
 */
fun snapToTextLines(glyphs: List<PageRect>, start: PagePoint, end: PagePoint, reachPt: Float): List<PageRect> {
    val boxes = glyphs.filter { it.width > 0f && it.height > 0f }
    val from = boxes.nearestIndex(start, reachPt)
    val to = boxes.nearestIndex(end, Float.MAX_VALUE)
    return if (from < 0 || to < 0) emptyList() else linesOf(boxes.subList(min(from, to), max(from, to) + 1))
}

/** Index of the box closest to [point] within [reach], or -1. A point inside a box is distance 0. */
private fun List<PageRect>.nearestIndex(point: PagePoint, reach: Float): Int {
    var best = -1
    var bestDistance = reach
    forEachIndexed { index, box ->
        val distance = box.distanceTo(point)
        if (distance <= bestDistance) {
            best = index
            bestDistance = distance
        }
    }
    return best
}

/** Shortest distance from [point] to this rectangle (0 inside). */
private fun PageRect.distanceTo(point: PagePoint): Float {
    val dx = max(max(left - point.x, 0f), point.x - right)
    val dy = max(max(top - point.y, 0f), point.y - bottom)
    return hypot(dx, dy)
}

/**
 * Merges consecutive boxes into lines. A box joins the current line when its vertical middle is
 * inside the line and it doesn't jump back to the left by more than a line height (which is
 * what a wrap to the next line or column looks like when two lines overlap slightly).
 */
private fun linesOf(glyphs: List<PageRect>): List<PageRect> {
    val lines = ArrayList<PageRect>()
    var current: PageRect? = null
    for (glyph in glyphs) {
        val line = current
        current = if (line != null && glyph.continues(line)) {
            PageRect(
                left = min(line.left, glyph.left),
                top = min(line.top, glyph.top),
                right = max(line.right, glyph.right),
                bottom = max(line.bottom, glyph.bottom)
            )
        } else {
            line?.let(lines::add)
            glyph
        }
    }
    current?.let(lines::add)
    return lines
}

/** True when this character box carries on [line] (see [linesOf]). */
private fun PageRect.continues(line: PageRect): Boolean {
    val middle = (top + bottom) / 2f
    return middle in line.top..line.bottom && left >= line.right - line.height
}
