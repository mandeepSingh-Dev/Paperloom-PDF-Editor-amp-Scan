/**
 * Contract for the saved-signature index (`core:domain`, P4.5).
 *
 * Implemented in `core:data` with Room. Only the index lives here; Fill & Sign (P12.1) writes the
 * signature images to app-private storage and registers them with [add].
 */
package com.paperloom.pdf.core.domain.library

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.library.SavedSignature
import kotlinx.coroutines.flow.Flow

/** Saved signatures. All functions are main-safe. */
interface SignatureIndexRepository {

    /** Every saved signature, default first, then newest first. */
    fun observeSignatures(): Flow<List<SavedSignature>>

    /**
     * Registers a signature file. The first signature ever saved becomes the default.
     *
     * @param fileName file name inside the private signatures folder.
     * @return the new record, or E05 `WriteFailed`.
     */
    suspend fun add(fileName: String): AppResult<SavedSignature>

    /** Makes [id] the only default. @return success or E05 `WriteFailed`. */
    suspend fun setDefault(id: Long): AppResult<Unit>

    /** Removes [id] from the index (the caller deletes the file). @return success or E05. */
    suspend fun remove(id: Long): AppResult<Unit>
}
