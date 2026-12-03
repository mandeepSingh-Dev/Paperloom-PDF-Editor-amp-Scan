/**
 * Contract for turning PDF pages into bitmaps (`core:pdf`, P4.2, ADR-004).
 *
 * Lives in `core:pdf` (not `core:domain`) because it returns Android [Bitmap]s; ADR-004 places
 * it here. Implemented by `PlatformPageRenderer` (platform `PdfRenderer`). Features never call it
 * (ADR-005): they pass `PdfThumbnailRequest` / `PdfPageRequest` (core:model) to the image loader,
 * whose fetchers in `:app` use this renderer (P5.1) or the viewer's shared `RenderSessionCache`
 * (P6.1); the viewer opens documents through `ViewerRepository` (core:domain).
 */
package com.paperloom.pdf.core.pdf.render

import android.graphics.Bitmap
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Opens documents for rendering. */
interface PageRenderer {

    /**
     * Opens [document] for rendering. Encrypted files are decrypted to a temp file first
     * (`PdfRenderer` can't open them); that copy is deleted when the session closes.
     *
     * @param password user password for encrypted files; null to try without.
     * @return an open session (the caller must [RenderSession.close] it), or E01 `FileNotFound`,
     *   E02 `PermissionLost`, E10 `NotAPdf`, E20 `Corrupt`, E21 `PasswordRequired`,
     *   E22 `WrongPassword`, E27 `EmptyDocument`, E03 `StorageFull` (no room for the decrypted
     *   copy), E40 `OutOfMemory`.
     */
    suspend fun open(document: PdfDocumentRef, password: String? = null): AppResult<RenderSession>
}

/**
 * One open document. Pages are rendered one at a time (the platform renderer allows a single
 * open page), on the IO dispatcher; every function is main-safe.
 */
interface RenderSession {

    /** Number of pages; at least 1. */
    val pageCount: Int

    /**
     * Size of page [pageIndex] (0-based) in points.
     *
     * @return the size, or E43 `InvalidRange` for an index outside `0 until pageCount`.
     */
    suspend fun pageSize(pageIndex: Int): AppResult<PageSize>

    /**
     * Renders page [pageIndex] to fit inside [maxWidthPx] × [maxHeightPx], keeping its aspect
     * ratio, on a white background. Served from the memory cache when possible. Very large
     * requests are scaled down to a safe pixel budget (see `RenderSizeCalculator`).
     *
     * @return the bitmap (shared with the cache: don't recycle or mutate it), or E43
     *   `InvalidRange`, E40 `OutOfMemory`, E20 `Corrupt`.
     */
    suspend fun renderPage(pageIndex: Int, maxWidthPx: Int, maxHeightPx: Int): AppResult<Bitmap>

    /**
     * Renders a thumbnail [widthPx] wide (height from the page's aspect ratio). Served from
     * memory, then the disk cache, then rendered and stored in both.
     *
     * @return as [renderPage].
     */
    suspend fun renderThumbnail(pageIndex: Int, widthPx: Int): AppResult<Bitmap>

    /** Releases the renderer and deletes any decrypted temp copy. Safe to call twice. */
    suspend fun close()
}

/**
 * Runs [block] with this session and closes it afterwards, even on failure or cancellation.
 *
 * @return [block]'s result.
 */
suspend inline fun <T> RenderSession.use(block: (RenderSession) -> T): T = try {
    block(this)
} finally {
    withContext(NonCancellable) { close() }
}
