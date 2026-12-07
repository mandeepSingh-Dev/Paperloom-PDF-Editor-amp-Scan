/**
 * Contract for tool-run history (`core:domain`, P4.5).
 *
 * Implemented in `core:data` with Room. `ToolWorker` (P7.5) records every finished run; the Tools
 * hub (P7.2) shows "recently used" from it.
 */
package com.paperloom.pdf.core.domain.library

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.library.ToolUsage
import kotlinx.coroutines.flow.Flow

/** Tool history. All functions are main-safe. */
interface ToolHistoryRepository {

    /** @return success or E05 `WriteFailed`. */
    suspend fun record(usage: ToolUsage): AppResult<Unit>

    /** Distinct tool ids, most recently used first, at most [limit]. */
    fun observeRecentlyUsedTools(limit: Int = DEFAULT_LIMIT): Flow<List<String>>

    /** Number of successful completed tool jobs. */
    fun observeSuccessfulRuns(): Flow<Int>

    /** Defaults. */
    companion object {
        /** The Tools hub shows this many. */
        const val DEFAULT_LIMIT = 6
    }
}
