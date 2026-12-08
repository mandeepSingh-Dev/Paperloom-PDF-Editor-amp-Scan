/**
 * The background job every tool runs in (`core:work`, P7.5).
 *
 * One `ToolWorker` = one tool run. It does everything tools share, so each tool only writes a
 * `ToolProcessor`:
 * 1. Runs as an expedited job and promotes itself to a foreground service (`dataSync` type) with a
 *    progress notification, so it keeps going when the user leaves the app.
 * 2. Creates a temp job folder (P4.3); the processor writes everything inside it. The tool's
 *    settings (`ToolOptions`, session 8A) are decoded from the job input and handed over in
 *    `ToolRunInput.options`.
 * 3. Publishes progress (`setProgress`) for the Processing screen and updates the notification.
 * 4. On success moves the outputs to `ToolOutputStore` (they must outlive the temp folder).
 * 5. Always ends the temp job in `finally`: cancel and failure leave no partial file.
 * 6. Records the run in tool history and, if the app isn't on screen, posts "finished"
 *    (both through [ToolJobReporter]).
 *
 * **Process death / Android stops the job:** WorkManager runs the job again from the start; the
 * old temp folder is removed by the app-start cleanup. After [MAX_ATTEMPTS] interrupted attempts
 * (e.g. Android 15's daily `dataSync` limit keeps stopping it) the job fails with E44 `TimedOut`.
 * **Cancel:** the coroutine is cancelled, the processor stops at its next suspension point and
 * `finally` deletes the temp folder. Logs carry the tool key and error codes only (ADR-007).
 */
package com.paperloom.pdf.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.errorOrNull
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlin.math.roundToInt
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Runs one tool job. Created by WorkManager through `HiltWorkerFactory` (configured in
 * `PaperloomApplication`); queued by `WorkManagerToolJobRepository`.
 */
@HiltWorker
class ToolWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val processors: Set<@JvmSuppressWildcards ToolProcessor>,
    private val tempFiles: TempFileManager,
    private val outputs: ToolOutputStore,
    private val reporter: ToolJobReporter
) : CoroutineWorker(context, params) {

    /** Last percentage shown in the notification, so it is updated at most 100 times. */
    private var notifiedPercent = -1

    /**
     * Asked by WorkManager for expedited jobs on Android 11 and older (they run as a foreground
     * service there) and when the job is promoted.
     */
    override suspend fun getForegroundInfo(): ForegroundInfo =
        reporter.foregroundInfo(id, ToolWorkData.readTool(inputData) ?: ToolId.Organize, null)

    override suspend fun doWork(): Result {
        // An unknown key means the job was queued by an older version for a tool that no longer
        // exists; there is no tool name for history or a notification, so just fail.
        val tool = ToolWorkData.readTool(inputData)
            ?: return Result.failure(ToolWorkData.failure(AppError.ToolFailed()))
        val processor = processors.firstOrNull { tool in it.tools }
        // Unreadable options (never expected; e.g. a job written by a newer version) fail like an
        // unknown tool.
        val options = ToolWorkData.readOptions(inputData)
        val result = when {
            runAttemptCount >= MAX_ATTEMPTS -> AppResult.Failure(AppError.TimedOut())
            processor == null || options == null -> AppResult.Failure(AppError.ToolFailed())
            else -> {
                goForeground(tool, null)
                reporter.started(tool, options)
                outputs.deleteExpired()
                run(tool, processor, options)
            }
        }
        return finish(tool, result)
    }

    /** Runs [processor] with [options] inside a fresh temp job and keeps its outputs. */
    private suspend fun run(
        tool: ToolId,
        processor: ToolProcessor,
        options: ToolOptions
    ): AppResult<List<PdfDocumentRef>> {
        val job = when (val created = tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return AppResult.Failure(created.error)
        }
        return try {
            val input = ToolRunInput(tool, ToolWorkData.readInputs(inputData), job, options)
            when (val processed = processor.process(input) { progress -> report(tool, progress) }) {
                is AppResult.Success -> outputs.keep(id.toString(), processed.value)
                is AppResult.Failure -> AppResult.Failure(processed.error)
            }
        } finally {
            // NonCancellable: on cancel this still has to run to delete the partial output.
            withContext(NonCancellable) { tempFiles.endJob(job) }
        }
    }

    /** Publishes [progress] to observers and, when the whole percentage changes, the notification. */
    private suspend fun report(tool: ToolId, progress: ToolProgress) {
        setProgress(ToolWorkData.progress(progress))
        val percent = progress.fraction?.let { (it * PERCENT).roundToInt() } ?: -1
        if (percent != notifiedPercent) {
            notifiedPercent = percent
            goForeground(tool, progress)
        }
    }

    /**
     * Shows or updates the foreground notification. Android 12+ refuses to start a foreground
     * service from the background (e.g. a re-run after process death started by JobScheduler):
     * then the job simply continues as an expedited / regular job without it.
     */
    private suspend fun goForeground(tool: ToolId, progress: ToolProgress?) {
        try {
            setForeground(reporter.foregroundInfo(id, tool, progress))
        } catch (e: IllegalStateException) {
            reporter.foregroundRefused(e)
        }
    }

    /** Reports the outcome and turns [result] into a WorkManager result. */
    private suspend fun finish(tool: ToolId, result: AppResult<List<PdfDocumentRef>>): Result {
        reporter.finished(id, tool, result.errorOrNull())
        return when (result) {
            is AppResult.Success -> Result.success(ToolWorkData.success(result.value))
            is AppResult.Failure -> Result.failure(ToolWorkData.failure(result.error))
        }
    }

    /** Constants. */
    private companion object {
        /** Interrupted attempts (process death, Android stopping the job) before E44. */
        const val MAX_ATTEMPTS = 3
        const val PERCENT = 100
    }
}
