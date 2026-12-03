/**
 * Contract for "Remember for this file" passwords (`core:domain`, P6.3, ADR-007).
 *
 * Implemented in `core:data` (`TinkRememberedPasswordRepository`): each password is encrypted with
 * a Keystore-held Tink key before it is written to app-private storage, and only for files where
 * the user ticked "Remember for this file" in the viewer's password dialog (opt-in). The viewer
 * tries a remembered password before asking, and forgets it when it stops working.
 */
package com.paperloom.pdf.core.domain.viewer

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Encrypted, per-document password memory. Every function is main-safe and never throws. */
interface RememberedPasswordRepository {

    /**
     * The remembered password of [document].
     *
     * @return the password, success(null) when none is stored or it can no longer be decrypted
     *   (e.g. the Keystore key was wiped; the stale entry is dropped), or E04 `ReadFailed`.
     */
    suspend fun get(document: PdfDocumentRef): AppResult<String?>

    /**
     * Encrypts and stores [password] for [document], replacing any earlier one.
     *
     * @return success, or E05 `WriteFailed` / E03 `StorageFull`.
     */
    suspend fun remember(document: PdfDocumentRef, password: String): AppResult<Unit>

    /**
     * Deletes the remembered password of [document]; nothing happens if there is none.
     *
     * @return success, or E05 `WriteFailed`.
     */
    suspend fun forget(document: PdfDocumentRef): AppResult<Unit>
}
