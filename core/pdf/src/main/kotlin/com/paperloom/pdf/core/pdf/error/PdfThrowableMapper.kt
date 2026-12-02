/**
 * PdfBox-aware exception mapping (`core:pdf`, P4.1, ADR-006).
 *
 * Chains in front of [DefaultThrowableMapper]: PdfBox-specific failures become PDF catalogue
 * errors (E20–E22); everything else (missing file, revoked permission, disk full, OOM) keeps its
 * standard mapping. Used through [pdfCatching].
 */
package com.paperloom.pdf.core.pdf.error

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.DefaultThrowableMapper
import com.paperloom.pdf.core.common.error.ThrowableMapper
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Maps PdfBox failures to [AppError]s.
 *
 * @param passwordSupplied whether the caller passed a non-empty password. PdfBox throws the same
 *   [InvalidPasswordException] for "no password" and "wrong password"; this decides between
 *   E21 `PasswordRequired` and E22 `WrongPassword`.
 */
class PdfThrowableMapper(private val passwordSupplied: Boolean = false) : ThrowableMapper {

    override fun map(throwable: Throwable): AppError = pdfBoxMapping(throwable) ?: DefaultThrowableMapper.map(throwable)

    private fun pdfBoxMapping(throwable: Throwable): AppError? = when {
        throwable is InvalidPasswordException ->
            if (passwordSupplied) AppError.WrongPassword(throwable) else AppError.PasswordRequired(throwable)

        // A missing file is never "corrupt", even if PdfBox happens to be the one that opened it.
        throwable is FileNotFoundException -> null

        // PdfBox reports parse failures as plain IOExceptions ("Missing root object", "Header
        // doesn't contain versioninfo", bad xref) and, for some malformed structures, as
        // RuntimeExceptions (ClassCast, NullPointer, IllegalArgument, IndexOutOfBounds). There is
        // no common type, so we look at where it was thrown: if the top frame is inside PdfBox,
        // the parser rejected the bytes (E20). An IOException thrown by the underlying stream
        // (e.g. a content provider that died) has a java.io/android top frame and stays E04.
        // Class names survive R8 because pdfbox.keep keeps com.tom_roush.**.
        (throwable is IOException || throwable is RuntimeException) && throwable.thrownByPdfBox() ->
            AppError.Corrupt(throwable)

        else -> null
    }

    private fun Throwable.thrownByPdfBox(): Boolean =
        stackTrace.firstOrNull()?.className?.startsWith(PDFBOX_PACKAGE) == true

    private companion object {
        const val PDFBOX_PACKAGE = "com.tom_roush."
    }
}
