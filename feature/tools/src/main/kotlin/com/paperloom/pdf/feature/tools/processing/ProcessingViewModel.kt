/**
 * ViewModel of the Processing screen (`feature:tools`, P7.5 + P7.8).
 *
 * Starts the tool job once and watches it through `ToolJobRepository` (WorkManager, `core:work`).
 * The job id is kept in [SavedStateHandle], so after rotation or process death the screen finds
 * the same job again instead of starting a second one; a job that finished while the app was gone
 * is reported as soon as the screen comes back (e.g. from the "finished" notification).
 * Failures show the catalogue message (ADR-006) with Retry (a new job), Report or "Choose another
 * file". Cancelling asks first; the job deletes its partial output itself.
 */
package com.paperloom.pdf.feature.tools.processing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.ToolJobRepository
import com.paperloom.pdf.core.domain.tool.ToolJobRequest
import com.paperloom.pdf.core.domain.tool.ToolJobState
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.ToolProcessingRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Runs and watches one tool job. */
@HiltViewModel
class ProcessingViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val jobs: ToolJobRepository
) : BaseViewModel<ProcessingUiState, ProcessingEvent, ProcessingEffect>(initialState(savedStateHandle)) {

    /** Collects the current job's state; replaced on Retry. */
    private var watching: Job? = null

    /** The current job's id once queued. */
    private val jobId: String? get() = savedStateHandle[KEY_JOB_ID]

    init {
        jobId?.let(::watch) ?: start()
    }

    override fun onEvent(event: ProcessingEvent) {
        val state = currentState
        when (event) {
            ProcessingEvent.Close -> when (state.phase) {
                is ProcessingPhase.Working -> askToCancel()
                is ProcessingPhase.Failed -> leave()
                ProcessingPhase.Leaving -> Unit
            }

            ProcessingEvent.CancelClicked -> askToCancel()
            ProcessingEvent.CancelConfirmed -> cancel()
            ProcessingEvent.CancelDismissed -> setState { copy(showCancelDialog = false) }
            is ProcessingEvent.ErrorAction -> onErrorAction(event.action)
        }
    }

    /** Queues a new job for the route's tool and files, then watches it. */
    private fun start() {
        setState { copy(phase = ProcessingPhase.Working(null), isCancelling = false) }
        viewModelScope.launch {
            val state = currentState
            // Options that can't be decoded (never expected) fall back to the tool's defaults.
            val options = ToolOptions.decode(state.options) ?: ToolOptions.None
            when (val started = jobs.start(ToolJobRequest(state.tool.id, state.files, options))) {
                // Cancelled while the job was being queued: stop it straight away.
                is AppResult.Success -> if (currentState.phase == ProcessingPhase.Leaving) {
                    jobs.cancel(started.value)
                } else {
                    savedStateHandle[KEY_JOB_ID] = started.value
                    watch(started.value)
                }

                is AppResult.Failure -> fail(started.error.toUiMessage())
            }
        }
    }

    private fun watch(id: String) {
        watching?.cancel()
        watching = viewModelScope.launch { jobs.observe(id).collect(::onJobState) }
    }

    private fun onJobState(job: ToolJobState) {
        // Once leaving, later emissions (e.g. the same final state again) change nothing.
        if (currentState.phase == ProcessingPhase.Leaving) return
        when (job) {
            ToolJobState.Queued -> setState { copy(phase = ProcessingPhase.Working(null)) }
            is ToolJobState.Running -> setState { copy(phase = ProcessingPhase.Working(job.progress)) }
            is ToolJobState.Succeeded -> {
                setState { copy(phase = ProcessingPhase.Leaving, showCancelDialog = false) }
                sendEffect(ProcessingEffect.Finished(currentState.tool.id, job.outputs))
            }

            is ToolJobState.Failed -> fail(job.error.toUiMessage())
            ToolJobState.Cancelled -> leave()
        }
    }

    private fun fail(message: UiMessage) {
        setState {
            copy(
                phase = ProcessingPhase.Failed(message),
                showCancelDialog = false,
                isCancelling = false,
                shakeTrigger = shakeTrigger + 1
            )
        }
    }

    private fun askToCancel() {
        if (!currentState.isCancelling) setState { copy(showCancelDialog = true) }
    }

    /** Stops the job; the Cancelled state then leaves. Without a job yet, leaves at once. */
    private fun cancel() {
        setState { copy(showCancelDialog = false, isCancelling = true) }
        val id = jobId ?: return leave()
        viewModelScope.launch { jobs.cancel(id) }
    }

    private fun onErrorAction(action: UiAction) {
        val state = currentState
        when (action) {
            UiAction.Retry -> {
                savedStateHandle.remove<String>(KEY_JOB_ID)
                start()
            }

            UiAction.Report -> (state.phase as? ProcessingPhase.Failed)?.let {
                sendEffect(ProcessingEffect.ShareReport(it.message.code))
            }

            UiAction.ChooseAnotherFile, UiAction.OpenAgain -> {
                setState { copy(phase = ProcessingPhase.Leaving) }
                sendEffect(ProcessingEffect.ChangeFiles(state.tool.id, state.files))
            }

            else -> leave()
        }
    }

    private fun leave() {
        setState { copy(phase = ProcessingPhase.Leaving, showCancelDialog = false) }
        sendEffect(ProcessingEffect.Leave)
    }

    private companion object {
        /** Saved-state key of the running job's id (survives process death). */
        const val KEY_JOB_ID = "processing_job_id"

        /** First state from the route; an unknown tool key falls back like the picker does. */
        fun initialState(handle: SavedStateHandle): ProcessingUiState {
            val route = handle.toRoute<ToolProcessingRoute>()
            val tool = ToolRegistry.find(route.toolKey) ?: ToolRegistry[ToolId.Organize]
            return ProcessingUiState(
                tool = tool,
                files = route.documentUris.map(::PdfDocumentRef),
                options = route.options
            )
        }
    }
}
