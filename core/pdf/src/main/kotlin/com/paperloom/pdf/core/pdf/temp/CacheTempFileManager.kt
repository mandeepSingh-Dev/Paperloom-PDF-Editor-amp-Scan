/**
 * [TempFileManager] storing job folders in the app's cache dir (`core:pdf`, P4.3).
 *
 * Layout: `<cacheDir>/paperloom-temp/job-<uuid>/`. Provided as a singleton by `di/PdfModule`.
 * Cleanup happens in three places:
 * - **Job end:** [endJob] deletes the folder (tools, workers, render sessions call it in `finally`).
 * - **App start:** `PaperloomApplication` calls [cleanStaleFiles] + [freeSpaceIfLow] on a
 *   background coroutine; any folder no live job owns is a leftover of a dead process.
 * - **Low storage:** [createJob] calls [freeSpaceIfLow] first, which also purges caches such as
 *   page thumbnails. Folders sit in the cache dir, so Android can also clear them when the device
 *   runs out of space.
 */
package com.paperloom.pdf.core.pdf.temp

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.model.file.TempJob
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.withContext

/**
 * Cache-dir job folders.
 *
 * @param root folder that holds all job folders; created on demand.
 * @param storage free-space probe.
 * @param purgeableDirectories cache folders whose *contents* may be deleted when storage is low
 *   (e.g. the thumbnail disk cache). The folders themselves are kept.
 * @param dispatchers IO dispatcher for all disk work.
 * @param logger counts only, never paths (ADR-007).
 * @param lowStorageBytes below this much free space, storage counts as low.
 */
class CacheTempFileManager(
    private val root: File,
    private val storage: StorageSpace,
    private val purgeableDirectories: List<File>,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
    private val lowStorageBytes: Long = LOW_STORAGE_BYTES
) : TempFileManager {

    /** Ids of jobs created by this process and not yet ended. */
    private val liveJobs: MutableSet<String> = ConcurrentHashMap.newKeySet()

    override suspend fun createJob(): AppResult<TempJob> = withContext(dispatchers.io) {
        freeSpaceIfLowBlocking()
        val id = JOB_PREFIX + UUID.randomUUID()
        // Register before creating the folder: a concurrent cleanStaleFiles() must never see a
        // brand-new folder that no live job owns yet, or it would delete it under the job.
        liveJobs += id
        val directory = File(root, id)
        if (directory.mkdirs() || directory.isDirectory) {
            AppResult.Success(TempJob(id, directory))
        } else {
            liveJobs -= id
            val error = if (storage.availableBytes() <
                lowStorageBytes
            ) {
                AppError.StorageFull()
            } else {
                AppError.WriteFailed()
            }
            logger.w(TAG) { "createJob failed: ${error.code}" }
            AppResult.Failure(error)
        }
    }

    override suspend fun endJob(job: TempJob) = withContext(dispatchers.io) {
        // Only ever delete inside our own root, whatever TempJob we are handed.
        if (job.directory.parentFile == root) job.directory.deleteRecursively()
        // Unregister after deleting, so a concurrent stale cleanup never races on a half-deleted folder.
        liveJobs -= job.id
        Unit
    }

    override suspend fun cleanStaleFiles(): Int = withContext(dispatchers.io) { cleanStaleFilesBlocking() }

    override suspend fun freeSpaceIfLow(): Boolean = withContext(dispatchers.io) { freeSpaceIfLowBlocking() }

    private fun cleanStaleFilesBlocking(): Int {
        val stale = root.listFiles().orEmpty().filter { it.name !in liveJobs }
        val deleted = stale.count { it.deleteRecursively() }
        if (deleted > 0) logger.i(TAG) { "deleted $deleted stale temp folder(s)" }
        return deleted
    }

    private fun freeSpaceIfLowBlocking(): Boolean {
        if (storage.availableBytes() >= lowStorageBytes) return false
        cleanStaleFilesBlocking()
        purgeableDirectories.forEach { directory -> directory.listFiles()?.forEach { it.deleteRecursively() } }
        logger.i(TAG) { "low storage: purged stale temp folders and caches" }
        return true
    }

    /** Defaults. */
    companion object {
        /** Name of [root] inside the cache dir. */
        const val ROOT_DIR_NAME = "paperloom-temp"

        /**
         * 256 MB: below this, PDF tools risk failing mid-write (a 300-page output plus PdfBox
         * scratch files can need ~100 MB), and Android itself starts warning around 500 MB / 5 %.
         */
        const val LOW_STORAGE_BYTES = 256L * 1024 * 1024

        private const val JOB_PREFIX = "job-"
        private const val TAG = "TempFiles"
    }
}
