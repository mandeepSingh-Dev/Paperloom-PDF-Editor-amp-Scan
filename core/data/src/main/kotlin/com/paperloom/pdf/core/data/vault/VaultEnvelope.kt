/**
 * Versioned encrypted metadata prefix and bounded streams for vault records.
 */
package com.paperloom.pdf.core.data.vault

import com.google.crypto.tink.StreamingAead
import com.paperloom.pdf.core.model.vault.VaultEntry
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** The plaintext supplied to import does not contain a PDF header. */
internal class VaultNotAPdf : IOException()

/** Writes the metadata and all bytes from [source] into [pending] using [cipher]. */
internal suspend fun encryptVaultEntry(
    cipher: StreamingAead,
    entry: VaultEntry,
    source: InputStream,
    pending: File,
    authorize: () -> Unit
) {
    val input = BufferedInputStream(source)
    if (!input.hasPdfHeader()) throw VaultNotAPdf()
    pending.outputStream().buffered().use { output ->
        DataOutputStream(cipher.newEncryptingStream(output, entry.id.associatedData())).use { encrypted ->
            encrypted.writeInt(RECORD_VERSION)
            encrypted.writeUTF(entry.displayName)
            encrypted.writeLong(entry.sizeBytes)
            encrypted.writeLong(entry.addedAtMillis)
            copyVaultStream(input, encrypted, authorize)
        }
    }
}

/**
 * Reads the authenticated metadata for [id]. If [destination] is provided, verifies the entire PDF
 * stream through EOF as it copies into the caller's private staging sink.
 */
internal suspend fun readVaultEntry(
    cipher: StreamingAead,
    file: File,
    id: UUID,
    destination: OutputStream? = null,
    authorize: () -> Unit = {}
): VaultEntry = file.inputStream().buffered().use { input ->
    DataInputStream(cipher.newDecryptingStream(input, id.associatedData())).use { decrypted ->
        val entry = decrypted.readVaultHeader(id)
        if (destination != null) copyVaultStream(decrypted, destination, authorize)
        entry
    }
}

/** Reads the version and authenticated metadata prefix for [id]. */
internal fun DataInputStream.readVaultHeader(id: UUID): VaultEntry {
    if (readInt() != RECORD_VERSION) throw IOException("Unsupported vault record")
    return VaultEntry(id, readUTF(), readLong(), readLong())
}

/** Checks the permitted leading PDF-header region without consuming it for encryption. */
private fun BufferedInputStream.hasPdfHeader(): Boolean {
    val prefix = ByteArray(HEADER_LIMIT)
    mark(prefix.size)
    var offset = 0
    while (offset < prefix.size) {
        val read = read(prefix, offset, prefix.size - offset)
        if (read <= 0) break
        offset += read
    }
    reset()
    return String(prefix, 0, offset, Charsets.ISO_8859_1).contains("%PDF-")
}

/** Copies in bounded chunks, giving cancellation a chance to stop a large operation. */
private suspend fun copyVaultStream(input: InputStream, output: OutputStream, authorize: () -> Unit) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    val context = currentCoroutineContext()
    while (true) {
        context.ensureActive()
        authorize()
        val size = input.read(buffer)
        if (size < 0) break
        output.write(buffer, 0, size)
    }
}

/** Binds a ciphertext to its record identity, so swapping files cannot swap their contents. */
internal fun UUID.associatedData(): ByteArray = "paperloom:vault:entry:v1:$this".toByteArray(Charsets.UTF_8)

private const val HEADER_LIMIT = 1024
private const val RECORD_VERSION = 1
