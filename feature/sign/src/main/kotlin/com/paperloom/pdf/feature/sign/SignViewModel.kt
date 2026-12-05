/**
 * ViewModel of Fill & Sign (`feature:sign`, P12.1 signature pad, canvas `Sign`).
 *
 * Holds the pad's strokes and ink, and talks to `core:domain`'s [SignatureRepository] (files and
 * index in `core:data`, all IO there): it lists saved signatures, saves the pad as a new one,
 * makes one the default and deletes one. Errors arrive as `AppError` and reach the snackbar as the
 * catalogue message's title (ADR-006). Nothing here logs signatures or file names (ADR-007).
 *
 * P12.2: with a document in the route ([SignRoute.documentUri]) the screen also places signatures
 * on its pages. Three helpers work through one [SignHost] (this ViewModel's state, effects and
 * scope): `SignDocumentLoader` opens the pages, `SignPlacementFlow` drops / moves / resizes the
 * signatures, `SignSaveFlow` writes them (through `SignSaver`). "Save & place" saves the pad and
 * then drops the new signature; back with placed signatures asks before discarding them.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.signature.SignatureRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.signature.SignatureDrawing
import com.paperloom.pdf.core.model.signature.StoredSignature
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Turns [SignEvent]s into [SignUiState] changes and repository calls.
 *
 * @param savedStateHandle holds the route (document URI and password handle, P12.2).
 * @param signatures saved signatures (PNG + strokes in app-private storage, P12.1).
 * @param documents opens and shows the document (P12.2).
 * @param writers writes the signed PDF (P12.2).
 */
