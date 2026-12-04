/**
 * ViewModel of the Annotate screen (`feature:annotate`, P11.3 drawing layer).
 *
 * Opens the document twice, both on IO inside repositories: through `ViewerRepository` (holds a
 * render session so the page images draw, and gives each page's rendered size) and through
 * `PageGeometryRepository` (each page's crop box and `/Rotate`, for P11.1's coordinate math and
 * the P11.5 writer). The password comes from the route's `ToolSecretStore` handle (the viewer's
 * open password) or the remembered one; it stays in memory for the life of the screen only and is
 * never logged (ADR-007, ADR-010).
 *
 * Drawing: every finished gesture arrives as one event and becomes one `AnnotationEditor` change
 * (P11.2), so Undo / Redo step gesture by gesture. Annotations are in memory only in this step:
 * leaving with drawings asks "Discard your annotations?" (saving is P11.5 / P11.6).
 */
package com.paperloom.pdf.feature.annotate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.annotation.PageGeometryRepository
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.domain.viewer.RememberedPasswordRepository
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Opens one document for annotating and turns finished gestures into annotations. */
@HiltViewModel
class AnnotateViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val viewer: ViewerRepository,
    private val geometries: PageGeometryRepository,
    private val passwords: RememberedPasswordRepository,
    private val secrets: ToolSecretStore
) : BaseViewModel<AnnotateUiState, AnnotateEvent, AnnotateEffect>(
    AnnotateUiState(document = PdfDocumentRef(savedStateHandle.toRoute<AnnotateRoute>().documentUri))
) {

    private val document: PdfDocumentRef = currentState.document

    /** The viewer's password handle from the route, read once on the first load. */
    private val passwordId: String? = savedStateHandle.toRoute<AnnotateRoute>().passwordId

    /** True between a successful `viewer.open` and `viewer.close`. */
    private var isOpen = false

    /** Page sizes from the successful `viewer.open`, or null before it. */
    private var openedSizes: List<PageSize>? = null

    private var loadJob: Job? = null

    init {
        load()
    }

    override fun onEvent(event: AnnotateEvent) {
        when (event) {
            is AnnotateEvent.ToolSelected -> onTool(event.tool)
            is AnnotateEvent.ColorSelected -> setState { copy(color = event.color) }
            is AnnotateEvent.ShapeSelected -> setState { copy(shape = event.shape) }
            is AnnotateEvent.WidthChanged -> setState { withWidth(event.widthPt) }
            is AnnotateEvent.StrokeFinished -> setState { withStroke(event) }
            is AnnotateEvent.ShapeFinished -> setState { withShape(event) }
            is AnnotateEvent.EraseFinished -> setState { withErased(event) }
            AnnotateEvent.Undo -> setState { copy(editor = editor.undo()) }
            AnnotateEvent.Redo -> setState { copy(editor = editor.redo()) }
            AnnotateEvent.Close -> onClose()
            AnnotateEvent.ConfirmDiscard -> {
                setState { copy(showDiscard = false) }
                sendEffect(AnnotateEffect.Close)
            }
            AnnotateEvent.DismissDiscard -> setState { copy(showDiscard = false) }
            is AnnotateEvent.ErrorAction -> onErrorAction(event.action)
        }
    }

    override fun onCleared() {
        // close() returns at once and releases the render session in the background; for a
        // protected file that also deletes its decrypted temp copy.
        if (isOpen) viewer.close(document)
        super.onCleared()
    }

    /** Leaves at once, or asks first when leaving would lose drawings. */
    private fun onClose() {
        if (currentState.hasChanges) setState { copy(showDiscard = true) } else sendEffect(AnnotateEffect.Close)
    }

    /** Text and Note arrive with P11.4: say so instead of switching to a tool that does nothing. */
    private fun onTool(tool: AnnotateTool) {
        if (tool.isBuilt) {
            setState { copy(tool = tool) }
        } else {
            sendEffect(AnnotateEffect.ShowMessage(UiText.Resource(R.string.annotate_tool_soon)))
        }
    }

    /** Retry reopens; Report shares the code; every other button (OK, choose another file…) leaves. */
    private fun onErrorAction(action: UiAction) {
        when (action) {
            UiAction.Retry -> load()
            UiAction.Report -> currentState.error?.let { sendEffect(AnnotateEffect.ShareReport(it.code)) }
            else -> sendEffect(AnnotateEffect.Close)
        }
    }

    /**
     * Opens the document for rendering (once), then reads the page geometry, and shows the pages
     * or what went wrong. Both reads use the same password.
     */
    private fun load() {
        loadJob?.cancel()
        setState { copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            val password = passwordId?.let(secrets::get) ?: passwords.get(document).getOrNull()
            val result = when (val sizes = pageSizes(password)) {
                is AppResult.Failure -> sizes
                is AppResult.Success -> combinePages(sizes.value, geometries.pageGeometries(document, password))
            }
            setState {
                when (result) {
                    is AppResult.Success -> copy(isLoading = false, pages = result.value, error = null)
                    is AppResult.Failure -> copy(isLoading = false, error = result.error.toUiMessage())
                }
            }
        }
    }

    /**
     * The rendered page sizes: opens the document for rendering the first time, and reuses that
     * open on Retry (for example after the geometry read failed), so opens and closes stay paired.
     *
     * @return the sizes, or the errors of `ViewerRepository.open` (E01, E02, E10, E20, E21, E22,
     *   E27, E03, E40).
     */
    private suspend fun pageSizes(password: String?): AppResult<List<PageSize>> {
        openedSizes?.let { return AppResult.Success(it) }
        return when (val opened = viewer.open(document, password)) {
            is AppResult.Failure -> opened
            is AppResult.Success -> {
                isOpen = true
                openedSizes = opened.value.pageSizes
                AppResult.Success(opened.value.pageSizes)
            }
        }
    }
}
