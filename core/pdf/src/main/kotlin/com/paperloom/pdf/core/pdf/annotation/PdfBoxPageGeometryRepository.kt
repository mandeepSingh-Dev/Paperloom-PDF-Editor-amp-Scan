/**
 * PdfBox implementation of [PageGeometryRepository] (`core:pdf`, P11.3 drawing layer).
 *
 * Bound by Hilt in `di/PdfModule`. Opens the document with PdfBox (scratch files in a temp job
 * folder, ended right after), reads each page's crop box and `/Rotate` into a `PageGeometry`
 * (`core:model`, P11.1) and closes it again. Reading boxes doesn't parse page content, so even a
 * long document is read in well under a second; the Annotate screen does it once when it opens.
 *
 * Runs on the IO dispatcher; nothing throws except cancellation. File names, URIs and passwords
 * are never logged (ADR-007): failures log the catalogue code and exception type only.
 */
package com.paperloom.pdf.core.pdf.annotation

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.annotation.PageGeometryRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PageRotation
import com.paperloom.pdf.core.model.geometry.PdfRect
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Reads every page's crop box and rotation with PdfBox. */
internal class PdfBoxPageGeometryRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : PageGeometryRepository {

    override suspend fun pageGeometries(
        document: PdfDocumentRef,
        password: String?
    ): AppResult<List<PageGeometry>> = withContext(dispatchers.io) {
        val job = when (val created = tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return@withContext created
        }
        val result = try {
            read(document, password, job.directory)
        } finally {
            // Runs even when the screen closes mid-read, so scratch files never outlive the read.
            withContext(NonCancellable) { tempFiles.endJob(job) }
        }
        if (result is AppResult.Failure) {
            // Code and exception type only: messages can contain paths (ADR-007).
            val type = result.error.cause?.javaClass?.simpleName
            logger.w(TAG) { "page geometry failed: ${result.error.code} ($type)" }
        }
        result
    }

    /**
     * Loads the document and reads its pages.
     *
     * @param scratchDir the temp job folder PdfBox may spill into.
     */
    private suspend fun read(
        document: PdfDocumentRef,
        password: String?,
        scratchDir: File
    ): AppResult<List<PageGeometry>> {
        // The header check opens the file too, so it runs inside pdfCatching (E01 / E02 / E10).
        return pdfCatching(passwordSupplied = !password.isNullOrEmpty()) {
            val header = loader.headerError(document)
            if (header != null) {
                AppResult.Failure(header)
            } else {
                loader.load(document, password, PdfMemory.light(scratchDir)).use { pdf ->
                    // Must run before anything touches the catalog (see PdfBoxDocumentLoader).
                    val structure = loader.structureError(pdf)
                    if (structure != null) AppResult.Failure(structure) else AppResult.Success(readPages(pdf))
                }
            }
        }.flatten()
    }

    /** Every page's geometry, in order; checks for cancellation between pages. */
    private suspend fun readPages(pdf: PDDocument): List<PageGeometry> {
        val geometries = ArrayList<PageGeometry>(pdf.numberOfPages)
        for (page in pdf.pages) {
            currentCoroutineContext().ensureActive()
            geometries += page.toGeometry()
        }
        return geometries
    }

    private companion object {
        const val TAG = "PageGeometry"
    }
}

/**
 * This page's geometry. `PDPage.getCropBox()` already falls back to the media box when the page
 * has no crop box and clips it to the media box, which is what the platform renderer and Chrome
 * show. A box with no area (seen in broken generators) would make the mapper divide by zero, so
 * it falls back to the media box, then to US Letter. Internal since P11.5: the annotation writer must use exactly
 * the geometry Annotate edited with.
 */
internal fun PDPage.toGeometry(): PageGeometry {
    val box = cropBox.takeIf { it.hasArea() } ?: mediaBox.takeIf { it.hasArea() } ?: PDRectangle.LETTER
    val rect = PdfRect(left = box.lowerLeftX, bottom = box.lowerLeftY, right = box.upperRightX, top = box.upperRightY)
    return PageGeometry(cropBox = rect, rotation = PageRotation.of(rotation))
}

/** True when the rectangle has a positive width and height. */
private fun PDRectangle.hasArea(): Boolean = width > 0f && height > 0f

/** Unwraps a result that holds a result (the inner one decides). */
private fun <T> AppResult<AppResult<T>>.flatten(): AppResult<T> = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> this
}
