/**
 * Contract for running a tool in the background (`core:domain`, P7.5).
 *
 * The "process" step of pick → configure → process → result. Screens (`feature:tools`
 * Processing) start a job here and watch its state; the implementation (`WorkManagerToolJobRepository`
 * in `core:work`) runs it as a WorkManager job, so it keeps going when the user leaves the app and
 * starts again after the process is killed. Only tool ids and document refs go in, only refs come
 * out (never bytes, CLAUDE.md). Pure Kotlin.
 */
package com.paperloom.pdf.core.domain.tool

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import kotlinx.coroutines.flow.Flow

/**
 * What to run.
 *
 * @property tool the tool.
 * @property inputs the picked PDFs, in the user's order. Never logged.
 * @property options the tool's settings from its configure screen (session 8A); [ToolOptions.None]
 *   for tools without settings.
 */
data class ToolJobRequest(
    val tool: ToolId,
    val inputs: List<PdfDocumentRef>,
    val options: ToolOptions = ToolOptions.None
) {
    /** Hides the refs (ADR-007). */
    override fun toString(): String = "ToolJobRequest($tool, ${inputs.size} files)"
}

/** The state of one background job, as the Processing screen shows it. */
sealed interface ToolJobState {
    /** Waiting to start (or waiting to start again after Android stopped it). */
    data object Queued : ToolJobState

    /** Working; [progress] is null until the tool reports its first step. */
    data class Running(val progress: ToolProgress?) : ToolJobState

    /**
     * Finished.
     *
     * @property outputs the finished files (`file://` refs in the app's private outputs folder),
     *   ready for the Result step (P7.6) and "Save as" (P7.7).
     */
    data class Succeeded(val outputs: List<PdfDocumentRef>) : ToolJobState {
        /** Hides the refs (ADR-007). */
        override fun toString(): String = "Succeeded(${outputs.size} outputs)"
    }

    /**
     * Failed; nothing was written (partial output is deleted).
     *
     * @property error the catalogue error to show (P7.8): E01/E02/E04 file errors, E10/E20 bad
     *   PDF, E21/E22 password, E03 storage, E40 memory, E41 tool failed, E44 timed out.
     */
    data class Failed(val error: AppError) : ToolJobState

    /** The user cancelled; partial output is deleted. Never shown as an error (E45). */
    data object Cancelled : ToolJobState
}

/** Starts, watches and cancels tool jobs. Main-safe; never throws (except cancellation). */
interface ToolJobRepository {

    /**
     * Queues [request] to run in the background.
     *
     * @return the job id (keep it in saved state to watch the job again after process death),
     *   or E41 `ToolFailed` if the job couldn't be queued.
     */
    suspend fun start(request: ToolJobRequest): AppResult<String>

    /**
     * The job's state, updated as it runs; ends never (keep collecting until the screen leaves).
     * An unknown or malformed id emits [ToolJobState.Failed] with E41.
     */
    fun observe(jobId: String): Flow<ToolJobState>

    /** Cancels the job; its partial output is deleted by the job itself. Never fails. */
    suspend fun cancel(jobId: String)
}
