/**
 * Contract for scratch files (`core:domain`, P4.3).
 *
 * Every job that writes temporary files (a tool run, a worker, a render session of an encrypted
 * file) asks for a [TempJob] folder and ends it when done, so leftovers never pile up in the
 * cache. Implemented by `CacheTempFileManager` in `core:pdf`; tests use `FakeTempFileManager`
 * from `core:testing`. Pure Kotlin (`java.io.File` only) so `core:data` and `core:work` can use it too.
 */
package com.paperloom.pdf.core.domain.file

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.file.TempJob

/** Creates and cleans per-job scratch folders. All functions are main-safe. */
interface TempFileManager {

    /**
     * Creates a new, empty job folder. Frees space first if storage is low.
     *
     * @return the job, or E03 `StorageFull` / E06 `WriteFailed` if the folder can't be created.
     */
    suspend fun createJob(): AppResult<TempJob>

    /** Deletes [job]'s folder and everything in it. Safe to call twice; never fails. */
    suspend fun endJob(job: TempJob)

    /**
     * Deletes every job folder that no live job of this process owns: leftovers from a crash or
     * a killed process (WorkManager re-runs interrupted work from the start, so an old folder is
     * never resumed). Run on app start, in the background.
     *
     * @return the number of folders deleted.
     */
    suspend fun cleanStaleFiles(): Int

    /**
     * If free storage is below the low-storage threshold, deletes stale job folders and other
     * purgeable caches (e.g. page thumbnails). Live jobs are never touched.
     *
     * @return true if storage was low and a cleanup ran.
     */
    suspend fun freeSpaceIfLow(): Boolean
}
