/**
 * ViewModel of the Split screen (`feature:tools-pages`, P8.3).
 *
 * Reads the picked file's name, size and page count (IO inside the repositories), keeps the mode,
 * the cuts of "By ranges", the "every N" and size settings and Separate PDFs / One ZIP, and hands
 * the job to Processing with `ToolOptions.Split`. The ranges it sends always cover the file and
 * fit its page count, so the processor's E43 can't happen from this screen. On Start the file's
 * access is checked again (it may have been moved since it was picked).
 *
 * Settings live in memory: after process death the screen starts again from the route's file.
 */
package com.paperloom.pdf.feature.tools.pages.split

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.pages.SplitRoute
import com.paperloom.pdf.feature.tools.pages.common.loadPagesToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Holds the split settings and starts the Split tool. */
@HiltViewModel
class SplitViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository
) : BaseViewModel<SplitUiState, SplitEvent, SplitEffect>(initialState(savedStateHandle)) {

    init {
        load()
    }

    override fun onEvent(event: SplitEvent) {
        when (event) {
            is SplitEvent.Choose -> setState { copy(choice = event.choice, validationError = null) }
            is SplitEvent.ToggleCut -> toggleCut(event.afterPage)
            SplitEvent.AddRange -> addRange()
            is SplitEvent.RemoveRange -> removeRange(event.index)
            is SplitEvent.SetEveryN -> setState { copy(everyN = event.pages.coerceIn(1, maxEveryN)) }
            is SplitEvent.SetSize -> setState {
                copy(sizeIndex = event.index.coerceIn(SplitUiState.SIZE_LIMITS_MB.indices))
            }
            is SplitEvent.SetZip -> setState { copy(asZip = event.asZip) }
            is SplitEvent.ErrorAction -> if (event.action == UiAction.Retry) load() else sendEffect(SplitEffect.Back)
            SplitEvent.Start -> start()
        }
    }

    /**
     * Name, size and page count; a failure becomes the screen's error. "By ranges" starts with one
     * cut in the middle, so the screen opens on two halves ready to split.
     */
    private fun load() {
        setState { copy(file = null, loadError = null) }
        viewModelScope.launch {
            when (val loaded = loadPagesToolFile(files, pdf, currentState.ref)) {
                is AppResult.Success -> {
                    val pages = loaded.value.pageCount
                    setState {
                        copy(file = loaded.value, cuts = if (pages > 1) listOf(pages / 2) else emptyList())
                    }
                }

                is AppResult.Failure -> setState { copy(loadError = loaded.error.toUiMessage()) }
            }
        }
    }

    /** Adds or removes the cut after [afterPage]; only between two pages, only in "By ranges". */
    private fun toggleCut(afterPage: Int) {
        val state = currentState
        if (state.choice != SplitChoice.Ranges || afterPage !in 1 until state.pageCount) return
        val cuts = if (afterPage in state.cuts) state.cuts - afterPage else (state.cuts + afterPage).sorted()
        setState { copy(cuts = cuts, validationError = null) }
    }

    /** Halves the longest part (the first of equals), so a new range always appears. */
    private fun addRange() {
        val longest = currentState.parts.filter { it.last > it.first }.maxByOrNull { it.last - it.first } ?: return
        // A cut after the middle page: 1..5 → 1..2 + 3..5; 1..2 → 1 + 2.
        val middle = longest.first + (longest.last - longest.first + 1) / 2 - 1
        toggleCut(middle)
    }

    /** Joins part [index] to the next part (the last one joins the one before it). */
    private fun removeRange(index: Int) {
        val parts = currentState.parts
        if (parts.size < 2 || index !in parts.indices) return
        val cut = if (index < parts.lastIndex) parts[index].last else parts[index - 1].last
        toggleCut(cut)
    }

    /** Re-checks access, then hands over to Processing. */
    private fun start() {
        if (!currentState.canStart) return
        setState { copy(isStarting = true) }
        viewModelScope.launch {
            val state = currentState
            when (val access = files.checkAccess(state.ref)) {
                is AppResult.Success -> {
                    setState { copy(isStarting = false, validationError = null) }
                    sendEffect(SplitEffect.Start(state.ref, state.options))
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
        /** First state from the route: the file, details still loading. */
        fun initialState(handle: SavedStateHandle): SplitUiState {
            val route = handle.toRoute<SplitRoute>()
            return SplitUiState(tool = ToolRegistry[ToolId.Split], ref = PdfDocumentRef(route.documentUri))
        }
    }
}
