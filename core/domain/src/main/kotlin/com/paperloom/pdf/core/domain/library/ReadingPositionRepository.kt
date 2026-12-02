/**
 * Contract for "where did I stop reading" (`core:domain`, P4.5).
 *
 * Implemented in `core:data` with Room. The viewer (P6.1) saves the page and zoom when it closes
 * and restores them when the document opens again; Home's continue-reading card reads it too.
 */
package com.paperloom.pdf.core.domain.library

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.library.ReadingPosition
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Last page and zoom per document. All functions are main-safe. */
interface ReadingPositionRepository {

    /** @return the saved position, success(null) if none, or E04 `ReadFailed`. */
    suspend fun get(ref: PdfDocumentRef): AppResult<ReadingPosition?>

    /** @return success or E05 `WriteFailed`. */
    suspend fun save(ref: PdfDocumentRef, position: ReadingPosition): AppResult<Unit>
}
