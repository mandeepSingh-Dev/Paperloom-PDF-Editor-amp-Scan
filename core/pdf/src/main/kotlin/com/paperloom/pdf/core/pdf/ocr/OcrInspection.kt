/**
 * OCR preflight (core:pdf, P15.1). Identifies pages that already contain selectable text.
 */
package com.paperloom.pdf.core.pdf.ocr

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.ocr.OcrInspection
import com.paperloom.pdf.core.domain.ocr.OcrInspectionRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.Writer
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Reports how many pages need OCR.
 *
 * @param loader opens PdfBox documents.
 * @param jobs owns temporary scratch directories.
 * @param dispatchers runs PDF work off the main thread.
 */
internal class PdfOcrInspection @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val jobs: TempFileManager,
    private val dispatchers: DispatcherProvider
) : OcrInspectionRepository {
    /** @return page counts for [ref], or a catalogue error if the document cannot be opened. */
    override suspend fun inspect(ref: PdfDocumentRef): AppResult<OcrInspection> = withContext(dispatchers.io) {
        jobs.createJob().flatMap { job ->
            try {
                pdfCatching {
                    val header = loader.headerError(ref)
                    if (header != null) {
                        AppResult.Failure(header)
                    } else {
                        loader.load(ref, null, PdfMemory.light(job.directory)).use { document ->
                            val error = loader.structureError(document)
                            if (error != null) AppResult.Failure(error)
                            else AppResult.Success(OcrInspection(document.numberOfPages, imageOnlyPages(document).size))
                        }
                    }
                }.flatMap { it }
            } finally {
                withContext(NonCancellable) { jobs.endJob(job) }
            }
        }
    }
}

/**
 * Finds pages of [document] with no non-whitespace PDF text.
 *
 * @return zero-based page indices in document order.
 * @throws java.io.IOException when a text stream cannot be read.
 */
internal suspend fun imageOnlyPages(document: PDDocument): List<Int> {
    val hasText = BooleanArray(document.numberOfPages)
    val job = currentCoroutineContext()
    val stripper = object : PDFTextStripper() {
        override fun processPage(page: PDPage) {
            job.ensureActive()
            super.processPage(page)
        }

        override fun processTextPosition(text: TextPosition) {
            // Don't accumulate text positions or output any extracted text.
            val index = currentPageNo - 1
            if (!hasText[index] && text.unicode.orEmpty().any { !it.isWhitespace() }) hasText[index] = true
        }
    }
    stripper.writeText(document, DiscardText)
    return hasText.indices.filterNot { hasText[it] }
}

private object DiscardText : Writer() {
    override fun write(cbuf: CharArray, off: Int, len: Int) = Unit
    override fun flush() = Unit
    override fun close() = Unit
}
