/**
 * Coordinates the Crop and Resize controls and asynchronous margin preview.
 */
package com.paperloom.pdf.feature.tools.pages.sizing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.annotation.PageGeometryRepository
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pages.CropBoundsRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.pages.PageSizingRoute
import com.paperloom.pdf.feature.tools.pages.common.loadPagesToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Loads the selected file and routes validated Crop or Resize options to Processing.
 *
 * @param savedStateHandle contains the typed configure route.
 * @param files reads file metadata.
 * @param pdf checks that the PDF opens.
 * @param geometry reads page geometry for the preview.
 * @param bounds detects crop margins off the UI thread.
 */
@HiltViewModel
internal class PageSizingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository,
    private val geometry: PageGeometryRepository,
    private val bounds: CropBoundsRepository
) : BaseViewModel<PageSizingState, SizingEvent, SizingEffect>(stateFor(savedStateHandle.toRoute<PageSizingRoute>())) {
    private var detection: Job? = null

    init {
        load()
    }

    override fun onEvent(event: SizingEvent) {
        when (event) {
            is SizingEvent.Page -> selectPage(event.index)
            is SizingEvent.Scope -> setState { copy(crop = crop.copy(scope = event.scope)) }
            is SizingEvent.Bounds -> manual(event.bounds)
            SizingEvent.Reset -> manual(CropRect.Full)
            SizingEvent.Detect -> detect(currentState.crop.current)
            is SizingEvent.Paper -> setState { copy(resize = resize.copy(paper = event.paper)) }
            is SizingEvent.Content -> setState { copy(resize = resize.copy(content = event.mode)) }
            is SizingEvent.Number -> changeNumber(event)
            is SizingEvent.Error -> if (event.action == UiAction.Retry) load() else sendEffect(SizingEffect.Back)
            SizingEvent.Start -> currentState.options?.let { sendEffect(SizingEffect.Run(it)) }
        }
    }

    /** Loads file details and preview geometry in repository order. */
    private fun load() {
        setState { copy(file = null, loadError = null) }
        val ref = currentState.ref
        viewModelScope.launch {
            val result = loadPagesToolFile(files, pdf, ref).flatMap { file ->
                geometry.pageGeometries(ref).flatMap { pages -> AppResult.Success(file to pages) }
            }
            when (result) {
                is AppResult.Success -> setState { copy(file = result.value.first, geometries = result.value.second) }
                is AppResult.Failure -> setState { copy(loadError = result.error.toUiMessage()) }
            }
        }
    }

    /** Changes the preview and runs detection again if auto is active. */
    private fun selectPage(index: Int) {
        if (index !in 0 until currentState.count || index == currentState.crop.current) return
        if (currentState.crop.auto) detect(index) else setState { copy(crop = crop.copy(current = index)) }
    }

    /** Stops in-flight auto detection and makes [rect] the manually applied crop. */
    private fun manual(rect: CropRect) {
        detection?.cancel()
        setState { copy(crop = crop.copy(rect = rect, auto = false, detecting = false), message = null) }
    }

    /** Looks up an automatic crop for [index], cancelling a previous page request. */
    private fun detect(index: Int) {
        if (index !in 0 until currentState.count) return
        detection?.cancel()
        setState { copy(crop = crop.copy(current = index, auto = true, detecting = true), message = null) }
        val ref = currentState.ref
        detection = viewModelScope.launch {
            when (val result = bounds.detect(ref, index)) {
                is AppResult.Success -> setState { copy(crop = crop.copy(rect = result.value, detecting = false)) }
                is AppResult.Failure -> setState {
                    copy(
                        crop = crop.copy(rect = CropRect.Full, auto = false, detecting = false),
                        message = result.error.toUiMessage().title
                    )
                }
            }
        }
    }

    /** Keeps each numeric draft small and lets the spec validate it before Start. */
    private fun changeNumber(event: SizingEvent.Number) {
        val text = event.value.take(MAX_NUMBER_LENGTH)
        setState {
            val next = when (event.field) {
                SizingField.Width -> resize.copy(width = text)
                SizingField.Height -> resize.copy(height = text)
                SizingField.Margin -> resize.copy(margin = text)
            }
            copy(resize = next)
        }
    }

    private companion object {
        const val MAX_NUMBER_LENGTH = 12
    }
}

/** Makes the initial state from the typed [route]. */
private fun stateFor(route: PageSizingRoute): PageSizingState {
    val tool = ToolRegistry.find(route.toolKey) ?: ToolRegistry[ToolId.Crop]
    return PageSizingState(tool, PdfDocumentRef(route.documentUri))
}
