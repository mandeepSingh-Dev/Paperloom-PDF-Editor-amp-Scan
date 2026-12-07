/**
 * Short-lived FileProvider copies for explicitly confirmed vault sharing.
 */
package com.paperloom.pdf.vault

import android.net.Uri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.vault.VaultRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.di.ApplicationScope
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Produces decrypted copies only after the workspace's share warning is accepted.
 *
 * @param vault streams the requested PDF while authorized.
 * @param temp manages app-private, FileProvider-compatible scratch jobs.
 * @param files prepares a URI that can be granted to the user's share target.
 * @param scope keeps the cleanup timer alive while Android's chooser is outside the app.
 */
internal class VaultSharing @Inject constructor(
    private val vault: VaultRepository,
    private val temp: TempFileManager,
    private val files: FileRepository,
    @ApplicationScope private val scope: CoroutineScope,
    private val dispatchers: DispatcherProvider
) {
    /** Authenticates [id] completely before returning a read-grant URI. */
    suspend fun prepare(id: UUID): AppResult<String> = temp.createJob().flatMap { job ->
        var retained = false
        try {
            val target = job.file("vault-share.pdf")
            val io = copyShare(id, target)
            io.flatMap {
                files.shareableUri(PdfDocumentRef(Uri.fromFile(target).toString())).also { outcome ->
                    if (outcome is AppResult.Success) {
                        scope.launch {
                            delay(SHARE_LIFETIME_MILLIS)
                            temp.endJob(job)
                        }
                        retained = true
                    }
                }
            }
        } finally {
            if (!retained) withContext(NonCancellable) { temp.endJob(job) }
        }
    }

    /** Writes [id] to [target] on the IO dispatcher, closing it before a URI can be shared. */
    private suspend fun copyShare(id: UUID, target: File): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingApp {
                target.outputStream().use { vault.copyTo(id, it) }
            }.flatMap { it }
        }

    private companion object {
        const val SHARE_LIFETIME_MILLIS = 2 * 60 * 1000L
    }
}
