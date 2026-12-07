/**
 * PDF text selection geometry and events (feature:viewer, P15.2).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.model.search.SelectablePageText
import kotlin.math.max
import kotlin.math.min

/**
 * Display geometry for a selection within [pageIndex], in normalized page coordinates.
 * @property lines one rectangle per selected line.
 * @property first the first word's initial glyph.
 * @property last the last word's final glyph.
 * @property canHighlight whether the PDF allows annotation edits.
 */
@Immutable
data class ViewerTextSelection(
    val pageIndex: Int,
    val lines: List<NormalizedRect>,
    val first: NormalizedRect,
    val last: NormalizedRect,
    val canHighlight: Boolean
)

/** Selection gestures and toolbar actions handled by the Viewer. */
sealed interface TextSelectionEvent : ViewerEvent {
    /** Selects the word under normalized coordinates [x], [y] on [pageIndex]. */
    data class Start(val pageIndex: Int, val x: Float, val y: Float) : TextSelectionEvent

    /** Selects the first word on [pageIndex] when using accessibility actions. */
    data class StartAtBeginning(val pageIndex: Int) : TextSelectionEvent

    /** Moves the first or last handle to the word nearest normalized coordinates [x], [y]. */
    data class Move(val first: Boolean, val x: Float, val y: Float) : TextSelectionEvent

    /** Moves the indicated endpoint by one word for accessibility services. */
    data class Step(val first: Boolean, val forward: Boolean) : TextSelectionEvent

    /** Dismisses gesture and selection UI. */
    data object Clear : TextSelectionEvent

    /** Copies the current selection. */
    data object Copy : TextSelectionEvent

    /** Shares the current selection through Android's chooser. */
    data object Share : TextSelectionEvent

    /** Sends the current selection to local translation. */
    data object Translate : TextSelectionEvent

    /** Opens the existing annotation editor with this selection highlighted. */
    data object Highlight : TextSelectionEvent
}

/** Keeps one selected word range and its source page in memory for handle updates. */
internal class SelectedPdfWords(private val page: SelectablePageText, private val pageIndex: Int) {
    private var start = 0
    private var end = 0

    /** @return selected text in PDF reading order, with visible line breaks. */
    fun text(): String = buildString {
        var previous: NormalizedRect? = null
        for (index in start..end) {
            val box = page.boxes[index]
            if (box != null && previous != null && !sameLine(previous, box)) {
                if (lastOrNull() == ' ') setLength(length - 1)
                append('\n')
            }
            append(page.text[index])
            if (box != null) previous = box
        }
    }

    /** @return initial word selection, or null when the press misses text. */
    fun select(position: TextSelectionEvent.Start?): ViewerTextSelection? {
        val index = if (position == null) page.boxes.indexOfFirst { it != null }
        else nearest(position.x, position.y)
        if (index < 0) return null
        val box = checkNotNull(page.boxes[index])
        return if (position == null || distance(box, position.x, position.y) < HIT_DISTANCE) {
            val range = word(index)
            start = range.first
            end = range.last
            geometry()
        } else {
            null
        }
    }

    /** @return selection geometry if a handle moved to a different word. */
    fun move(event: TextSelectionEvent.Move): ViewerTextSelection? {
        val index = nearest(event.x, event.y)
        return if (index >= 0 && updateEndpoint(event.first, word(index))) geometry() else null
    }

    /** @return the changed selection after moving the indicated handle one word, or null at its limit. */
    fun step(event: TextSelectionEvent.Step): ViewerTextSelection? {
        val range = word(if (event.first) start else end)
        val candidates = if (event.forward) {
            (range.last + 1)..page.boxes.lastIndex
        } else {
            (range.first - 1) downTo 0
        }
        val index = candidates.firstOrNull { page.boxes[it] != null }
        return if (index != null && updateEndpoint(event.first, word(index))) geometry() else null
    }

    private fun updateEndpoint(first: Boolean, range: IntRange): Boolean {
        val previous = if (first) start else end
        if (first) start = min(range.first, word(end).first)
        else end = max(range.last, word(start).last)
        return previous != if (first) start else end
    }

    private fun nearest(x: Float, y: Float): Int {
        var best = -1
        var bestDistance = Float.POSITIVE_INFINITY
        page.boxes.forEachIndexed { index, box ->
            if (box != null) {
                val distance = distance(box, x, y)
                if (distance < bestDistance) {
                    best = index
                    bestDistance = distance
                }
            }
        }
        return best
    }

    private fun word(index: Int): IntRange {
        var left = index
        var right = index
        while (left > 0 && page.boxes[left - 1] != null) left--
        while (right < page.boxes.lastIndex && page.boxes[right + 1] != null) right++
        return left..right
    }

    private fun geometry(): ViewerTextSelection {
        val lines = mutableListOf<NormalizedRect>()
        for (index in start..end) {
            val box = page.boxes[index] ?: continue
            val last = lines.lastOrNull()
            if (last != null && sameLine(last, box)) lines[lines.lastIndex] = merge(last, box)
            else lines.add(box)
        }
        return ViewerTextSelection(
            pageIndex,
            lines,
            checkNotNull(page.boxes[start]),
            checkNotNull(page.boxes[end]),
            page.canHighlight
        )
    }

    private companion object {
        const val HIT_DISTANCE = 0.03f
        const val LINE_OVERLAP = 0.5f

        fun distance(box: NormalizedRect, x: Float, y: Float): Float =
            maxOf(box.left - x, x - box.right, 0f) + maxOf(box.top - y, y - box.bottom, 0f)

        fun sameLine(a: NormalizedRect, b: NormalizedRect): Boolean =
            min(a.bottom, b.bottom) - max(a.top, b.top) > min(a.bottom - a.top, b.bottom - b.top) * LINE_OVERLAP

        fun merge(a: NormalizedRect, b: NormalizedRect): NormalizedRect =
            NormalizedRect(min(a.left, b.left), min(a.top, b.top), max(a.right, b.right), max(a.bottom, b.bottom))
    }
}
