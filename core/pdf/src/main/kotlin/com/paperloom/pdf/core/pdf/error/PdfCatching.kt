/**
 * `runCatchingApp` for PDF work (`core:pdf`, P4.1, ADR-006 rules 1–2).
 *
 * Every repository function in this module wraps its PdfBox / PdfRenderer work in [pdfCatching],
 * so failures come back as `AppResult.Failure` with a catalogue code and nothing throws across
 * layers. Cancellation is still rethrown (see `runCatchingApp`).
 */
package com.paperloom.pdf.core.pdf.error

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.runCatchingApp

/**
 * Runs [block], mapping failures with [PdfThrowableMapper].
 *
 * @param passwordSupplied true if a non-empty password was given (E22 instead of E21 on
 *   `InvalidPasswordException`).
 * @param block the work; the caller is already on the IO dispatcher.
 * @return [block]'s value, or the mapped error.
 */
suspend inline fun <T> pdfCatching(passwordSupplied: Boolean = false, block: suspend () -> T): AppResult<T> =
    runCatchingApp(mapper = PdfThrowableMapper(passwordSupplied), block = block)
