/**
 * [ToolJobRepository] on WorkManager (`core:work`, P7.5).
 *
 * Each job is a unique `OneTimeWorkRequest` for [ToolWorker], expedited when the quota allows
 * (otherwise it runs as normal work; the worker still promotes itself to a foreground service).
 * WorkManager keeps the job and its result in its own database, so the Processing screen can find
 * it again by id after process death. Bound in `di/WorkModule`.
 */
package com.paperloom.pdf.core.work

import android.content.Context
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.ToolJobRepository
import com.paperloom.pdf.core.domain.tool.ToolJobRequest
import com.paperloom.pdf.core.domain.tool.ToolJobState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Starts, watches and cancels [ToolWorker] jobs. */
class WorkManagerToolJobRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logger: Logger
) : ToolJobRepository {

    // Looked up on use, not at injection: WorkManager initialises on first getInstance, after
    // Application.onCreate has set up the Hilt worker factory.
    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    override suspend fun start(request: ToolJobRequest): AppResult<String> = try {
        val work = OneTimeWorkRequestBuilder<ToolWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(ToolWorkData.input(request))
            .addTag(TAG_TOOL_JOB)
            .build()
        // enqueue only writes to WorkManager's database on its own background thread.
        workManager.enqueue(work)
        AppResult.Success(work.id.toString())
    } catch (e: IllegalStateException) {
        // Input too large for Data (over 10 KB) or WorkManager not initialised.
        logger.w(TAG, e) { "couldn't queue ${request.tool.key}" }
        AppResult.Failure(AppError.ToolFailed(e))
    } catch (e: IllegalArgumentException) {
        logger.w(TAG, e) { "couldn't queue ${request.tool.key}" }
        AppResult.Failure(AppError.ToolFailed(e))
    }

    override fun observe(jobId: String): Flow<ToolJobState> {
        val id = jobId.toUuidOrNull() ?: return flowOf(ToolJobState.Failed(AppError.ToolFailed()))
        return workManager.getWorkInfoByIdFlow(id)
            // null = pruned from WorkManager's database (very old job) or never existed.
            .map { info -> info?.toJobState() ?: ToolJobState.Failed(AppError.ToolFailed()) }
            .distinctUntilChanged()
    }

    override suspend fun cancel(jobId: String) {
        jobId.toUuidOrNull()?.let(workManager::cancelWorkById)
    }

    /** WorkManager's view → the app's. A re-queued job (after a stop) shows as [ToolJobState.Queued]. */
    private fun WorkInfo.toJobState(): ToolJobState = when (state) {
        WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> ToolJobState.Queued
        WorkInfo.State.RUNNING -> ToolJobState.Running(ToolWorkData.readProgress(progress))
        WorkInfo.State.SUCCEEDED -> ToolJobState.Succeeded(ToolWorkData.readOutputs(outputData))
        WorkInfo.State.FAILED -> ToolJobState.Failed(ToolWorkData.readError(outputData))
        WorkInfo.State.CANCELLED -> ToolJobState.Cancelled
    }

    /** Job ids come from saved state; a malformed one (never expected) reads as unknown. */
    private fun String.toUuidOrNull(): UUID? = runCatching { UUID.fromString(this) }.getOrNull()

    /** Constants. */
    private companion object {
        /** Tag on every tool job (lets a later step list or cancel them all). */
        const val TAG_TOOL_JOB = "tool-job"
        const val TAG = "ToolJobs"
    }
}
