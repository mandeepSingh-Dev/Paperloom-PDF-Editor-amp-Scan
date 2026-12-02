/**
 * [PageRenderer] backed by the platform `PdfRenderer` (`core:pdf`, P4.2, ADR-004).
 *
 * Opening order: header sniff (E10/E20) → `PdfRenderer` on the original file → if the platform
 * renderer refuses it (encrypted: `SecurityException`; some damaged or non-seekable files:
 * `IOException`), PdfBox loads it (with the password), removes the encryption and saves a copy
 * in a temp job folder, and `PdfRenderer` opens that copy. PdfBox's lenient parser also repairs
 * many damaged files this way. The job folder is deleted when the session closes.
 */
package com.paperloom.pdf.core.pdf.render

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.cache.BitmapMemoryCache
import com.paperloom.pdf.core.pdf.cache.ThumbnailDiskCache
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.paperloom.pdf.core.pdf.source.DocumentSourceResolver
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Opens [PlatformRenderSession]s. */
internal class PlatformPageRenderer @Inject constructor(
    private val sources: DocumentSourceResolver,
    private val loader: PdfBoxDocumentLoader,
    private val tempFiles: TempFileManager,
    private val memoryCache: BitmapMemoryCache,
    private val diskCache: ThumbnailDiskCache,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : PageRenderer {

    override suspend fun open(document: PdfDocumentRef, password: String?): AppResult<RenderSession> =
        withContext(dispatchers.io) {
            pdfCatching(passwordSupplied = !password.isNullOrEmpty()) {
                loader.headerError(document)?.let { return@pdfCatching AppResult.Failure(it) }
                val fingerprint = sources.fingerprint(document)
                val opened = openPlatform(sources.openFileDescriptor(document))
                if (opened != null) {
                    sessionOrEmpty(opened.first, opened.second, fingerprint, tempJob = null)
                } else {
                    openViaPdfBoxCopy(document, password, fingerprint)
                }
            }.flatMap { it }
        }.onFailure { error ->
            logger.w(TAG) { "open failed: ${error.code} (${error.cause?.javaClass?.simpleName})" }
        }

    /**
     * `PdfRenderer` on [descriptor] (returned with it, both owned by the caller), or null if the
     * platform refuses the file (the descriptor is then closed). `SecurityException` = encrypted;
     * `IOException` = damaged or not seekable. Both are retried through PdfBox, which reports the
     * precise error if it fails too.
     */
    @Suppress("SwallowedException") // The PdfBox fallback reports its own, more precise error.
    private fun openPlatform(descriptor: ParcelFileDescriptor): Pair<PdfRenderer, ParcelFileDescriptor>? = try {
        PdfRenderer(descriptor) to descriptor
    } catch (e: SecurityException) {
        descriptor.close()
        null
    } catch (e: IOException) {
        descriptor.close()
        null
    }

    /**
     * Decrypts/repairs [document] with PdfBox into a temp job folder and opens the copy. The job
     * folder belongs to the returned session; on any failure it is deleted here.
     */
    private suspend fun openViaPdfBoxCopy(
        document: PdfDocumentRef,
        password: String?,
        fingerprint: String
    ): AppResult<RenderSession> {
        val job = when (val created = tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return created
        }
        // Stays a failure if openCopy throws, so the finally block deletes the job folder.
        var result: AppResult<RenderSession> = AppResult.Failure(AppError.Unknown())
        try {
            result = openCopy(document, password, fingerprint, job)
        } finally {
            // Exception, cancellation or failure: nobody owns the job folder, so delete it now.
            if (result !is AppResult.Success) withContext(NonCancellable) { tempFiles.endJob(job) }
        }
        return result
    }

    /** Writes the decrypted copy into [job] and opens it; see [openViaPdfBoxCopy]. */
    private suspend fun openCopy(
        document: PdfDocumentRef,
        password: String?,
        fingerprint: String,
        job: TempJob
    ): AppResult<RenderSession> {
        val copy = job.file(DECRYPTED_COPY_NAME)
        val structureError = loader.load(document, password, PdfMemory.heavy(job.directory)).use { pdf ->
            loader.structureError(pdf).also { error ->
                if (error == null) {
                    // Saves without any encryption. Only ever written to our private cache folder.
                    pdf.isAllSecurityToBeRemoved = true
                    pdf.save(copy)
                }
            }
        }
        val renderer = if (structureError == null) {
            openPlatform(ParcelFileDescriptor.open(copy, ParcelFileDescriptor.MODE_READ_ONLY))
        } else {
            null
        }
        return when {
            structureError != null -> AppResult.Failure(structureError)
            renderer == null -> AppResult.Failure(AppError.Corrupt())
            else -> sessionOrEmpty(renderer.first, renderer.second, fingerprint, job)
        }
    }

    /** Wraps an open renderer, or closes it and reports E27 if it has no pages. */
    private suspend fun sessionOrEmpty(
        renderer: PdfRenderer,
        descriptor: ParcelFileDescriptor,
        fingerprint: String,
        tempJob: TempJob?
    ): AppResult<RenderSession> {
        if (renderer.pageCount == 0) {
            renderer.close()
            descriptor.close()
            tempJob?.let { withContext(NonCancellable) { tempFiles.endJob(it) } }
            return AppResult.Failure(AppError.EmptyDocument())
        }
        return AppResult.Success(
            PlatformRenderSession(
                renderer = renderer,
                descriptor = descriptor,
                tempJob = tempJob,
                fingerprint = fingerprint,
                memoryCache = memoryCache,
                diskCache = diskCache,
                tempFiles = tempFiles,
                dispatchers = dispatchers
            )
        )
    }

    private companion object {
        const val TAG = "PageRenderer"
        const val DECRYPTED_COPY_NAME = "render-copy.pdf"
    }
}
