/**
 * Error mapping for writes (`core:data`, P4.4, ADR-006).
 *
 * [com.paperloom.pdf.core.common.error.DefaultThrowableMapper] treats a plain `IOException` as a
 * read failure (E04); when saving, renaming or deleting, the same exception means the write failed
 * (E05).
 */
package com.paperloom.pdf.core.data.file

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.DefaultThrowableMapper
import com.paperloom.pdf.core.common.error.ThrowableMapper
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Like the default mapper, but a generic `IOException` becomes E05 `WriteFailed`. For rename and
 * delete (P5.3) also: [NameTakenException] → E07 `NameExists`; a provider refusing the operation
 * (`UnsupportedOperationException`, or `IllegalStateException` as `FileSystemProvider` throws on a
 * failed rename) → E05.
 */
internal object WriteThrowableMapper : ThrowableMapper {
    override fun map(throwable: Throwable): AppError = when (throwable) {
        is NameTakenException -> AppError.NameExists(throwable)
        is UnsupportedOperationException, is IllegalStateException -> AppError.WriteFailed(throwable)
        else -> mapIo(throwable)
    }

    private fun mapIo(throwable: Throwable): AppError {
        val default = DefaultThrowableMapper.map(throwable)
        // Keep the specific results (E01 missing target, E03 disk full, E02 revoked grant).
        val isGenericIo = throwable is IOException && throwable !is FileNotFoundException &&
            default is AppError.ReadFailed
        return if (isGenericIo) AppError.WriteFailed(throwable) else default
    }
}
