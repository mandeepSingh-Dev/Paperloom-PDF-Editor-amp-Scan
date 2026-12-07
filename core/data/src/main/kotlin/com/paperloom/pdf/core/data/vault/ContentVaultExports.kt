/**
 * Writes authenticated vault copies to a user-created shared document.
 */
package com.paperloom.pdf.core.data.vault

import android.content.Context
import android.provider.DocumentsContract
import androidx.core.net.toUri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.data.file.WriteThrowableMapper
import com.paperloom.pdf.core.domain.vault.VaultExports
import com.paperloom.pdf.core.domain.vault.VaultRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Stages a verified PDF in an anonymous private file descriptor before writing public bytes.
 *
 * @param context provides private scratch space and Android storage APIs.
 * @param dispatchers runs file operations off the main thread.
 * @param vault reads authenticated vault records.
 * @param session ensures a new unlock cannot resume an old export.
 */
internal class ContentVaultExports @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val vault: VaultRepository,
    private val session: VaultAccessSession
) : VaultExports {
    /** Stages [id] then copies to the granted [destination], removing incomplete outputs on failure. */
    override suspend fun export(id: UUID, destination: PdfDocumentRef): AppResult<Unit> {
        var complete = false
        try {
            return withContext(dispatchers.io) {
                val ticket = session.ticket()
                stageExport(id, destination, ticket).also { complete = it is AppResult.Success }
            }
        } finally {
            if (!complete) withContext(NonCancellable) { discard(destination) }
        }
    }

    private suspend fun stageExport(id: UUID, destination: PdfDocumentRef, ticket: Long): AppResult<Unit> =
        runCatchingApp(WriteThrowableMapper) {
            val temp = java.io.File.createTempFile("vault-stage-", ".tmp", context.cacheDir)
            try {
                RandomAccessFile(temp, "rw").use { scratch ->
                    // Unlink before decryption so a process death cannot leave a named plaintext file.
                    if (!temp.delete()) throw IOException("Cannot unlink private staging")
                    vault.copyTo(id, RandomAccessSink(scratch)).flatMap {
                        copyVerified(scratch, destination, ticket)
                    }
                }
            } finally {
                temp.delete()
            }
        }.flatMap { it }

    /** Removes a newly created [destination] after cancellation or an incomplete write. */
    override suspend fun discard(destination: PdfDocumentRef) {
        withContext(dispatchers.io) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, destination.uri.toUri()) }
        }
    }

    /** Copies the private staging descriptor only while the same session is active. */
    private suspend fun copyVerified(
        scratch: RandomAccessFile,
        destination: PdfDocumentRef,
        ticket: Long
    ): AppResult<Unit> {
        if (!session.permits(ticket)) return AppResult.Failure(AppError.VaultLocked)
        scratch.seek(0)
        val output = context.contentResolver.openOutputStream(destination.uri.toUri(), "w")
            ?: throw FileNotFoundException("No export output")
        output.use { sink ->
            val bytes = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                currentCoroutineContext().ensureActive()
                if (!session.permits(ticket)) return AppResult.Failure(AppError.VaultLocked)
                val size = scratch.read(bytes)
                if (size < 0) break
                sink.write(bytes, 0, size)
            }
        }
        return AppResult.Success(Unit)
    }
}

/** Adapts a caller-owned random access descriptor without closing it. */
private class RandomAccessSink(private val file: RandomAccessFile) : OutputStream() {
    override fun write(value: Int) = file.write(value)

    override fun write(bytes: ByteArray, offset: Int, count: Int) = file.write(bytes, offset, count)
}
