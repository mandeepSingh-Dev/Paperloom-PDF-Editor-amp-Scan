/** Counts PDF text by page without retaining the entire extracted document. */
package com.paperloom.pdf.core.pdf.tools.batchb

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.tool.WordStatistics
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.StringWriter
import java.text.BreakIterator
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Counts only the selected pages, using Unicode-aware word boundaries. */
internal suspend fun PDDocument.countWords(range: String?): AppResult<WordStatistics> {
    if (range != null && range.isBlank()) return AppResult.Failure(AppError.InvalidRange(numberOfPages))
    val coroutine = currentCoroutineContext()
    return ToolDocuments.pageIndices(range.orEmpty(), numberOfPages).flatMap { indices ->
        val counter = TextStatisticsWriter(coroutine)
        for (run in indices.runs()) {
            counter.startPage = run.first + 1
            counter.endPage = run.last + 1
            counter.writeText(this, counter.writer)
        }
        AppResult.Success(counter.report(indices.size))
    }
}

private fun List<Int>.runs(): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    for (index in this) {
        val last = ranges.lastOrNull()
        if (last != null && index == last.last + 1) ranges[ranges.lastIndex] = last.first..index
        else ranges.add(index..index)
    }
    return ranges
}

private class TextStatisticsWriter(private val coroutine: CoroutineContext) : PDFTextStripper() {
    val writer = StringWriter()
    private val boundaries = BreakIterator.getWordInstance()
    private var words = 0L
    private var characters = 0L
    private var nonWhitespace = 0L
    private var pagesWithText = 0

    override fun startPage(page: PDPage) {
        coroutine.ensureActive()
        writer.buffer.setLength(0)
        super.startPage(page)
    }

    override fun endPage(page: PDPage) {
        val text = writer.toString().trimEnd('\r', '\n')
        if (text.isNotBlank()) pagesWithText++
        countCharacters(text)
        countBoundaries(text)
        super.endPage(page)
    }

    private fun countCharacters(text: String) {
        var offset = 0
        while (offset < text.length) {
            val code = text.codePointAt(offset)
            characters++
            if (!Character.isWhitespace(code) && !Character.isSpaceChar(code)) nonWhitespace++
            offset += Character.charCount(code)
        }
    }

    private fun countBoundaries(text: String) {
        boundaries.setText(text)
        var start = boundaries.first()
        var end = boundaries.next()
        while (end != BreakIterator.DONE) {
            if (hasWord(text, start, end)) words++
            start = end
            end = boundaries.next()
        }
    }

    private fun hasWord(text: String, start: Int, end: Int): Boolean {
        var offset = start
        while (offset < end) {
            val code = text.codePointAt(offset)
            if (Character.isLetterOrDigit(code)) return true
            offset += Character.charCount(code)
        }
        return false
    }

    fun report(pages: Int): WordStatistics =
        WordStatistics(words, characters, nonWhitespace, pages, (pages - pagesWithText).coerceAtLeast(0))
}
