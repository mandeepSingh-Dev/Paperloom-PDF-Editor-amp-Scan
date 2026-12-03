/**
 * ViewModel of the Merge screen (`feature:tools-pages`, P8.1).
 *
 * Reads each picked file's name, size and page count (in parallel, all on IO inside the
 * repositories), keeps the merge order, per-file page selections and the three switches, and
 * hands the job to Processing with `ToolOptions.Merge`. Page ranges are checked with
 * `PageRangeParser` (E43 text under the field, shaking) before they're accepted, so the processor
 * only ever sees valid ones. On Start every file's access is checked again (it may have been moved
 * since it was picked); problems show inline with the catalogue title (ADR-006).
 *
 * Order, selections and switches live in memory: after process death the screen starts again
 * from the route's files (the picker's order).
 */
package com.paperloom.pdf.feature.tools.pages.merge

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.pagerange.PageRangeParser
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.errorOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.pages.MergeRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

/** Holds the merge list and starts the Merge tool. */
@HiltViewModel
class MergeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository
) : BaseViewModel<MergeUiState, MergeEvent, MergeEffect>(initialState(savedStateHandle)) {

    init {
        loadDetails()
    }

    override fun onEvent(event: MergeEvent) {
        when (event) {
            is MergeEvent.Move -> move(event.from, event.to)
            is MergeEvent.Remove -> setState {
                copy(items = items.filterNot { it.key == event.key }, validationError = null)
            }
            is MergeEvent.PickPages -> openEditor(event.key)
            is MergeEvent.PagesChanged -> setState { copy(editor = editor?.copy(text = event.text, error = null)) }
            MergeEvent.UseAllPages -> applyPages(text = "", selected = null)
            MergeEvent.ConfirmPages -> confirmPages()
            MergeEvent.DismissPages -> setState { copy(editor = null) }
            is MergeEvent.SetBookmarks -> setState { copy(bookmarkEachFile = event.on) }
            is MergeEvent.SetBlankPage -> setState { copy(blankPageBetween = event.on) }
            is MergeEvent.SetA4 -> setState { copy(makeA4 = event.on) }
            MergeEvent.AddFiles -> sendEffect(MergeEffect.AddFiles(currentState.items.map { it.ref }))
            MergeEvent.Start -> if (currentState.canStart) start()
        }
    }

    /**
     * Name, size and page count of every file, read in parallel. A file that can't be described
     * or opened (gone, needs a password, damaged) keeps its catalogue title as the row's error.
     */
    private fun loadDetails() {
        viewModelScope.launch {
            val loaded = currentState.items.map { item -> async { describe(item) } }.awaitAll()
            setState { copy(items = loaded, isLoading = false) }
        }
    }

    private suspend fun describe(item: MergeItem): MergeItem {
        val entry = files.describe(item.ref)
        val info = pdf.inspect(item.ref)
        val error = entry.errorOrNull() ?: info.errorOrNull()
        val pageCount = (info as? AppResult.Success)?.value?.pageCount
        return item.copy(
            name = (entry as? AppResult.Success)?.value?.displayName,
            sizeBytes = (entry as? AppResult.Success)?.value?.sizeBytes ?: -1,
            pageCount = pageCount,
            selectedPages = pageCount,
            error = error?.toUiMessage()?.title
        )
    }

    /** Moves one file; out-of-range positions (a stale drag) are ignored. */
    private fun move(from: Int, to: Int) {
        val items = currentState.items
        if (from !in items.indices || to !in items.indices || from == to) return
        setState { copy(items = items.toMutableList().apply { add(to, removeAt(from)) }) }
    }

    private fun openEditor(key: String) {
        val item = currentState.items.firstOrNull { it.key == key && it.canPickPages } ?: return
        val pageCount = item.pageCount ?: return
        setState { copy(editor = PageRangeEditor(key, item.name.orEmpty(), pageCount, item.pages)) }
    }

    /**
     * Checks the typed ranges. Valid text is kept as typed (trimmed), or cleared when it selects
     * every page; invalid text shows the E43 message and shakes.
     */
    private fun confirmPages() {
        val editor = currentState.editor ?: return
        if (editor.text.isBlank()) return applyPages(text = "", selected = null)
        when (val parsed = PageRangeParser.parse(editor.text, editor.pageCount)) {
            is AppResult.Success -> {
                val all = parsed.value.size == editor.pageCount
                applyPages(text = if (all) "" else editor.text.trim(), selected = parsed.value.size)
            }

            is AppResult.Failure -> setState {
                copy(
                    editor = editor.copy(
                        error = parsed.error.toUiMessage().body,
                        shakeTrigger = editor.shakeTrigger + 1
                    )
                )
            }
        }
    }

    /** Stores [text] on the edited file and closes the sheet; [selected] null = all pages. */
    private fun applyPages(text: String, selected: Int?) {
        val key = currentState.editor?.key ?: return
        setState {
            copy(
                editor = null,
                items = items.map { item ->
                    if (item.key == key) item.copy(pages = text, selectedPages = selected ?: item.pageCount) else item
                }
            )
        }
    }

    /** Refuses files that can't be opened, re-checks access to the rest, then hands over to Processing. */
    private fun start() {
        val unusable = currentState.items.firstNotNullOfOrNull { it.error }
        if (unusable != null) {
            setState { copy(validationError = unusable, shakeTrigger = shakeTrigger + 1) }
            return
        }
        setState { copy(isStarting = true) }
        viewModelScope.launch {
            val state = currentState
            val failure = state.items.firstNotNullOfOrNull { files.checkAccess(it.ref).errorOrNull() }
            if (failure == null) {
                setState { copy(isStarting = false, validationError = null) }
                sendEffect(MergeEffect.Start(state.items.map { it.ref }, state.options))
            } else {
                val message = failure.toUiMessage().title
                setState { copy(isStarting = false, validationError = message, shakeTrigger = shakeTrigger + 1) }
            }
        }
    }

    private companion object {
        /** First state from the route: the files in the picker's order, details still loading. */
        fun initialState(handle: SavedStateHandle): MergeUiState {
            val route = handle.toRoute<MergeRoute>()
            return MergeUiState(
                tool = ToolRegistry[ToolId.Merge],
                items = route.documentUris.distinct().map { MergeItem(PdfDocumentRef(it)) }
            )
        }
    }
}
