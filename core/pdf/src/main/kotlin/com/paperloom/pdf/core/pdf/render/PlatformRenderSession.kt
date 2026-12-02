/**
 * One open document in the platform `PdfRenderer` (`core:pdf`, P4.2).
 *
 * Created by `PlatformPageRenderer`. `PdfRenderer` is not thread-safe and allows only one open
 * page at a time, so every page access holds [mutex] and runs on IO. Bitmaps are cached by
 * `fingerprint|page|size` in the shared [BitmapMemoryCache]; thumbnails also in the
 * [ThumbnailDiskCache]. Closing releases the renderer and deletes the decrypted temp copy, if any.
 */
package com.paperloom.pdf.core.pdf.render

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.onSuccess
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.pdf.cache.BitmapMemoryCache
import com.paperloom.pdf.core.pdf.cache.ThumbnailDiskCache
import com.paperloom.pdf.core.pdf.error.pdfCatching
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Session over an open [renderer].
 *
 * @param descriptor the file descriptor [renderer] reads; closed with the session.
 * @param tempJob folder holding a decrypted copy, deleted on close; null for original files.
 * @param fingerprint cache-key prefix identifying this version of the document.
 */
@Suppress("LongParameterList") // Collaborators are injected into the renderer and handed down here.
internal class PlatformRenderSession(
    private val renderer: PdfRenderer,
    private val descriptor: ParcelFileDescriptor,
    private val tempJob: TempJob?,
    private val fingerprint: String,
    private val memoryCache: BitmapMemoryCache,
    private val diskCache: ThumbnailDiskCache,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider
) : RenderSession {

    override val pageCount: Int = renderer.pageCount

    private val mutex = Mutex()
    private val sizes = arrayOfNulls<PageSize>(pageCount)
    private var closed = false

    override suspend fun pageSize(pageIndex: Int): AppResult<PageSize> {
        sizes.getOrNull(pageIndex)?.let { return AppResult.Success(it) }
        return withPage(pageIndex) { page -> page.size() }
    }

    override suspend fun renderPage(pageIndex: Int, maxWidthPx: Int, maxHeightPx: Int): AppResult<Bitmap> {
        val key = "$fingerprint|p$pageIndex|${maxWidthPx}x$maxHeightPx"
        memoryCache[key]?.let { return AppResult.Success(it) }
        return withPage(pageIndex) { page ->
            draw(page, RenderSizeCalculator.fit(page.size(), maxWidthPx, maxHeightPx))
        }.onSuccess { memoryCache.put(key, it) }
    }

    override suspend fun renderThumbnail(pageIndex: Int, widthPx: Int): AppResult<Bitmap> {
        val key = "$fingerprint|t$pageIndex|$widthPx"
        val cached = memoryCache[key]
            ?: if (pageIndex in 0 until pageCount) withContext(dispatchers.io) { diskCache.get(key) } else null
        if (cached != null) {
            memoryCache.put(key, cached)
            return AppResult.Success(cached)
        }
        return withPage(pageIndex) { page ->
            draw(page, RenderSizeCalculator.fitWidth(page.size(), widthPx)).also { diskCache.put(key, it) }
        }.onSuccess { memoryCache.put(key, it) }
    }

    override suspend fun close() = withContext(NonCancellable + dispatchers.io) {
        mutex.withLock {
            if (closed) return@withLock
            closed = true
            renderer.close()
            descriptor.close()
        }
        tempJob?.let { tempFiles.endJob(it) }
        Unit
    }

    /**
     * Opens page [pageIndex], runs [block] on it and closes it, all under [mutex] on IO.
     * Returns E43 for an out-of-range index and E99 for a closed session (a caller bug).
     */
    private suspend fun <T> withPage(pageIndex: Int, block: (PdfRenderer.Page) -> T): AppResult<T> {
        if (pageIndex !in 0 until pageCount) return AppResult.Failure(AppError.InvalidRange(maxPage = pageCount))
        return withContext(dispatchers.io) {
            mutex.withLock {
                if (closed) return@withLock AppResult.Failure(AppError.Unknown(IllegalStateException("Session closed")))
                pdfCatching { renderer.openPage(pageIndex).use(block) }
            }
        }
    }

    /** Page size in points, remembered for later [pageSize] calls. */
    private fun PdfRenderer.Page.size(): PageSize =
        PageSize(width.toFloat(), height.toFloat()).also { sizes[index] = it }

    /**
     * Renders [page] into a new bitmap of [size]. PdfRenderer draws onto a transparent bitmap
     * and leaves areas without content transparent, so the bitmap is filled white first (pages
     * would otherwise look black on dark backgrounds and in JPEG thumbnails).
     */
    private fun draw(page: PdfRenderer.Page, size: PixelSize): Bitmap =
        createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        }
}
