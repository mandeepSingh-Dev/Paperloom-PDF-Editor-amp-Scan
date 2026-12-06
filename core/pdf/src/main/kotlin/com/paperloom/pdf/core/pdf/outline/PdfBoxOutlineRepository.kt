/**
 * Reads the embedded PDF outline through a short-lived PDFBox session (core:pdf, P15.5).
 */
package com.paperloom.pdf.core.pdf.outline

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.viewer.PdfOutlineRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfOutlineEntry
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import java.io.IOException
import java.util.IdentityHashMap
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Reads embedded sections and resolves only destinations in the current PDF. */
internal class PdfBoxOutlineRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val jobs: TempFileManager,
    private val dispatchers: DispatcherProvider
) : PdfOutlineRepository {
    /** @return the outline for [document], or a mapped PDF error when it cannot be read. */
    override suspend fun outline(document: PdfDocumentRef, password: String?): AppResult<List<PdfOutlineEntry>> =
        withContext(dispatchers.io) {
            jobs.createJob().flatMap { job ->
                try {
                    pdfCatching(passwordSupplied = !password.isNullOrEmpty()) {
                        loader.load(document, password, PdfMemory.light(job.directory)).use { pdf ->
                            pdf.readOutline()
                        }
                    }
                } finally {
                    withContext(NonCancellable) { jobs.endJob(job) }
                }
            }
        }
}

private suspend fun PDDocument.readOutline(): List<PdfOutlineEntry> {
    val first = documentCatalog.documentOutline?.firstChild ?: return emptyList()
    val pageIndices = IdentityHashMap<COSDictionary, Int>()
    val coroutine = currentCoroutineContext()
    pages.forEachIndexed { index, page ->
        coroutine.ensureActive()
        pageIndices[page.cosObject] = index
    }

    val pending = ArrayDeque<Pair<PDOutlineItem, Int>>()
    val visited = IdentityHashMap<COSDictionary, Unit>()
    val sections = mutableListOf<PdfOutlineEntry>()
    pending.addLast(first to 0)
    while (pending.isNotEmpty() && sections.size < Limits.MAX_ITEMS) {
        coroutine.ensureActive()
        val (item, depth) = pending.removeLast()
        // Linked outline dictionaries may repeat or point to an ancestor in malformed PDFs.
        if (visited.put(item.cosObject, Unit) != null) continue
        sections += PdfOutlineEntry(item.title.orEmpty(), depth, item.localPage(this, pageIndices))
        item.nextSibling?.let { pending.addLast(it to depth) }
        if (depth < Limits.MAX_DEPTH) item.firstChild?.let { pending.addLast(it to depth + 1) }
    }
    return sections
}

private fun PDOutlineItem.localPage(pdf: PDDocument, indices: Map<COSDictionary, Int>): Int? =
    try {
        findDestinationPage(pdf)?.let { indices[it.cosObject] }
    } catch (_: IOException) {
        // A broken target should leave its heading and child sections browsable.
        null
    } catch (_: IndexOutOfBoundsException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

private object Limits {
    const val MAX_ITEMS = 4_096
    const val MAX_DEPTH = 64
}
