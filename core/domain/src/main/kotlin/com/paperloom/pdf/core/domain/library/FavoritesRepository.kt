/**
 * Contract for favourite documents (`core:domain`, P4.5).
 *
 * Implemented in `core:data` with Room. Used by the Files "Favourites" chip (P5.1) and the
 * favourite toggle in the file actions sheet (P5.2).
 */
package com.paperloom.pdf.core.domain.library

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import kotlinx.coroutines.flow.Flow

/** Favourites. All functions are main-safe. */
interface FavoritesRepository {

    /** Every favourite document, most recently added first. */
    fun observeFavorites(): Flow<List<PdfDocumentRef>>

    /** True while [ref] is a favourite. */
    fun observeIsFavorite(ref: PdfDocumentRef): Flow<Boolean>

    /**
     * Adds or removes a favourite.
     *
     * @return success or E05 `WriteFailed`.
     */
    suspend fun setFavorite(ref: PdfDocumentRef, favorite: Boolean): AppResult<Unit>
}
