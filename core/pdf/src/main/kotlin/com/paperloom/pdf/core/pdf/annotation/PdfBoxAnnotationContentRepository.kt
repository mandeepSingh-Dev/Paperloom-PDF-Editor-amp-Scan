/**
 * Implementation of [AnnotationContentRepository] (`core:pdf`, P11.4 text markup & objects).
 *
 * Bound by Hilt in `di/PdfModule`.
 * - **Glyph boxes:** opens the document with PdfBox (scratch files in a temp job folder, ended
 *   right after) and extracts one page with the viewer search's `PageTextExtractor` (P6.5), so
 *   text markup and search agree on where characters are. Only the boxes leave this class, never
 *   the text. Annotate asks once per page and keeps the answer.
 * - **Picture size:** reads only the picture's header (`inJustDecodeBounds`) and EXIF orientation;
 *   no pixels are decoded.
 *
 * Runs on the IO dispatcher; nothing throws except cancellation. File names, URIs, page text and
 * passwords are never logged (ADR-007): failures log the catalogue code and exception type only.
 */
package com.paperloom.pdf.core.pdf.annotation

import android.graphics.BitmapFactory
import android.media.ExifInterface
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.annotation.AnnotationContentRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.model.annotation.PictureSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.paperloom.pdf.core.pdf.search.PageTextExtractor
import com.paperloom.pdf.core.pdf.source.DocumentSourceResolver
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Reads character boxes with PdfBox and picture sizes with `BitmapFactory`. */
internal class PdfBoxAnnotationContentRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val sources: DocumentSourceResolver,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : AnnotationContentRepository {

    override suspend fun glyphBoxes(
        document: PdfDocumentRef,
        password: String?,
        pageIndex: Int
    ): AppResult<List<NormalizedRect>> = withContext(dispatchers.io) {
        val job = when (val created = tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return@withContext created
        }
        val result = try {
            pdfCatching(passwordSupplied = !password.isNullOrEmpty()) {
                loader.load(document, password, PdfMemory.light(job.directory)).use { pdf ->
                    // Must run before anything touches the catalog (see PdfBoxDocumentLoader).
                    val structure = loader.structureError(pdf)
                    when {
                        structure != null -> AppResult.Failure(structure)
                        // A page the reader doesn't have means the two readers disagree: E20.
                        pageIndex !in 0 until pdf.numberOfPages -> AppResult.Failure(AppError.Corrupt())
                        else -> {
                            val text = PageTextExtractor().extract(pdf, pageIndex)
                            AppResult.Success(text.text.indices.mapNotNull(text::box))
                        }
                    }
                }
            }.flatten()
        } finally {
            // Runs even when the screen closes mid-read, so scratch files never outlive the read.
            withContext(NonCancellable) { tempFiles.endJob(job) }
        }
        result.alsoLogFailure("glyph boxes")
    }

    override suspend fun pictureSize(uri: String): AppResult<PictureSize> = withContext(dispatchers.io) {
        val result = pdfCatching {
            val ref = PdfDocumentRef(uri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            sources.openInputStream(ref).use { BitmapFactory.decodeStream(it, null, bounds) }
            val sideways = isSideways(ref)
            val width = if (sideways) bounds.outHeight else bounds.outWidth
            val height = if (sideways) bounds.outWidth else bounds.outHeight
            if (width > 0 && height > 0) PictureSize(width, height) else null
        }
        // A header Android can't read leaves the size at -1: not a picture it can show (E04).
        val checked = when (result) {
            is AppResult.Success -> result.value?.let { AppResult.Success(it) }
                ?: AppResult.Failure(AppError.ReadFailed())
            is AppResult.Failure -> result
        }
        checked.alsoLogFailure("picture size")
    }

    /**
     * True when the picture's EXIF orientation turns it a quarter (phones store portrait photos
     * sideways and tag them); pictures without EXIF (PNG, screenshots) are upright.
     */
    private fun isSideways(ref: PdfDocumentRef): Boolean {
        val orientation = try {
            sources.openInputStream(ref).use { stream ->
                ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        } catch (_: IOException) {
            ExifInterface.ORIENTATION_NORMAL
        }
        return orientation in SIDEWAYS_ORIENTATIONS
    }

    /** Logs a failure's code and exception type only (messages can contain paths, ADR-007). */
    private fun <T> AppResult<T>.alsoLogFailure(what: String): AppResult<T> {
        if (this is AppResult.Failure) {
            logger.w(TAG) { "$what failed: ${error.code} (${error.cause?.javaClass?.simpleName})" }
        }
        return this
    }

    private companion object {
        const val TAG = "AnnotationContent"

        /** EXIF orientations that swap width and height (90° / 270°, with or without a mirror). */
        val SIDEWAYS_ORIENTATIONS = setOf(
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_TRANSPOSE,
            ExifInterface.ORIENTATION_TRANSVERSE
        )
    }
}

/** Unwraps a result that holds a result (the inner one decides). */
private fun <T> AppResult<AppResult<T>>.flatten(): AppResult<T> = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> this
}
