/**
 * Explicit vault-to-storage transfer boundary, separate from private viewing.
 */
package com.paperloom.pdf.core.domain.vault

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.util.UUID

/** Exports decrypted bytes only for destinations just granted by an explicit user action. */
interface VaultExports {
    /** Authenticates [id] fully before writing to the user-created [destination]. */
    suspend fun export(id: UUID, destination: PdfDocumentRef): AppResult<Unit>

    /** Best-effort removal of an incomplete document created by the vault's save picker. */
    suspend fun discard(destination: PdfDocumentRef)
}
