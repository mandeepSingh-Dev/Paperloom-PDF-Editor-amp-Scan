/**
 * Device-bound encrypted storage for the private PDF vault.
 */
package com.paperloom.pdf.core.domain.vault

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.vault.VaultEntry
import com.paperloom.pdf.core.model.vault.VaultStorageStatus
import java.io.OutputStream
import java.util.UUID

/**
 * Vault storage primitives. All calls are main-safe and expose catalogue errors.
 *
 * Document operations require an unlocked session. Preparation and status can run while locked.
 */
interface VaultRepository {
    /** Checks storage and its Keystore key without provisioning anything. */
    suspend fun status(): AppResult<VaultStorageStatus>

    /** Provisions storage idempotently; existing encrypted data is never reset on key errors. */
    suspend fun prepare(): AppResult<Unit>

    /** Returns decrypted metadata for the stored entries. */
    suspend fun entries(): AppResult<List<VaultEntry>>

    /** Encrypts a PDF copy of [source], leaving its original file and grants intact. */
    suspend fun addCopy(source: PdfDocumentRef): AppResult<VaultEntry>

    /**
     * Authenticates and streams the PDF at [id] into caller-owned [staging].
     *
     * The caller must use private staging, discard it on failure and publish only after success.
     * This repository never creates a plaintext file or closes the caller's stream.
     */
    suspend fun copyTo(id: UUID, staging: OutputStream): AppResult<Unit>

    /** Opens an authenticated, session-bound random-access view of the PDF at [id]. */
    suspend fun openDocument(id: UUID): AppResult<VaultDocument>

    /** Removes the encrypted entry [id]. The original document is unaffected. */
    suspend fun remove(id: UUID): AppResult<Unit>
}
