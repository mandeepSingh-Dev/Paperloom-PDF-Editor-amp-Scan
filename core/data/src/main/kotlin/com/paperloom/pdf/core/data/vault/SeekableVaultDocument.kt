/**
 * Exposes the authenticated PDF bytes from one encrypted vault record without a plaintext file.
 */
package com.paperloom.pdf.core.data.vault

import com.google.crypto.tink.StreamingAead
import com.paperloom.pdf.core.domain.vault.VaultDocument
import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.Channels
import java.nio.channels.FileChannel
import java.nio.channels.SeekableByteChannel
import java.nio.file.StandardOpenOption
import java.util.UUID

/**
 * Opens [file] with [cipher], authenticates its record header and binds the reader to [authorize].
 */
internal fun openSeekableVaultDocument(
    file: File,
    id: UUID,
    cipher: StreamingAead,
    authorize: () -> Unit
): VaultDocument {
    val ciphertext = FileChannel.open(file.toPath(), StandardOpenOption.READ)
    var decrypted: SeekableByteChannel? = null
    try {
        val channel = cipher.newSeekableDecryptingChannel(ciphertext, id.associatedData())
        decrypted = channel
        // This wrapper has no read-ahead: channel.position() is exactly the first PDF byte.
        DataInputStream(Channels.newInputStream(channel)).readVaultHeader(id)
        val offset = channel.position()
        val length = channel.size() - offset
        if (length <= 0) throw IOException("Vault PDF is empty")
        authorize()
        return SeekableVaultDocument(channel, offset, length, authorize)
    } catch (error: Throwable) {
        runCatching { (decrypted ?: ciphertext).close() }
        throw error
    }
}

/** Maps PDF offsets to the streaming cipher's authenticated byte offsets. */
private class SeekableVaultDocument(
    private val channel: SeekableByteChannel,
    private val prefix: Long,
    private val length: Long,
    private val authorize: () -> Unit
) : VaultDocument {
    override val size: Long
        get() {
            authorize()
            return length
        }

    @Synchronized
    override fun readAt(offset: Long, destination: ByteArray, count: Int): Int {
        authorize()
        require(offset >= 0 && count in 0..destination.size)
        if (offset >= length || count == 0) return 0
        val requested = minOf(count.toLong(), length - offset).toInt()
        val buffer = ByteBuffer.wrap(destination, 0, requested)
        channel.position(prefix + offset)
        while (buffer.hasRemaining()) {
            authorize()
            if (channel.read(buffer) <= 0) throw IOException("Incomplete vault PDF read")
        }
        authorize()
        return requested
    }

    @Synchronized
    override fun close() {
        channel.close()
    }
}
