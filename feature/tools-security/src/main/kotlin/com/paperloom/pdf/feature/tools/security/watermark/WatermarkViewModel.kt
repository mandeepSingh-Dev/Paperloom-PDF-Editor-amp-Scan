/**
 * ViewModel of the Watermark screen (`feature:tools-security`, P12.4, session 12D).
 *
 * Reads the picked file's name and size (`FileRepository`) and opens it in `ViewerRepository` for the live preview
 * (each page's shown size, and a render session the preview's page images use); IO happens inside the repositories.
 * The session is closed in [onCleared]. Keeps the watermark choices in memory and hands the job to Processing with
 * `ToolOptions.Watermark` after re-checking the file's access. After process death the screen starts again from the
 * route's file with the defaults.
 */
package com.paperloom.pdf.feature.tools.security.watermark

import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.pdf.DocumentPages
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.model.tool.WatermarkLayout
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.WatermarkRoute
import com.paperloom.pdf.feature.tools.security.common.loadSecurityToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Holds the Watermark choices and starts the tool. */
@HiltViewModel
class WatermarkViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val viewer: ViewerRepository
) : BaseViewModel<WatermarkUiState, WatermarkEvent, WatermarkEffect>(initialState(savedStateHandle)) {

    /** The pages from the one successful `viewer.open`, reused on Retry so opens and closes stay paired. */
    private var openedPages: DocumentPages? = null

    init {
        load()
    }

    override fun onEvent(event: WatermarkEvent) {
        when (event) {
            is WatermarkTextEvent -> onTextEvent(event)
            is WatermarkLookEvent -> onLookEvent(event)
            is WatermarkEvent.SelectKind -> {
                setState { copy(kind = event.kind, validationError = null) }
                if (event.kind == WatermarkKind.Image && currentState.imageUri == null) {
                    sendEffect(WatermarkEffect.PickImage)
                }
            }
            WatermarkEvent.PickImage -> sendEffect(WatermarkEffect.PickImage)
            is WatermarkEvent.ImagePicked -> event.uri?.let { uri ->
                setState { copy(imageUri = uri, kind = WatermarkKind.Image, validationError = null) }
            }
            is WatermarkEvent.ErrorAction -> onErrorAction(event.action)
            is WatermarkEvent.Start -> start(event.presetText)
        }
    }

    /** The text chips and the "Your own text" dialog. */
    private fun onTextEvent(event: WatermarkTextEvent) {
        when (event) {
            is WatermarkTextEvent.SelectPreset -> setState { copy(preset = event.preset, validationError = null) }
            WatermarkTextEvent.OpenCustom -> setState { copy(customDraft = customText) }
            is WatermarkTextEvent.CustomDraftChange -> setState {
                copy(customDraft = event.text.replace('\n', ' ').take(WatermarkLayout.MAX_TEXT_LENGTH))
            }
            WatermarkTextEvent.ConfirmCustom -> setState {
                val words = customDraft.orEmpty().trim()
                // Blank words keep the current choice; anything else replaces the preset.
                if (words.isEmpty()) {
                    copy(customDraft = null)
                } else {
                    copy(customText = words, preset = null, customDraft = null)
                }
            }
            WatermarkTextEvent.DismissCustom -> setState { copy(customDraft = null) }
        }
    }

    /** Opacity, angle, position, tiling and layer. */
    private fun onLookEvent(event: WatermarkLookEvent) {
        when (event) {
            is WatermarkLookEvent.SetOpacity -> setState {
                copy(opacity = event.opacity.coerceIn(WatermarkLayout.MIN_OPACITY, WatermarkLayout.MAX_OPACITY))
            }
            is WatermarkLookEvent.SelectAngle -> setState { copy(angle = event.angle) }
            is WatermarkLookEvent.SelectPosition -> setState { copy(position = event.position) }
            is WatermarkLookEvent.SetTile -> setState { copy(tile = event.tile) }
            is WatermarkLookEvent.SetBehind -> setState { copy(behind = event.behind) }
        }
    }

    /** Name and size, then the pages for the preview; a failure becomes the screen's error. */
    private fun load() {
        setState { copy(file = null, pageSizes = emptyList(), loadError = null) }
        viewModelScope.launch {
            val ref = currentState.ref
            val loaded = loadSecurityToolFile(files, ref).flatMap { file ->
                openPages(ref).flatMap { pages -> AppResult.Success(file to pages) }
            }
            when (loaded) {
                is AppResult.Success -> setState {
                    copy(file = loaded.value.first, pageSizes = loaded.value.second.pageSizes)
                }

                is AppResult.Failure -> setState { copy(loadError = loaded.error.toUiMessage()) }
            }
        }
    }

    /** Opens [ref] for the preview once; later calls reuse the open session. */
    private suspend fun openPages(ref: PdfDocumentRef): AppResult<DocumentPages> {
        openedPages?.let { return AppResult.Success(it) }
        return viewer.open(ref).flatMap { pages ->
            openedPages = pages
            AppResult.Success(pages)
        }
    }

    /** Retry reads the file again; every other action (e.g. "Choose another file") goes back to the picker. */
    private fun onErrorAction(action: UiAction) {
        if (action == UiAction.Retry) load() else sendEffect(WatermarkEffect.Back)
    }

    /** Checks there is something to stamp and the file is still there, then hands over to Processing. */
    private fun start(presetText: String) {
        val state = currentState
        if (!state.canStart) return
        if (state.kind == WatermarkKind.Image && state.imageUri == null) {
            setState {
                copy(validationError = UiText.Resource(R.string.watermark_no_picture), shakeTrigger = shakeTrigger + 1)
            }
            return
        }
        setState { copy(isStarting = true) }
        viewModelScope.launch {
            when (val access = files.checkAccess(state.ref)) {
                is AppResult.Success -> {
                    setState { copy(isStarting = false, validationError = null) }
                    val options = currentState.options(presetText, PaperloomInks.watermark.toArgb())
                    sendEffect(WatermarkEffect.Start(state.ref, options))
                }

                is AppResult.Failure -> setState {
                    copy(
                        isStarting = false,
                        validationError = access.error.toUiMessage().title,
                        shakeTrigger = shakeTrigger + 1
                    )
                }
            }
        }
    }

    /** Releases the preview's render session. */
    override fun onCleared() {
        if (openedPages != null) viewer.close(currentState.ref)
        super.onCleared()
    }

    private companion object {
        /** First state from the route: the file, details still loading. */
        fun initialState(handle: SavedStateHandle): WatermarkUiState {
            val route = handle.toRoute<WatermarkRoute>()
            return WatermarkUiState(tool = ToolRegistry[ToolId.Watermark], ref = PdfDocumentRef(route.documentUri))
        }
    }
}
