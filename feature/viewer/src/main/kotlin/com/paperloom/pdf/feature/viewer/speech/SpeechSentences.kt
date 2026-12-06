/**
 * Sentence boundaries and display bounds for text-to-speech (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.model.search.SelectablePageText
import java.text.BreakIterator
import java.util.Locale

/** The source text and bounded sentence spans of one page, retained only during playback. */
internal class SpeechPage(private val source: SelectablePageText, locale: Locale, private val maxLength: Int) {
    private val ranges = sentenceRanges(source.text, locale, maxLength)

    /** Number of speakable spans on the page. */
    val size: Int get() = ranges.size

    /** @return text in the selected [index] span, for the installed offline engine. */
    fun text(index: Int): String = source.text.substring(ranges[index])

    /** @return visible line rectangles for the selected [index] span. */
    fun bounds(index: Int): List<NormalizedRect> = buildList {
        var line: NormalizedRect? = null
        for (offset in ranges[index]) {
            val box = source.boxes[offset] ?: continue
            val previous = line
            line = if (previous != null && sameLine(previous, box)) {
                NormalizedRect(
                    minOf(previous.left, box.left),
                    minOf(previous.top, box.top),
                    maxOf(previous.right, box.right),
                    maxOf(previous.bottom, box.bottom)
                )
            } else {
                if (previous != null) add(previous)
                box
            }
        }
        line?.let(::add)
    }
}

private fun sentenceRanges(text: String, locale: Locale, maxLength: Int): List<IntRange> = buildList {
    val iterator = BreakIterator.getSentenceInstance(locale).apply { setText(text) }
    var start = iterator.first()
    var end = iterator.next()
    while (end != BreakIterator.DONE) {
        var first = start
        while (first < end) {
            val last = splitAt(text, first, end, maxLength)
            if ((first until last).any { text[it].isLetterOrDigit() }) add(first until last)
            first = last
        }
        start = end
        end = iterator.next()
    }
}

private fun splitAt(text: String, start: Int, end: Int, maxLength: Int): Int {
    if (end - start <= maxLength) return end
    val hardEnd = start + maxLength
    val space = (hardEnd - 1 downTo start + 1).firstOrNull { text[it].isWhitespace() }
    return space?.plus(1) ?: if (Character.isHighSurrogate(text[hardEnd - 1])) hardEnd - 1 else hardEnd
}

private fun sameLine(a: NormalizedRect, b: NormalizedRect): Boolean {
    val overlap = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
    return overlap > minOf(a.bottom - a.top, b.bottom - b.top) / 2f
}
