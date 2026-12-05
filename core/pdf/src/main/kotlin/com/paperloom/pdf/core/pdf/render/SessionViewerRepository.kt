/**
 * [ViewerRepository] on top of [RenderSessionCache] (`core:pdf`, P6.1, ADR-004).
 *
 * `open` holds the document's render session for the viewer and reads every page's size, so the
 * viewer can lay out all pages before any of them renders. Page bitmaps then come through the
 * image loader (`PdfPageRequest` → `PdfPageFetcher` in `:app`), which reuses the held session.
 * A password (P6.3) is passed straight to the cache, which decrypts to a temp copy and deletes it
 * when the viewer lets go. The password is never logged or kept here (ADR-007).
 */
package com.paperloom.pdf.core.pdf.render

import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.pdf.DocumentPages
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Opens documents for the viewer through the shared session cache. */
internal class SessionViewerRepository @Inject constructor(
    private val sessions: RenderSessionCache,
    private val logger: Logger
) : ViewerRepository {

    override suspend fun open(document: PdfDocumentRef, password: String?): AppResult<DocumentPages> {
        val session = when (val held = sessions.hold(document, password)) {
            is AppResult.Success -> held.value
            is AppResult.Failure -> return held
        }
        // The viewer only calls close() after a successful open, so every other exit (failure or
        // cancellation while reading sizes) must release the hold here.
        // (Session calls never throw except for cancellation, which is rethrown after releasing.)
        val result = try {
            readSizes(session)
        } catch (e: CancellationException) {
            sessions.release(document)
            throw e
        }
        if (result !is AppResult.Success) sessions.release(document)
        return result
    }

    /**
     * Reads every page size. Each read opens and closes the page in PdfRenderer (no rendering), a
     * few hundred microseconds, so even a 300-page file is laid out well inside the 1 s budget.
     */
    private suspend fun readSizes(session: RenderSession): AppResult<DocumentPages> {
        val sizes = ArrayList<PageSize>(session.pageCount)
        for (index in 0 until session.pageCount) {
            when (val size = session.pageSize(index)) {
                is AppResult.Success -> sizes += size.value
                is AppResult.Failure -> {
                    logger.w(TAG) { "page size failed: ${size.error.code}" }
                    return size
                }
            }
        }
        return AppResult.Success(DocumentPages(sizes))
    }

    override fun close(document: PdfDocumentRef) = sessions.release(document)

    /** Reopens the shared session on the new file (P11.6); see [RenderSessionCache.refresh]. */
    override suspend fun refresh(document: PdfDocumentRef, password: String?): AppResult<Unit> =
        sessions.refresh(document, password)

    private companion object {
        const val TAG = "ViewerRepository"
    }
}
