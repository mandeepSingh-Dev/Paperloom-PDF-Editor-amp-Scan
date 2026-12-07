/** Reversible deletion of PDFs from the Files library. */
package com.paperloom.pdf.core.domain.file

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Local recovery copy. The public PDF name is private UI data. */
data class TrashedPdf(val id: String, val name: String, val sizeBytes: Long, val expiresAtMillis: Long) {
    override fun toString(): String = "TrashedPdf(<redacted>)"
}

/** Keeps recovery copies for thirty days in app-private, excluded-from-backup storage. */
interface TrashRepository {
    /** Commits a complete recovery copy before the Files flow attempts source deletion. */
    suspend fun snapshot(source: PdfDocumentRef): AppResult<TrashedPdf>

    /** Makes the recovery copy available in Trash after source deletion completes. */
    suspend fun finish(id: String)

    /** Returns current entries after removing expired copies. */
    suspend fun entries(): AppResult<List<TrashedPdf>>

    /** Saves one entry to Downloads/Paperloom, then removes the recovery copy. */
    suspend fun restore(id: String): AppResult<PdfDocumentRef>

    /** Discards a recovery copy, for example after a declined source deletion. */
    suspend fun discard(id: String): AppResult<Unit>

    /** Permanently deletes all current recovery copies. */
    suspend fun empty(): AppResult<Unit>

    /** Deletes expired recovery copies. */
    suspend fun prune(): AppResult<Unit>

    companion object {
        /** Retention shown in product UI. */
        const val RETENTION_DAYS = 30L
    }
}
