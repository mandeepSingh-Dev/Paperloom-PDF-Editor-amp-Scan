/**
 * Contract for "search in document" (`core:domain`, P6.5, canvas `ViewerSearch`).
 *
 * Implemented in `core:pdf` (`PdfBoxDocumentSearchRepository`) with PdfBox text extraction. The
 * viewer collects [search] and draws the matches; it never touches PDF text itself. Pure Kotlin.
 */
package com.paperloom.pdf.core.domain.viewer

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.SearchMatch
import com.paperloom.pdf.core.model.search.SearchProgress
import com.paperloom.pdf.core.model.search.SearchQuery
import com.paperloom.pdf.core.model.search.SelectablePageText
import kotlinx.coroutines.flow.Flow

/** Finds text in a PDF. Flows run on IO inside the implementation and never throw. */
interface DocumentSearchRepository {

    /**
     * Searches [document] for [query], page by page.
     *
     * The page text is kept for the last document searched, so the next query (typing more, a
     * toggled chip) doesn't read the file again. Cancel collection to stop.
     *
     * @param password the password that opened an encrypted file, or null. Never logged.
     * @return progress values (the last one has `done`), or a single failure: E01 `FileNotFound`,
     *   E02 `PermissionLost`, E20 `Corrupt`, E21/E22 password errors, E40 `OutOfMemory`. An
     *   image-only PDF is not a failure: it finishes with `pagesWithText == 0`.
     */
    fun search(document: PdfDocumentRef, query: SearchQuery, password: String?): Flow<AppResult<SearchProgress>>

    /**
     * Reads selectable text and normalized glyph bounds for [pageIndex] of [document].
     * @param password password used to open this PDF, if any.
     * @return page text, or a catalogue error for unreadable or extraction-restricted PDFs.
     */
    suspend fun readSelectablePage(
        document: PdfDocumentRef,
        pageIndex: Int,
        password: String?
    ): AppResult<SelectablePageText> = AppResult.Failure(AppError.NoText())

    /**
     * Reads up to [limit] snippets from [document] without retaining a PDF text index.
     * @return matches in page order, or a catalogue error for permission, password or read failure.
     */
    suspend fun findSnippets(
        document: PdfDocumentRef,
        query: SearchQuery,
        limit: Int
    ): AppResult<List<SearchMatch>> = AppResult.Success(emptyList())

    /** Drops the kept page text of [document] (the viewer closed). Returns at once. */
    fun release(document: PdfDocumentRef)
}
