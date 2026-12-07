/**
 * Device-only encrypted PDF vault. Files and setup state stay outside backup and FileProvider roots.
 */
package com.paperloom.pdf.core.data.vault

import android.content.Context
import androidx.core.net.toUri
import com.google.crypto.tink.StreamingAead
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.DefaultThrowableMapper
import com.paperloom.pdf.core.common.error.ThrowableMapper
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.data.file.WriteThrowableMapper
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.vault.VaultDocument
import com.paperloom.pdf.core.domain.vault.VaultRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.vault.VaultEntry
import com.paperloom.pdf.core.model.vault.VaultStorageStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files
import java.security.GeneralSecurityException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Persists each PDF and its metadata as one authenticated, atomically committed ciphertext.
 *
 * @param context resolves original document streams and the no-backup location.
 * @param files obtains source display metadata.
 * @param dispatchers runs Keystore and file operations away from the main thread.
 * @param time records the time a PDF is added.
 * @param session checks in-process document authorization.
 */
@Singleton
internal class TinkVaultRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val files: FileRepository,
    private val dispatchers: DispatcherProvider,
    private val time: TimeSource,
    private val session: VaultAccessSession
) : VaultRepository {
    private val root = File(context.noBackupFilesDir, "vault")
    private val keys = VaultKeysets(root)
    private val setup by lazy { VaultStateStore(root) }
    private val lock = Mutex()

    /** Checks authenticated storage status without creating or replacing keys. */
    override suspend fun status(): AppResult<VaultStorageStatus> = operation {
        if (openCipher(provision = false) == null) VaultStorageStatus.NotPrepared else VaultStorageStatus.Ready
    }

    /** Prepares a fresh empty vault or authenticates the existing one. */
    override suspend fun prepare(): AppResult<Unit> = operation(write = true) {
        requireNotNull(openCipher(provision = true))
        // Interrupted imports left only opaque staging files. Another operation cannot run under this lock.
        cleanPending()
    }

    /** Lists metadata, leaving the bulk PDF bytes encrypted. */
    override suspend fun entries(): AppResult<List<VaultEntry>> = operation {
        val ticket = session.ticket()
        val cipher = requireCipher(ticket)
        val entries = children().mapNotNull { file ->
            currentCoroutineContext().ensureActive()
            requireSession(ticket)
            val id = file.recordId() ?: return@mapNotNull null
            readVaultEntry(cipher, file, id)
        }.sortedByDescending { it.addedAtMillis }
        requireSession(ticket)
        entries
    }

    /** Adds a PDF copy without touching the original [source]. */
    override suspend fun addCopy(source: PdfDocumentRef): AppResult<VaultEntry> =
        files.describe(source).flatMap { info ->
            operation(write = true) {
                val ticket = session.ticket()
                val cipher = requireCipher(ticket)
                cleanPending()
                val id = UUID.randomUUID()
                val entry = VaultEntry(id, info.displayName.take(MAX_NAME), info.sizeBytes, time.nowMillis())
                val original = context.contentResolver.openInputStream(source.uri.toUri())
                    ?: throw FileNotFoundException("PDF input unavailable")
                original.use { input ->
                    atomicVaultWrite(root, record(id)) { pending ->
                        encryptVaultEntry(cipher, entry, input, pending) { requireSession(ticket) }
                        requireSession(ticket)
                    }
                }
                entry
            }
        }

    /** Reads the full authenticated PDF for [id] into private [staging]. */
    override suspend fun copyTo(id: UUID, staging: OutputStream): AppResult<Unit> = operation {
        val ticket = session.ticket()
        readVaultEntry(requireCipher(ticket), record(id), id, destination = staging) { requireSession(ticket) }
        requireSession(ticket)
        Unit
    }

    /** Opens the encrypted record at [id] for on-demand page rendering without writing plaintext. */
    override suspend fun openDocument(id: UUID): AppResult<VaultDocument> = operation {
        val ticket = session.ticket()
        val cipher = requireCipher(ticket)
        openSeekableVaultDocument(record(id), id, cipher) {
            if (!session.isUnlocked || session.ticket() != ticket) throw IOException("Vault reader locked")
        }
    }

    /** Removes the committed encrypted file with [id]. */
    override suspend fun remove(id: UUID): AppResult<Unit> = operation(write = true) {
        requireCipher(session.ticket())
        if (!Files.deleteIfExists(record(id).toPath())) throw FileNotFoundException("Vault entry missing")
        Unit
    }

    /** Runs this operation on IO, serializing initialization and record access. */
    private suspend fun <T> operation(write: Boolean = false, block: suspend () -> T): AppResult<T> =
        withContext(dispatchers.io) {
            lock.withLock { runCatchingApp(VaultErrorMapper(write), block) }
        }

    /** Opens a current key and authenticates its setup marker, provisioning only an empty vault. */
    private suspend fun openCipher(provision: Boolean): StreamingAead? {
        val marker = if (root.exists()) setup.marker() else null
        if (marker == null) {
            if (children().any { it.recordId() != null }) throw VaultKeyUnavailable()
            if (!provision) return null
            if (!root.isDirectory && !root.mkdirs()) throw IOException("Vault directory unavailable")
            keys.create()
        } else if (!keys.exists) {
            throw VaultKeyUnavailable()
        }
        val cipher = keys.open()
        if (marker == null) {
            setup.initialize(cipher)
        } else {
            setup.verify(cipher, marker)
        }
        return cipher
    }

    /** Returns the current streaming key, or fails without implicitly provisioning storage. */
    private suspend fun requireCipher(ticket: Long): StreamingAead {
        requireSession(ticket)
        val cipher = openCipher(provision = false) ?: throw VaultNotPrepared()
        requireSession(ticket)
        return cipher
    }

    /** Rejects locked access and streams started by earlier sessions. */
    private fun requireSession(ticket: Long) {
        if (!session.isUnlocked || session.ticket() != ticket) throw VaultAccessLocked()
    }

    /** Reads the private directory; an unreadable directory is never treated as empty. */
    private fun children(): Array<File> =
        if (root.exists()) root.listFiles() ?: throw IOException("Vault directory unreadable") else emptyArray()

    /** Discards encrypted staging files from jobs interrupted before the atomic rename. */
    private fun cleanPending() {
        children().filter { it.name.startsWith("pending-") && it.name.endsWith(".part") }.forEach { it.delete() }
    }

    /** Builds a neutral filename for the opaque [id]. */
    private fun record(id: UUID): File = File(root, "$id$RECORD_SUFFIX")

    /** Accepts only canonical UUID filenames so unrelated files cannot be read as records. */
    private fun File.recordId(): UUID? {
        if (!name.endsWith(RECORD_SUFFIX)) return null
        val value = name.removeSuffix(RECORD_SUFFIX)
        val id = try { UUID.fromString(value) } catch (_: IllegalArgumentException) { return null }
        return id.takeIf { it.toString() == value }
    }

    private companion object {
        const val RECORD_SUFFIX = ".vault"
        const val MAX_NAME = 512
    }
}

/** Import and read/write catalogue mapping for the encrypted vault. */
private class VaultErrorMapper(private val write: Boolean) : ThrowableMapper {
    override fun map(throwable: Throwable): AppError = when (throwable) {
        is VaultKeyUnavailable -> AppError.KeyInvalidated(throwable)
        is VaultNotAPdf -> AppError.NotAPdf(throwable)
        is VaultNotPrepared -> AppError.ToolFailed(throwable)
        is VaultAccessLocked -> AppError.VaultLocked
        is GeneralSecurityException -> AppError.ReadFailed(throwable)
        else -> if (write) WriteThrowableMapper.map(throwable) else DefaultThrowableMapper.map(throwable)
    }
}

private class VaultNotPrepared : IllegalStateException()
private class VaultAccessLocked : IllegalStateException()
