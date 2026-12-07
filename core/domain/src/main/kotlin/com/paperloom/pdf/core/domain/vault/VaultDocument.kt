/**
 * A session-bound, seekable vault PDF stream for platform rendering.
 */
package com.paperloom.pdf.core.domain.vault

import java.io.Closeable

/** A blocking read-only source. Use it on a dedicated IO thread and close it with the reader. */
interface VaultDocument : Closeable {
    /** Length of the PDF in bytes, excluding encrypted record metadata. */
    val size: Long

    /**
     * Reads up to [count] authenticated PDF bytes at [offset] into [destination].
     *
     * @return number of bytes read, zero at end of file.
     * @throws java.io.IOException if the session expired, the record changed, or the bytes cannot authenticate.
     */
    fun readAt(offset: Long, destination: ByteArray, count: Int): Int
}
