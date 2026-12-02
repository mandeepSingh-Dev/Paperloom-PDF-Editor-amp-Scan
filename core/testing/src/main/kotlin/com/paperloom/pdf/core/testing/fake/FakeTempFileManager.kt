/**
 * [TempFileManager] for tests, creating real folders under a test directory (`core:testing`, P4.3).
 *
 * Pass a JUnit `TemporaryFolder` root. Job folders really exist (code under test can write into
 * them); [liveJobs] and [endedJobs] let tests assert that every job they started was ended.
 * Force failures with [nextCreateError]; simulate low storage with [storageLow].
 */
package com.paperloom.pdf.core.testing.fake

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.model.file.TempJob
import java.io.File

/**
 * Fake temp-file manager.
 *
 * @param root folder for job folders (e.g. `temporaryFolder.root`).
 */
class FakeTempFileManager(private val root: File) : TempFileManager {

    private var counter = 0
    private val live = linkedMapOf<String, TempJob>()
    private val ended = mutableListOf<TempJob>()

    /** If set, the next [createJob] fails with this error (once). */
    var nextCreateError: AppError? = null

    /** Whether [freeSpaceIfLow] reports low storage (and cleans stale folders). */
    var storageLow: Boolean = false

    /** Jobs created and not yet ended. */
    val liveJobs: List<TempJob> get() = live.values.toList()

    /** Jobs ended so far, oldest first. */
    val endedJobs: List<TempJob> get() = ended.toList()

    override suspend fun createJob(): AppResult<TempJob> {
        nextCreateError?.let {
            nextCreateError = null
            return AppResult.Failure(it)
        }
        val id = "job-${++counter}"
        val job = TempJob(id, File(root, id).apply { mkdirs() })
        live[id] = job
        return AppResult.Success(job)
    }

    override suspend fun endJob(job: TempJob) {
        job.directory.deleteRecursively()
        live.remove(job.id)?.let { ended += it }
    }

    override suspend fun cleanStaleFiles(): Int =
        root.listFiles().orEmpty().filter { it.name !in live }.count { it.deleteRecursively() }

    override suspend fun freeSpaceIfLow(): Boolean {
        if (!storageLow) return false
        cleanStaleFiles()
        return true
    }
}
