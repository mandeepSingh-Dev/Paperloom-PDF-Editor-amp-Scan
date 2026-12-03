/**
 * State, events and effects of the Processing screen (`feature:tools`, P7.5 + P7.8).
 *
 * The third of the four tool steps: a running job's progress (canvas `Processing`) or, when it
 * fails, the catalogue message with Retry / Report (canvas `ErrorState`, tool variant).
 */
package com.paperloom.pdf.feature.tools.processing

import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.tool.stepText

/** What the screen is showing. */
sealed interface ProcessingPhase {
    /**
     * The job is queued or running.
     *
     * @property progress the latest report, or null before the first one (spinning ring).
     */
    data class Working(val progress: ToolProgress?) : ProcessingPhase

    /** The job failed (P7.8); [message] is its catalogue message with Retry / Report. */
    data class Failed(val message: UiMessage) : ProcessingPhase

    /** Finished or cancelled; the screen is about to be left. */
    data object Leaving : ProcessingPhase
}

/** How a row of the step list is drawn. */
enum class StepStatus {
    /** Finished: filled green tick. */
    Done,

    /** Running now: ring with a dot. */
    Current,

    /** Not reached yet: empty ring, muted text. */
    Pending
}

/**
 * Everything the Processing screen shows.
 *
 * @property tool the running tool.
 * @property files its input PDFs (kept for Retry and "Choose another file").
 * @property options the tool's settings, encoded (`ToolOptions.encode`, session 8A); "" for none.
 *   Kept for Retry. Settings only, no user data.
 * @property phase working, failed or leaving.
 * @property showCancelDialog the "Stop …?" confirmation is open.
 * @property isCancelling the user confirmed; waiting for the job to stop.
 * @property shakeTrigger bumped when a failure appears, so the error view shakes (ADR-009).
 */
data class ProcessingUiState(
    val tool: Tool,
    val files: List<PdfDocumentRef>,
    val options: String = "",
    val phase: ProcessingPhase = ProcessingPhase.Working(null),
    val showCancelDialog: Boolean = false,
    val isCancelling: Boolean = false,
    val shakeTrigger: Int = 0
) {
    private val progress: ToolProgress? get() = (phase as? ProcessingPhase.Working)?.progress

    /** Ring fill 0–1, or null for a spinning ring (not started, or not measurable yet). */
    val fraction: Float? get() = progress?.fraction

    /** "Working on page 7 of 24" and friends (shared with the notification). */
    val stepText: UiText get() = progress.stepText

    /** The three steps with their status, in order (canvas: Read · Compress · Save). */
    val steps: List<Pair<ToolStep, StepStatus>>
        get() {
            val current = progress?.step
            return ToolStep.entries.map { step ->
                val status = when {
                    current == null -> StepStatus.Pending
                    step.ordinal < current.ordinal -> StepStatus.Done
                    step == current -> StepStatus.Current
                    else -> StepStatus.Pending
                }
                step to status
            }
        }

    /** Hides the URIs (ADR-007). */
    override fun toString(): String = "ProcessingUiState(${tool.id}, ${files.size} files, $phase)"
}

/** User actions on the Processing screen. */
sealed interface ProcessingEvent {
    /** ✕ or system back: asks to cancel while working, leaves after a failure. */
    data object Close : ProcessingEvent

    /** "Cancel" button: asks for confirmation. */
    data object CancelClicked : ProcessingEvent

    /** "Stop" in the confirmation. */
    data object CancelConfirmed : ProcessingEvent

    /** "Keep going" or dismissing the confirmation. */
    data object CancelDismissed : ProcessingEvent

    /** A button on the failure view (Retry, Report, Choose another file …). */
    data class ErrorAction(val action: UiAction) : ProcessingEvent
}

/** One-off effects of the Processing screen. */
sealed interface ProcessingEffect {
    /** The job succeeded; `:app` shows the result (P7.6). */
    data class Finished(val tool: ToolId, val outputs: List<PdfDocumentRef>) : ProcessingEffect {
        /** Hides the refs (ADR-007). */
        override fun toString(): String = "Finished($tool, ${outputs.size} outputs)"
    }

    /** Cancelled, or closed after a failure: back to the configure step. */
    data object Leave : ProcessingEffect

    /** "Choose another file" / "Open again": back to the picker with the current files. */
    data class ChangeFiles(val tool: ToolId, val files: List<PdfDocumentRef>) : ProcessingEffect

    /** "Report": open the share sheet with a code-only report (ADR-006 rule 6). */
    data class ShareReport(val code: ErrorCode) : ProcessingEffect
}
