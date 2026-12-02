/**
 * Contract for recently opened documents (`core:domain`, P4.5).
 *
 * Implemented in `core:data` with Room. Flows emit the current list and every change; storage
 * errors end in an empty list plus a log line instead of a crash.
 */
package com.paperloom.pdf.core.domain.library

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.library.RecentFile
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import kotlinx.coroutines.flow.Flow

/** Recents. All functions are main-safe. */
interface RecentFilesRepository {

    /** The [limit] most recently opened documents, newest first. */
    fun observeRecent(limit: Int = DEFAULT_LIMIT): Flow<List<RecentFile>>

    /**
     * Records that [entry] was opened now (inserts or moves it to the top).
     *
     * @param pageCount page count if already known.
     * @return success or E05 `WriteFailed`.
     */
    suspend fun recordOpened(entry: FileEntry, pageCount: Int? = null): AppResult<Unit>

    /** Removes one document from recents (also used when it turns out to be gone, E01). */
    suspend fun remove(ref: PdfDocumentRef): AppResult<Unit>

    /** Empties the list (Settings → Clear history). */
    suspend fun clear(): AppResult<Unit>

    /** Defaults. */
    companion object {
        /** Home shows this many by default. */
        const val DEFAULT_LIMIT = 50
    }
}
