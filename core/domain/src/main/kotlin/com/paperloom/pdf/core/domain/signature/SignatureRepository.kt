/**
 * Contract for saved signatures with their files (`core:domain`, P12.1 signature pad).
 *
 * Implemented in `core:data`: each signature is a transparent PNG plus its vector strokes
 * (`SignatureDrawingCodec`) in app-private storage, registered in the P4.5 Room index
 * (`SignatureIndexRepository`). Fill & Sign (`feature:sign`) saves, lists, deletes and picks the
 * default here; signature placement (P12.2) reads the PNG through `StoredSignature.imageUri`.
 */
package com.paperloom.pdf.core.domain.signature

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.signature.SignatureDrawing
import com.paperloom.pdf.core.model.signature.StoredSignature
import kotlinx.coroutines.flow.Flow

/** Saved signatures. All functions are main-safe; file work runs on the IO dispatcher. */
interface SignatureRepository {

    /**
     * Every saved signature, default first, then newest first. Re-emits after each change. An
     * entry whose files are missing or damaged is left out.
     */
    fun observeSignatures(): Flow<List<StoredSignature>>

    /**
     * Writes [drawing] as a PNG cropped to its ink plus its stroke or type data, and registers it. The first
     * signature ever saved becomes the default.
     *
     * @param drawing a non-empty drawing.
     * @return the saved signature, or E05 `WriteFailed` / E03 `StorageFull`.
     */
    suspend fun save(drawing: SignatureDrawing): AppResult<StoredSignature>

    /** Makes [id] the only default. @return success or E05 `WriteFailed`. */
    suspend fun setDefault(id: Long): AppResult<Unit>

    /**
     * Removes [id] from the index and deletes its files. Deleting the default leaves no default
     * until the user picks one.
     *
     * @return success or E05 `WriteFailed`.
     */
    suspend fun delete(id: Long): AppResult<Unit>
}
