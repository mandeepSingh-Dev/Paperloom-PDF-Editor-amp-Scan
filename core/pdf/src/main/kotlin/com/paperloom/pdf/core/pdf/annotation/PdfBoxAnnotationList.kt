/**
 * PDFBox metadata reader for the Annotate list (core:pdf, P16.1).
 */
package com.paperloom.pdf.core.pdf.annotation

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.annotation.AnnotationListRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.model.annotation.AnnotationListKind
import com.paperloom.pdf.core.model.annotation.EmbeddedAnnotation
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.annotation.write.annotationNamePrefix
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationMarkup
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Reads common annotation subtypes without importing or rewriting their appearances. */
internal class PdfBoxAnnotationList @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider
) : AnnotationListRepository {
    /** @return the embedded entries in [document] or a catalogue read error. */
    override suspend fun list(
        document: PdfDocumentRef,
        password: String?,
        sessionTag: String
    ): AppResult<List<EmbeddedAnnotation>> = withContext(dispatchers.io) {
        tempFiles.createJob().flatMap { job ->
            try {
                pdfCatching(passwordSupplied = !password.isNullOrEmpty()) {
                    loader.load(document, password, PdfMemory.light(job.directory)).use { pdf ->
                        val error = loader.structureError(pdf)
                        if (error == null) AppResult.Success(readEmbedded(pdf, annotationNamePrefix(sessionTag)))
                        else AppResult.Failure(error)
                    }
                }.flatMap { it }
            } finally {
                withContext(NonCancellable) { tempFiles.endJob(job) }
            }
        }
    }
}

private suspend fun readEmbedded(pdf: PDDocument, currentPrefix: String): List<EmbeddedAnnotation> {
    val includeText = !pdf.isEncrypted || pdf.currentAccessPermission.canExtractContent()
    val job = currentCoroutineContext()
    return buildList {
        pdf.pages.forEachIndexed { index, page ->
            job.ensureActive()
            page.annotations.forEach { annotation ->
                val kind = listKind(annotation.subtype)
                if (kind != null && annotation.annotationName?.startsWith(currentPrefix) != true) {
                    val markup = annotation as? PDAnnotationMarkup
                    add(
                        EmbeddedAnnotation(
                            pageIndex = index,
                            kind = kind,
                            contents = if (includeText) annotation.contents.orEmpty().take(SNIPPET_LIMIT) else "",
                            author = if (includeText) markup?.titlePopup.orEmpty().take(SNIPPET_LIMIT) else "",
                            createdAtMillis = markup?.readCreatedAt()
                        )
                    )
                }
            }
        }
    }
}

private fun PDAnnotationMarkup.readCreatedAt(): Long? = try {
    creationDate?.timeInMillis
} catch (_: IOException) {
    null
}

private fun listKind(subtype: String?): AnnotationListKind? = when (subtype) {
    "Highlight" -> AnnotationListKind.Highlight
    "Underline" -> AnnotationListKind.Underline
    "StrikeOut", "Squiggly" -> AnnotationListKind.StrikeOut
    "Text" -> AnnotationListKind.Note
    "FreeText" -> AnnotationListKind.Text
    "Ink" -> AnnotationListKind.Ink
    "Stamp" -> AnnotationListKind.Stamp
    "Square", "Circle", "Line", "Polygon", "PolyLine" -> AnnotationListKind.Shape
    else -> null
}

private const val SNIPPET_LIMIT = 256
