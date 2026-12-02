/**
 * The one place exceptions become [AppResult]s (`core:common`, P2.2, ADR-006 rules 1–2).
 *
 * Repositories wrap their work in [runCatchingApp]; `core:pdf` later adds `pdfCatching {}`, which
 * calls this with a PdfBox-aware [ThrowableMapper].
 */
package com.paperloom.pdf.core.common.result

import com.paperloom.pdf.core.common.error.DefaultThrowableMapper
import com.paperloom.pdf.core.common.error.ThrowableMapper
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs [block] and returns its value as [AppResult.Success], or the mapped error as
 * [AppResult.Failure].
 *
 * `CancellationException` is rethrown, never converted: swallowing it would keep a cancelled
 * coroutine running (e.g. a tool the user cancelled would keep writing its output file).
 * `OutOfMemoryError` is caught on purpose: large PDFs can exhaust the heap during a single
 * operation, and the app recovers once that operation's objects are released (E40).
 *
 * @param mapper converts the caught throwable; defaults to [DefaultThrowableMapper].
 * @param block the work; called on the caller's dispatcher (repositories switch to IO first).
 */
@Suppress("TooGenericExceptionCaught") // Catching everything is the purpose of this function.
suspend inline fun <T> runCatchingApp(
    mapper: ThrowableMapper = DefaultThrowableMapper,
    block: suspend () -> T
): AppResult<T> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    AppResult.Failure(mapper.map(e))
}
