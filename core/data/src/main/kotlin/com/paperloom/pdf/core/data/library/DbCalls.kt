/**
 * Shared error handling for the Room-backed repositories (`core:data`, P4.5).
 *
 * Room throws `SQLiteException` subclasses (runtime exceptions) for disk-full, corrupt or locked
 * databases; these helpers turn them into catalogue errors and keep flows alive.
 */
package com.paperloom.pdf.core.data.library

import android.database.sqlite.SQLiteFullException
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.common.result.runCatchingApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

/**
 * Runs a Room write; failures become E03 `StorageFull` (disk full) or E05 `WriteFailed`.
 * Room's suspend DAO functions already run off the main thread, so no dispatcher switch is needed.
 */
internal suspend inline fun <T> dbWrite(
    logger: Logger,
    operation: String,
    crossinline block: suspend () -> T
): AppResult<T> = runCatchingApp(mapper = { t ->
    when (t) {
        is SQLiteFullException -> AppError.StorageFull(cause = t)
        is OutOfMemoryError -> AppError.OutOfMemory(t)
        else -> AppError.WriteFailed(t)
    }
}) {
    block()
}.onFailure { logger.w(DbLog.TAG) { "$operation failed: ${it.code} (${it.cause?.javaClass?.simpleName})" } }

/** Runs a Room read; failures become E04 `ReadFailed`. */
internal suspend inline fun <T> dbRead(
    logger: Logger,
    operation: String,
    crossinline block: suspend () -> T
): AppResult<T> =
    runCatchingApp(mapper = { t -> if (t is OutOfMemoryError) AppError.OutOfMemory(t) else AppError.ReadFailed(t) }) {
        block()
    }.onFailure { logger.w(DbLog.TAG) { "$operation failed: ${it.code} (${it.cause?.javaClass?.simpleName})" } }

/**
 * Keeps an observing screen alive when the database fails: logs the exception type and emits
 * [fallback] once instead of crashing the collector. Cancellation is not caught by `catch`.
 */
internal fun <T> Flow<T>.orFallback(logger: Logger, operation: String, fallback: T): Flow<T> = catch { e ->
    // Type only, no throwable: SQLite messages can quote stored values such as URIs (ADR-007).
    logger.w(DbLog.TAG) { "$operation failed (${e.javaClass.simpleName})" }
    emit(fallback)
}

/** Log tag for database failures. */
internal object DbLog {
    const val TAG = "LibraryDb"
}
