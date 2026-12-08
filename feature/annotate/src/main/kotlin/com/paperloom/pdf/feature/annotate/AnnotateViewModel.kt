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
 * (P11.2), so Undo / Redo step gesture by gesture. Annotations stay in memory until saved (P11.6);
 * leaving with drawings asks first (P11.6: Save, Discard or Keep editing).
 *
 * P11.4: selection and placement events are reduced by pure functions (`AnnotateSelection.kt`,
 * `AnnotatePlacement.kt`, `AnnotateTextEdits.kt`); the three that read the file or a picture
 * (character boxes for text markup, a picture's size) go through `AnnotateContentLoader`, whose
 * answer is applied when it arrives. A tap that places a picture opens the photo picker
 * ([AnnotateEffect.PickImage]).
 *
 * P11.6: the Save pill, the save options sheet and the discard dialog's "Save" go to
 * `AnnotateSaveFlow` (writing through `AnnotateSaver`); `AnnotateDrafts` auto-saves a draft every
 * 10 s and offers it back after a crash. Leaving deletes the draft first. Both work through one
 * [AnnotateHost] (this ViewModel's state, effects and scope).
 */
package com.paperloom.pdf.feature.annotate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.annotation.AnnotationListRepository
import com.paperloom.pdf.core.domain.annotation.PageGeometryRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Opens one document for annotating and turns finished gestures into annotations. */
@HiltViewModel
class AnnotateViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val viewer: ViewerRepository,
    private val geometries: PageGeometryRepository,
    private val passwords: RememberedPasswordRepository,
    private val secrets: ToolSecretStore,
    repositories: AnnotateRepositories,
    panelDependencies: AnnotationPanelDependencies
) : BaseViewModel<AnnotateUiState, AnnotateEvent, AnnotateEffect>(
    AnnotateUiState(document = PdfDocumentRef(savedStateHandle.toRoute<AnnotateRoute>().documentUri))
) {

    private val document: PdfDocumentRef = currentState.document

    /** The viewer's password handle from the route, read once on the first load. */
    private val route = savedStateHandle.toRoute<AnnotateRoute>()
    private val passwordId: String? = route.passwordId

    /** True between a successful `viewer.open` and `viewer.close`. */
    private var isOpen = false

    /** Page sizes from the successful `viewer.open`, or null before it. */
    private var openedSizes: List<PageSize>? = null

    private var loadJob: Job? = null

    /** Character boxes and picture sizes for P11.4 objects (holds the password once known). */
    private val loader = AnnotateContentLoader(repositories.content, document, viewModelScope)

    /** This ViewModel as the save flow and the draft keeper see it (P11.6). */
    private val host = object : AnnotateHost {
        override val state: AnnotateUiState get() = currentState
        override val scope: CoroutineScope get() = viewModelScope
        override fun update(reducer: AnnotateUiState.() -> AnnotateUiState) = setState(reducer)
        override fun effect(effect: AnnotateEffect) = sendEffect(effect)
    }

    /** Writes the annotations (holds the password and the session tag once known). */
    private val saver = AnnotateSaver(repositories, viewer, document)

    /** Auto-saves the draft and offers it back after a crash (P11.6). */
    private val drafts = AnnotateDrafts(saver, host)

    /** The Save pill, the save options sheet and the restore dialog (P11.6). */
    private val saveFlow = AnnotateSaveFlow(saver, drafts, host, repositories.saveReporter)

    private val panelController = AnnotationPanelController(
        panelDependencies.annotationList, panelDependencies.settings, host, document,
        { loader.password }, { saver.sessionTag }
    )

    private val time = panelDependencies.time

    init {
        load()
        drafts.start()
        panelController.start()
    }

    override fun onEvent(event: AnnotateEvent) {
        when (event) {
            is AnnotateEvent.ToolSelected -> onTool(event.tool)
            is AnnotateEvent.ColorSelected -> {
                setState { withColorChoice(event.color) }
                panelController.rememberColour(currentState.colorArgb)
            }
            is AnnotatePanelEvent -> panelController.onEvent(event)
            is AnnotateEvent.ShapeSelected -> setState { copy(shape = event.shape) }
            is AnnotateEvent.WidthChanged -> setState { withWidth(event.widthPt) }
            is AnnotateEvent.StrokeFinished -> setState { withStroke(event) }
            is AnnotateEvent.ShapeFinished -> setState { withShape(event) }
            is AnnotateEvent.EraseFinished -> setState { withErased(event) }
            AnnotateEvent.Undo, AnnotateEvent.Redo ->
                setState { copy(editor = if (event == AnnotateEvent.Undo) editor.undo() else editor.redo()) }
            AnnotateEvent.Close -> onClose()
            AnnotateEvent.ConfirmDiscard, AnnotateEvent.DismissDiscard ->
                onDiscardChoice(discard = event == AnnotateEvent.ConfirmDiscard)
            is AnnotateEvent.ErrorAction -> onErrorAction(event.action)
            is AnnotateObjectEvent -> onObjectEvent(event)
            is AnnotateSaveEvent -> saveFlow.onEvent(event)
        }
    }

    override fun onCleared() {
        // close() returns at once and releases the render session in the background; for a
        // protected file that also deletes its decrypted temp copy.
        if (isOpen) viewer.close(document)
        super.onCleared()
    }

    /** Closes the discard dialog; "Discard" also leaves (deleting the draft first, P11.6). */
    private fun onDiscardChoice(discard: Boolean) {
        setState { copy(showDiscard = false) }
        if (discard) drafts.leave()
    }

    /** Leaves at once (deleting the draft first, P11.6), or asks first when leaving would lose drawings. */
    private fun onClose() {
        if (currentState.hasChanges) setState { copy(showDiscard = true) } else drafts.leave()
    }

    /** Switches tools (dropping the selection off Hand); a tool not built yet would say so. */
    private fun onTool(tool: AnnotateTool) {
        if (tool.isBuilt) {
            setState { withTool(tool) }
        } else {
            sendEffect(AnnotateEffect.ShowMessage(UiText.Resource(R.string.annotate_tool_soon)))
        }
    }

    /**
     * P11.4 events. Selection edits are pure. Of the placement events, the three that read the
     * file or a picture run on the ViewModel's scope and apply their answer when it arrives; the
     * rest are pure. A tap that asked for a picture opens the photo picker; the picker's answer
     * always clears the request.
     */
    private fun onObjectEvent(event: AnnotateObjectEvent) {
        when (event) {
            is AnnotateSelectEvent -> setState { withSelectEvent(event) }
            is AnnotatePlaceEvent.TextLayoutNeeded -> {
                val geometry = currentState.pages.getOrNull(event.pageIndex)?.geometry
                if (geometry != null && event.pageIndex !in currentState.textLayouts) {
                    viewModelScope.launch { loader.textLayout(event.pageIndex, geometry)?.let(::applyOutcome) }
                }
            }
            is AnnotatePlaceEvent.MarkupFinished -> currentState.pages.getOrNull(event.pageIndex)?.let { page ->
                viewModelScope.launch { applyOutcome(loader.markup(event, page.geometry)) }
            }
            is AnnotatePlaceEvent.ImagePicked -> {
                val placement = currentState.imagePlacement
                val uri = event.uri
                setState { copy(imagePlacement = null) }
                if (uri != null && placement != null) {
                    viewModelScope.launch { applyOutcome(loader.image(placement, uri)) }
                }
            }
            is AnnotatePlaceEvent -> {
                val caption = if (event is AnnotatePlaceEvent.PageTapped) {
                    currentState.panels.stamp?.placedLabel(time.nowMillis())
                } else null
                setState { withPlaceEvent(event, caption) }
                if (event is AnnotatePlaceEvent.PageTapped && currentState.imagePlacement != null) {
                    sendEffect(AnnotateEffect.PickImage)
                }
            }
        }
    }

    /** Applies a finished read: its state change, or its message in a snackbar. */
    private fun applyOutcome(outcome: ObjectOutcome) {
        when (outcome) {
            is ObjectOutcome.Apply -> setState(outcome.change)
            is ObjectOutcome.Message -> sendEffect(AnnotateEffect.ShowMessage(outcome.text))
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
            loader.password = password
            saver.password = password
            val result = when (val sizes = pageSizes(password)) {
                is AppResult.Failure -> sizes
                is AppResult.Success -> combinePages(sizes.value, geometries.pageGeometries(document, password))
            }
            setState {
                when (result) {
                    is AppResult.Success -> copy(
                        isLoading = false,
                        pages = result.value,
                        error = null,
                        initialPage = route.highlightPage.coerceIn(0, result.value.lastIndex.coerceAtLeast(0))
                    )
                    is AppResult.Failure -> copy(isLoading = false, error = result.error.toUiMessage())
                }
            }
            // P11.6: once the pages are open, offer a draft a crash left behind.
            if (result is AppResult.Success) {
                drafts.offerRestore { setState { withViewerHighlight(route) } }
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

/**
 * Dependencies for Annotate inventory and dynamic presets.
 * @property annotationList reads embedded annotations.
 * @property settings persists local annotation choices.
 * @property time supplies the date for dynamic stamps.
 */
class AnnotationPanelDependencies @Inject constructor(
    val annotationList: AnnotationListRepository,
    val settings: SettingsRepository,
    val time: TimeSource
)
