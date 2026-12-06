/**
 * OCR configure state (feature:tools-create, P15.1). Reads page counts and emits the selected OCR settings.
 */
package com.paperloom.pdf.feature.tools.create.ocr

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.map
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.ocr.OcrInspection
import com.paperloom.pdf.core.domain.ocr.OcrInspectionRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.OcrScript
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.create.OcrRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Configure screen state.
 *
 * @property ref selected document.
 * @property name displayed file name.
 * @property inspection detected page counts.
 * @property script active recognizer choice.
 * @property error failed preflight message, if any.
 * @property starting the job has been requested.
 */
@Immutable
internal data class OcrUiState(
    val ref: PdfDocumentRef,
    val name: String = "",
    val inspection: OcrInspection? = null,
    val script: OcrScript = OcrScript.Latin,
    val error: UiMessage? = null,
    val starting: Boolean = false
) {
    /** Prevents names and document references from appearing in logs. */
    override fun toString(): String = "OcrUiState(<redacted>, ready=${inspection != null})"
}

/** Make Searchable screen actions. */
internal sealed interface OcrEvent {
    /** Chooses [script]. */
    data class SelectScript(val script: OcrScript) : OcrEvent
    data object Retry : OcrEvent
    data object Start : OcrEvent
}

/**
 * Inspects the selected document and hands its choices to the worker.
 *
 * @param savedState contains the typed configure route.
 * @param files supplies the display name.
 * @param inspector counts existing text and image-only pages.
 */
@HiltViewModel
internal class OcrViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val files: FileRepository,
    private val inspector: OcrInspectionRepository
) : BaseViewModel<OcrUiState, OcrEvent, ToolOptions.Ocr>(
    OcrUiState(ref = PdfDocumentRef(savedState.toRoute<OcrRoute>().documentUri))
) {
    private var inspectionJob: Job? = null

    init {
        inspect()
    }

    /** Applies [event] to configuration or starts a background run. */
    override fun onEvent(event: OcrEvent) {
        when (event) {
            is OcrEvent.SelectScript -> if (!currentState.starting) setState { copy(script = event.script) }
            OcrEvent.Retry -> if (!currentState.starting) inspect()
            OcrEvent.Start -> if (!currentState.starting && (currentState.inspection?.imageOnlyCount ?: 0) > 0) {
                setState { copy(starting = true) }
                sendEffect(ToolOptions.Ocr(currentState.script))
            }
        }
    }

    private fun inspect() {
        inspectionJob?.cancel()
        setState { copy(error = null, inspection = null) }
        inspectionJob = viewModelScope.launch {
            val ref = currentState.ref
            val result = files.describe(ref).flatMap { entry ->
                inspector.inspect(ref).map { entry.displayName to it }
            }
            when (result) {
                is AppResult.Success -> setState { copy(name = result.value.first, inspection = result.value.second) }
                is AppResult.Failure -> setState { copy(error = result.error.toUiMessage()) }
            }
        }
    }
}
