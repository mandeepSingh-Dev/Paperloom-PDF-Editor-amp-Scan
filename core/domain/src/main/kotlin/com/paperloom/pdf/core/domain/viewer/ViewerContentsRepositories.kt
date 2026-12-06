/**
 * Reader outline and personal page bookmarks (core:domain, P15.5).
 */
package com.paperloom.pdf.core.domain.viewer

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfOutlineEntry
import kotlinx.coroutines.flow.Flow

/** Reads the embedded outline without editing the document. */
interface PdfOutlineRepository {
    /**
     * @param document PDF to read.
     * @param password in-memory password for a protected file, if required.
     * @return outline in display order, empty for a PDF without sections, or a PDF catalogue error.
     */
    suspend fun outline(document: PdfDocumentRef, password: String?): AppResult<List<PdfOutlineEntry>>
}

/** Stores local bookmarks independently of a PDF's embedded outline. */
interface PageBookmarkRepository {
    /** @return zero-based marked pages for [document], or E04 if local storage could not be read. */
    fun observe(document: PdfDocumentRef): Flow<AppResult<Set<Int>>>

    /** @return success after toggling [pageIndex] in [document], or E03/E05 on failure. */
    suspend fun toggle(document: PdfDocumentRef, pageIndex: Int): AppResult<Unit>

    /** @return success after removing [pageIndex] in [document], or E03/E05 on failure. */
    suspend fun remove(document: PdfDocumentRef, pageIndex: Int): AppResult<Unit>
}
