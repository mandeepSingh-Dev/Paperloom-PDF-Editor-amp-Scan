/**
 * ViewModel of the generic configure screen (`feature:tools`, P7.4).
 *
 * Reads name, size and page count of the picked files for the selected-file card, checks again
 * that they can still be opened when the user taps the button (the file may have been moved since
 * it was picked), and hands the job on. Problems show inline through `ToolScaffold`'s validation
 * line with the catalogue title (ADR-006), and shake on every failed try. All file and PDF work
 * runs on IO inside the repositories.
 */
package com.paperloom.pdf.feature.tools.configure

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.errorOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.ToolConfigureRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Loads the picked files' details and starts the tool. */
@HiltViewModel
class ToolConfigureViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository
) : BaseViewModel<ToolConfigureUiState, ToolConfigureEvent, ToolConfigureEffect>(initialState(savedStateHandle)) {

    init {
        loadDetails()
    }

    override fun onEvent(event: ToolConfigureEvent) {
        val state = currentState
        when (event) {
            ToolConfigureEvent.Start -> if (state.canStart && !state.isStarting) start()
            ToolConfigureEvent.ChangeFiles -> sendEffect(ToolConfigureEffect.ChangeFiles(state.tool.id, state.files))
        }
    }

    /**
     * Name (single file), total size and total pages. A file that can't be described shows its
     * catalogue message inline; a page count that can't be read (e.g. a protected file) just
     * leaves the pages out.
     */
    private fun loadDetails() {
        viewModelScope.launch {
            val refs = currentState.files
            val described = refs.map { files.describe(it) }
            val entries = described.mapNotNull { (it as? AppResult.Success)?.value }
            val pages = refs.map { (pdf.inspect(it) as? AppResult.Success)?.value?.pageCount }
            val error = described.firstNotNullOfOrNull { it.errorOrNull() }
            setState {
                copy(
                    isLoading = false,
                    singleName = entries.singleOrNull()?.takeIf { refs.size == 1 }?.displayName,
                    totalBytes = if (entries.size == refs.size) entries.sumOf { it.sizeBytes.coerceAtLeast(0) } else -1,
                    totalPages = if (pages.all { it != null }) pages.sumOf { it ?: 0 } else null,
                    validationError = error?.toUiMessage()?.title
                )
            }
        }
    }

    /** Re-checks access to every file, then hands the job to Processing (P7.5). */
    private fun start() {
        setState { copy(isStarting = true) }
        viewModelScope.launch {
            val state = currentState
            val failure = state.files.firstNotNullOfOrNull { files.checkAccess(it).errorOrNull() }
            if (failure == null) {
                setState { copy(isStarting = false, validationError = null) }
                sendEffect(ToolConfigureEffect.Start(state.tool.id, state.files))
            } else {
                val message = failure.toUiMessage().title
                setState { copy(isStarting = false, validationError = message, shakeTrigger = shakeTrigger + 1) }
            }
        }
    }

    private companion object {
        /** First state from the route; an unknown tool key falls back like the picker does. */
        fun initialState(handle: SavedStateHandle): ToolConfigureUiState {
            val route = handle.toRoute<ToolConfigureRoute>()
            val tool = ToolRegistry.find(route.toolKey) ?: ToolRegistry[ToolId.Organize]
            return ToolConfigureUiState(tool = tool, files = route.documentUris.map(::PdfDocumentRef))
        }
    }
}
