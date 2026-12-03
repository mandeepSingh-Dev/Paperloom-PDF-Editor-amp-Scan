/**
 * Contract for keeping a document open while the viewer shows it (`core:domain`, P6.1, ADR-004;
 * passwords P6.3).
 *
 * Implemented in `core:pdf` (`SessionViewerRepository`) on top of the platform `PdfRenderer`. While
 * a document is open here, page bitmaps requested through `PdfPageRequest` (core:model) reuse the
 * same render session instead of reopening the file for every page. Pure Kotlin: no bitmaps cross
 * this boundary; the viewer gets pixels through the image loader.
 */
package com.paperloom.pdf.core.domain.viewer

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.DocumentPages
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Opens and closes documents for the viewer. Every function is main-safe and never throws. */
interface ViewerRepository {

    /**
     * Opens [document] for viewing and reads every page's size. Each successful call must be
     * matched by one [close].
     *
     * @param password the user password of an encrypted file (P6.3), or null to try without one.
     *   An encrypted file is decrypted to a temp copy, deleted as soon as the viewer closes it.
     * @return the page layout, or E01 `FileNotFound`, E02 `PermissionLost`, E10 `NotAPdf`,
     *   E20 `Corrupt`, E21 `PasswordRequired`, E22 `WrongPassword`, E27 `EmptyDocument`,
     *   E03 `StorageFull`, E40 `OutOfMemory`.
     */
    suspend fun open(document: PdfDocumentRef, password: String? = null): AppResult<DocumentPages>

    /**
     * Ends one [open] of [document]. Returns at once; the session is released in the background
     * (safe to call from `ViewModel.onCleared`). Calling it for a document that isn't open does
     * nothing.
     */
    fun close(document: PdfDocumentRef)
}
