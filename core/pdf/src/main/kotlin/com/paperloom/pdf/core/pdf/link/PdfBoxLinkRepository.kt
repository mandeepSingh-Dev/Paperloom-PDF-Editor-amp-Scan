/**
 * Reads local PDF destinations and URI links without executing PDF actions (core:pdf, P15.7).
 */
package com.paperloom.pdf.core.pdf.link

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.viewer.PdfLinkRepository
import com.paperloom.pdf.core.model.geometry.PdfRect
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfLink
import com.paperloom.pdf.core.model.pdf.PdfLinkTarget
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.annotation.toGeometry
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionGoTo
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDNamedDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** PDFBox implementation of the one-page link read. */
internal class PdfBoxLinkRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val jobs: TempFileManager,
    private val dispatchers: DispatcherProvider
) : PdfLinkRepository {
    /** @return page links for [document], or an error mapped by PDFBox. */
    override suspend fun links(document: PdfDocumentRef, pageIndex: Int, password: String?): AppResult<List<PdfLink>> =
        withContext(dispatchers.io) {
            jobs.createJob().flatMap { job ->
                try {
                    pdfCatching(!password.isNullOrEmpty()) {
                        loader.load(document, password, PdfMemory.light(job.directory)).use { readLinks(it, pageIndex) }
                    }
                } finally {
                    withContext(NonCancellable) { jobs.endJob(job) }
                }
            }
        }
}

private fun readLinks(document: PDDocument, index: Int): List<PdfLink> {
    val page = document.getPage(index)
    val geometry = page.toGeometry()
    return page.annotations.filterIsInstance<PDAnnotationLink>().mapNotNull { link ->
        val rect = link.rectangle ?: return@mapNotNull null
        val left = minOf(rect.lowerLeftX, rect.upperRightX)
        val right = maxOf(rect.lowerLeftX, rect.upperRightX)
        val bottom = minOf(rect.lowerLeftY, rect.upperRightY)
        val top = maxOf(rect.lowerLeftY, rect.upperRightY)
        if (right > left && top > bottom) {
            val normalized = geometry.toNormalized(geometry.toPage(PdfRect(left, bottom, right, top)))
            PdfLink(normalized, target(document, link))
        } else {
            null
        }
    }
}

private fun target(document: PDDocument, link: PDAnnotationLink): PdfLinkTarget {
    val action = link.action
    if (action is PDActionURI) return action.getURI()?.let { PdfLinkTarget.Web(it) } ?: PdfLinkTarget.Unsupported
    val destination = link.destination ?: (action as? PDActionGoTo)?.destination
    val local = when (destination) {
        is PDNamedDestination -> document.documentCatalog.findNamedDestinationPage(destination)
        is PDPageDestination -> destination
        else -> null
    }
    val index = local?.retrievePageNumber()
    return index?.takeIf { it in 0 until document.numberOfPages }?.let { PdfLinkTarget.Page(it) }
        ?: PdfLinkTarget.Unsupported
}
