/**
 * Error mapping for writes (`core:data`, P4.4, ADR-006).
 *
 * [com.paperloom.pdf.core.common.error.DefaultThrowableMapper] treats a plain `IOException` as a
 * read failure (E04); when saving, the same exception means the write failed (E05).
 */
package com.paperloom.pdf.core.data.file

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.DefaultThrowableMapper
import com.paperloom.pdf.core.common.error.ThrowableMapper
import java.io.FileNotFoundException
import java.io.IOException

/** Like the default mapper, but a generic `IOException` becomes E05 `WriteFailed`. */
internal object WriteThrowableMapper : ThrowableMapper {
    override fun map(throwable: Throwable): AppError {
        val default = DefaultThrowableMapper.map(throwable)
        // Keep the specific results (E01 missing target, E03 disk full, E02 revoked grant).
        val isGenericIo = throwable is IOException && throwable !is FileNotFoundException &&
            default is AppError.ReadFailed
        return if (isGenericIo) AppError.WriteFailed(throwable) else default
    }
}
