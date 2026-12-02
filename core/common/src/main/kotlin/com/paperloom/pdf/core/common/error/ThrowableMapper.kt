/**
 * Turns exceptions into [AppError]s (`core:common`, P2.2, ADR-006 rule 1).
 *
 * [DefaultThrowableMapper] knows the JVM/Android exceptions every module can hit. Modules with
 * their own exception types extend it by chaining, e.g. `core:pdf` (P4.1) maps PdfBox's
 * `InvalidPasswordException` to [AppError.WrongPassword] and falls back to the default mapper:
 * `ThrowableMapper { t -> pdfBoxMapping(t) ?: DefaultThrowableMapper.map(t) }`.
 */
package com.paperloom.pdf.core.common.error

import java.io.FileNotFoundException
import java.io.IOException

/** Converts a caught [Throwable] into the matching [AppError]. */
fun interface ThrowableMapper {

    /**
     * @param throwable a caught exception or error. Never a `CancellationException`:
     *   `runCatchingApp` rethrows those before calling the mapper.
     * @return the matching error; [AppError.Unknown] when nothing more specific applies.
     */
    fun map(throwable: Throwable): AppError
}

/** Mapping for standard JVM/Android exceptions. */
object DefaultThrowableMapper : ThrowableMapper {

    // Checked against the message because Android reports "disk full" as a plain IOException
    // (wrapping android.system.ErrnoException), not as a dedicated exception type.
    private val noSpaceMarkers = listOf("ENOSPC", "No space left")

    override fun map(throwable: Throwable): AppError = when (throwable) {
        // FileNotFoundException must come before IOException (it is a subclass). Android also
        // throws it for revoked content:// permissions, but those come with a SecurityException
        // in most cases, handled below.
        is FileNotFoundException -> AppError.FileNotFound(throwable)

        is SecurityException -> AppError.PermissionLost(throwable)

        is OutOfMemoryError -> AppError.OutOfMemory(throwable)

        is IOException ->
            if (throwable.isNoSpaceLeft()) AppError.StorageFull(cause = throwable) else AppError.ReadFailed(throwable)

        else -> AppError.Unknown(throwable)
    }

    /** True if this exception or any cause reports a full disk. */
    private fun Throwable.isNoSpaceLeft(): Boolean = generateSequence(this) { it.cause }
        .take(MAX_CAUSE_DEPTH)
        .any { t -> noSpaceMarkers.any { marker -> t.message?.contains(marker) == true } }

    /** Guards against cyclic or very deep cause chains. */
    private const val MAX_CAUSE_DEPTH = 8
}