@HiltViewModel
class SignViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val signatures: SignatureRepository,
    documents: SignDocumentRepositories,
    writers: SignWriteRepositories
) : BaseViewModel<SignUiState, SignEvent, SignEffect>(SignUiState(doc = documentState(savedStateHandle))) {

    /** This ViewModel as the P12.2 helpers see it. */
    private val host = object : SignHost {
        override val state: SignUiState get() = currentState
        override val scope: CoroutineScope get() = viewModelScope
        override fun update(reducer: SignUiState.() -> SignUiState) = setState(reducer)
        override fun effect(effect: SignEffect) = sendEffect(effect)
    }

    /** Opens the document's pages; null in the signatures-only mode. */
    private val loader: SignDocumentLoader? = currentState.doc?.let { doc ->
        SignDocumentLoader(documents, doc.document, savedStateHandle.toRoute<SignRoute>().passwordId, host)
    }

    /** Drops, moves and resizes placed signatures. */
    private val placements = SignPlacementFlow(documents.content, host)

    /** The save options sheet and the discard dialog; null in the signatures-only mode. */
    private val saveFlow: SignSaveFlow? = currentState.doc?.let { doc ->
        loader?.let { opened ->
            SignSaveFlow(SignSaver(writers, documents.viewer, doc.document) { opened.password }, host)
        }
    }

    init {
        signatures.observeSignatures()
            .onEach { list ->
                setState { copy(signatures = list, isLoading = false, selectedId = selectionAfter(list, selectedId)) }
            }
            .launchIn(viewModelScope)
        loader?.load()
    }

    override fun onEvent(event: SignEvent) {
        // Split so no single `when` grows past the complexity limit (P12.2 added two families).
        when (event) {
            is SignPlaceEvent -> placements.onEvent(event)
            is SignSaveEvent -> saveFlow?.onEvent(event)
            is SignEvent.PadMeasured, is SignEvent.StrokeFinished, is SignEvent.InkSelected,
            SignEvent.Clear, SignEvent.Save -> onPadEvent(event)
            is SignEvent.TileTapped, SignEvent.NewSignature, is SignEvent.DeleteRequested,
            SignEvent.DeleteConfirmed, SignEvent.DeleteDismissed -> onTileEvent(event)
            else -> onScreenEvent(event)
        }
    }

    override fun onCleared() {
        // Returns at once; the render session is released in the background (P12.2).
        loader?.close()
        super.onCleared()
    }

    /**
     * Screen and sheet events: close (P12.2: asks first with placed signatures), open / dismiss the
     * sheet, Manage, and the error view's buttons.
     */
    private fun onScreenEvent(event: SignEvent) {
        when (event) {
            SignEvent.Close ->
                if (currentState.doc?.hasUnsaved == true) {
                    setState { copy(doc = doc?.copy(showDiscard = true)) }
                } else {
                    sendEffect(SignEffect.Close)
                }
            is SignEvent.ErrorAction -> loader?.onErrorAction(event.action)
            SignEvent.OpenSheet -> setState { copy(showSheet = true) }
            SignEvent.DismissSheet -> setState { copy(showSheet = false, isManaging = false) }
            SignEvent.ToggleManage -> setState { copy(isManaging = !isManaging) }
            else -> Unit
        }
    }

    /** Pad events: size, strokes, ink, Clear and Save. */
    private fun onPadEvent(event: SignEvent) {
        when (event) {
            is SignEvent.PadMeasured -> setState { copy(padWidth = event.width, padHeight = event.height) }
            is SignEvent.StrokeFinished -> setState { copy(strokes = strokes + event.stroke) }
            is SignEvent.InkSelected ->
                setState { copy(inkIndex = event.index.coerceIn(0, PaperloomInks.signatureSwatches.lastIndex)) }
            SignEvent.Clear -> setState { copy(strokes = emptyList()) }
            SignEvent.Save -> save()
            else -> Unit
        }
    }

    /** Saved-tile events: select / default, Add, delete with its dialog. */
    private fun onTileEvent(event: SignEvent) {
        when (event) {
            is SignEvent.TileTapped -> tileTapped(event.id)
            SignEvent.NewSignature -> setState { copy(strokes = emptyList(), selectedId = null, isManaging = false) }
            is SignEvent.DeleteRequested -> setState { copy(pendingDeleteId = event.id) }
            SignEvent.DeleteConfirmed -> deleteConfirmed()
            SignEvent.DeleteDismissed -> setState { copy(pendingDeleteId = null) }
            else -> Unit
        }
    }

    /**
     * Saves the pad as a new signature in the chosen ink; on success the pad empties and it is
     * selected. P12.2: with a document open it is then placed on the page in view ("Save & place").
     */
    private fun save() {
        val state = currentState
        if (!state.hasInk || state.isSaving) return
        setState { copy(isSaving = true) }
        val ink = PaperloomInks.signatureSwatches[state.inkIndex].toArgb()
        val drawing = SignatureDrawing(state.padWidth, state.padHeight, ink, state.strokes)
        viewModelScope.launch {
            when (val result = signatures.save(drawing)) {
                is AppResult.Success -> {
                    setState { copy(isSaving = false, strokes = emptyList(), selectedId = result.value.id) }
                    showMessage(R.string.sign_saved)
                    placements.place(result.value)
                }
                is AppResult.Failure -> {
                    setState { copy(isSaving = false) }
                    showError(result.error)
                }
            }
        }
    }

    /** In Manage mode a tap makes [id] the default; otherwise it selects [id]. */
    private fun tileTapped(id: Long) {
        if (!currentState.isManaging) {
            setState { copy(selectedId = id) }
        } else {
            viewModelScope.launch {
                when (val result = signatures.setDefault(id)) {
                    is AppResult.Success -> showMessage(R.string.sign_default_set)
                    is AppResult.Failure -> showError(result.error)
                }
            }
        }
    }

    /** Deletes the signature the dialog asked about (files and index). */
    private fun deleteConfirmed() {
        val id = currentState.pendingDeleteId ?: return
        setState { copy(pendingDeleteId = null) }
        viewModelScope.launch {
            when (val result = signatures.delete(id)) {
                is AppResult.Success -> showMessage(R.string.sign_deleted)
                is AppResult.Failure -> showError(result.error)
            }
        }
    }

    /** Shows the string [resId] in a snackbar. */
    private fun showMessage(resId: Int) {
        sendEffect(SignEffect.ShowMessage(UiText.Resource(resId)))
    }

    /** Shows [error]'s catalogue title in a snackbar (ADR-006; never raw exception text). */
    private fun showError(error: AppError) {
        sendEffect(SignEffect.ShowMessage(error.toUiMessage().title))
    }
}

/**
 * The selection after the saved list changed: the current one while it still exists, else the
 * default signature, else none.
 */
private fun selectionAfter(list: List<StoredSignature>, current: Long?): Long? =
    current?.takeIf { id -> list.any { it.id == id } } ?: list.firstOrNull { it.isDefault }?.id

/** The document part of the state when the route names a document (P12.2), else null. */
private fun documentState(savedStateHandle: SavedStateHandle): SignDocumentState? =
    savedStateHandle.toRoute<SignRoute>().documentUri?.let { SignDocumentState(PdfDocumentRef(it)) }
