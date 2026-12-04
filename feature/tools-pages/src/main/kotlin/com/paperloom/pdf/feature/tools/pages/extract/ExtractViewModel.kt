/**
 * ViewModel of the Extract pages screen (`feature:tools-pages`, P8.4).
 *
 * Reads the picked file's name, size and page count (IO inside the repositories), keeps the page
 * selection and the range field in step, and hands the job to Processing with
 * `ToolOptions.Extract`. Typed ranges are checked with `PageRangeParser`: valid text re-selects the
 * grid at once; invalid text keeps the last valid selection and shows the E43 message (shaking)
 * on Done or Start, so the processor only ever sees valid ranges. On Start the file's access is
 * checked again (it may have been moved since it was picked).
 *
 * The selection lives in memory: after process death the screen starts again from the route's
 * file with nothing selected.
 */
package com.paperloom.pdf.feature.tools.pages.extract

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.pagerange.PageRangeFormatter
import com.paperloom.pdf.core.common.pagerange.PageRangeParser
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.errorOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.pages.ExtractRoute
import com.paperloom.pdf.feature.tools.pages.common.loadPagesToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Holds the page selection and starts the Extract pages tool. */
@HiltViewModel
class ExtractViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository
) : BaseViewModel<ExtractUiState, ExtractEvent, ExtractEffect>(initialState(savedStateHandle)) {

    init {
        load()
    }

    override fun onEvent(event: ExtractEvent) {
        when (event) {
            is ExtractEvent.TogglePage -> toggle(event.page)
            is ExtractEvent.Quick -> select(ExtractUiState.pagesFor(event.selection, currentState.pageCount))
            is ExtractEvent.RangeChanged -> rangeChanged(event.text)
            ExtractEvent.RangeDone -> rangeDone()
            is ExtractEvent.SetOnePerPage -> setState { copy(onePerPage = event.onePerPage) }
            is ExtractEvent.ErrorAction -> onErrorAction(event.action)
            ExtractEvent.Start -> start()
        }
    }

    /** Name, size and page count; a failure becomes the screen's error (catalogue message). */
    private fun load() {
        setState { copy(file = null, loadError = null) }
        viewModelScope.launch {
            when (val loaded = loadPagesToolFile(files, pdf, currentState.ref)) {
                is AppResult.Success -> setState { copy(file = loaded.value) }
                is AppResult.Failure -> setState { copy(loadError = loaded.error.toUiMessage()) }
            }
        }
    }

    /** Retry reads the file again; every other action (e.g. "Choose another file") goes back to the picker. */
    private fun onErrorAction(action: UiAction) {
        if (action == UiAction.Retry) load() else sendEffect(ExtractEffect.Back)
    }

    private fun toggle(page: Int) {
        if (page !in 1..currentState.pageCount) return
        val selected = currentState.selected
        select(if (page in selected) selected - page else selected + page)
    }

    /** A grid change: the field is rewritten from the selection, so it's valid again. */
    private fun select(pages: Set<Int>) {
        setState {
            copy(
                selected = pages,
                rangeText = PageRangeFormatter.format(pages, PageRangeFormatter.DISPLAY_DASH, DISPLAY_SEPARATOR),
                rangeError = null,
                rangeTextValid = true,
                validationError = null
            )
        }
    }

    /**
     * Typing: valid ranges re-select the grid at once, blank text clears it, anything else waits
     * for Done / Start to show its error (no red text while the user is still typing "1-").
     */
    private fun rangeChanged(text: String) {
        val pageCount = currentState.pageCount
        if (text.isBlank()) {
            setState { copy(rangeText = text, selected = emptySet(), rangeError = null, rangeTextValid = true) }
            return
        }
        when (val parsed = PageRangeParser.parse(text, pageCount)) {
            is AppResult.Success -> setState {
                copy(rangeText = text, selected = parsed.value.toSet(), rangeError = null, rangeTextValid = true)
            }

            is AppResult.Failure -> setState { copy(rangeText = text, rangeError = null, rangeTextValid = false) }
        }
    }

    /** Done: shows the error for invalid text, or tidies valid text ("1,2,3" → "1–3"). */
    private fun rangeDone() {
        if (showRangeErrorIfInvalid()) return
        select(currentState.selected)
    }

    /** @return true (and the field shakes with the E43 message) if the typed text isn't valid. */
    private fun showRangeErrorIfInvalid(): Boolean {
        val state = currentState
        if (state.rangeTextValid) return false
        val error = PageRangeParser.parse(state.rangeText, state.pageCount).errorOrNull() ?: return false
        setState { copy(rangeError = error.toUiMessage().body, shakeTrigger = shakeTrigger + 1) }
        return true
    }

    /** Refuses invalid text, re-checks access, then hands over to Processing. */
    private fun start() {
        if (!currentState.canStart || showRangeErrorIfInvalid()) return
        setState { copy(isStarting = true) }
        viewModelScope.launch {
            val state = currentState
            when (val access = files.checkAccess(state.ref)) {
                is AppResult.Success -> {
                    setState { copy(isStarting = false, validationError = null) }
                    sendEffect(ExtractEffect.Start(state.ref, state.options))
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

    private companion object {
        /** Items in the field are separated like the canvas: "1–3, 7". */
        const val DISPLAY_SEPARATOR = ", "

        /** First state from the route: the file, details still loading. */
        fun initialState(handle: SavedStateHandle): ExtractUiState {
            val route = handle.toRoute<ExtractRoute>()
            return ExtractUiState(tool = ToolRegistry[ToolId.ExtractPages], ref = PdfDocumentRef(route.documentUri))
        }
    }
}
