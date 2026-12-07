/** Bounded PDF text extraction for on-device translation. */
package com.paperloom.pdf.core.pdf.tools.batch

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.IOException
import java.io.Writer
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Plain text or an expected reason why a selection cannot be translated. */
internal sealed interface TranslationInput {
    data class Ready(val text: String) : TranslationInput {
        override fun toString(): String = "TranslationInput.Ready(<redacted>)"
    }
    data object NoText : TranslationInput
    data object TooLong : TranslationInput
    data object InvalidPages : TranslationInput
}

/** Extracts selected text in document order, stopping before the bounded preview grows too large. */
internal suspend fun PDDocument.readTranslationText(range: String?): TranslationInput {
    if (range != null && range.isBlank()) return TranslationInput.InvalidPages
    val pages = (ToolDocuments.pageIndices(range.orEmpty(), numberOfPages) as? AppResult.Success)?.value
        ?: return TranslationInput.InvalidPages
    val writer = BoundedTranslationWriter()
    val stripper = InterruptibleStripper(currentCoroutineContext()).apply { sortByPosition = true }
    try {
        for (run in pages.contiguousRuns()) {
            stripper.startPage = run.first + 1
            stripper.endPage = run.last + 1
            stripper.writeText(this, writer)
        }
    } catch (_: TranslationTextLimit) {
        return TranslationInput.TooLong
    }
    val text = writer.text()
    return if (text.isBlank()) TranslationInput.NoText else TranslationInput.Ready(text)
}

private fun List<Int>.contiguousRuns(): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    for (page in this) {
        val previous = ranges.lastOrNull()
        if (previous != null && page == previous.last + 1) {
            ranges[ranges.lastIndex] = previous.first..page
        } else {
            ranges.add(page..page)
        }
    }
    return ranges
}

private class InterruptibleStripper(private val coroutine: CoroutineContext) : PDFTextStripper() {
    override fun startPage(page: PDPage) {
        coroutine.ensureActive()
        super.startPage(page)
    }
}

private class BoundedTranslationWriter : Writer() {
    private val text = StringBuilder()

    fun text(): String = text.toString().trim()

    override fun write(chars: CharArray, offset: Int, count: Int) {
        if (count > TRANSLATION_TEXT_LIMIT - text.length) throw TranslationTextLimit()
        text.append(chars, offset, count)
    }

    override fun flush() = Unit
    override fun close() = Unit
}

private class TranslationTextLimit : IOException()

/** Maximum source characters delivered to the translation preview. */
internal const val TRANSLATION_TEXT_LIMIT = 30_000
