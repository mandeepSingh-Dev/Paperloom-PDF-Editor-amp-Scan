/**
 * Loads private document editor state and hands completed edits to Processing by opaque handle.
 */
package com.paperloom.pdf.feature.tools.pages.documentedit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pages.DocumentEditRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.DocumentEdits
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.pages.DocumentEditRoute
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile
import com.paperloom.pdf.feature.tools.pages.common.loadPagesToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Prepares edits without changing the selected PDF.
 *
 * @param savedStateHandle the typed route.
 * @param files reads file metadata.
 * @param pdf checks PDF access and page count.
 * @param repository loads editable PDF details or bookmarks.
 * @param drafts stores sensitive edits in process memory.
 */
@HiltViewModel
internal class DocumentEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository,
    private val repository: DocumentEditRepository,
    private val drafts: ToolSecretStore
) : BaseViewModel<DocumentEditState, DocumentEditEvent, DocumentEditEffect>(
    initialState(savedStateHandle.toRoute<DocumentEditRoute>())
) {
    init {
        load()
    }

    override fun onEvent(event: DocumentEditEvent) {
        when (event) {
            is DocumentEditEvent.Error -> {
                if (event.action == UiAction.Retry) load() else sendEffect(DocumentEditEffect.Back)
            }

            DocumentEditEvent.Save -> currentState.edit?.let(::start)
            DocumentEditEvent.Clear -> {
                setState { copy(clearConfirm = false) }
                start(DocumentEdits.Details(emptyMap(), clear = true))
            }

            is DocumentEditEvent.ConfirmClear -> setState { copy(clearConfirm = event.show) }
            is DocumentEditEvent.Focus -> setState { copy(activeBand = event.index.coerceIn(bands.indices)) }
            is DocumentEditEvent.Band -> updateBand(event.index, event.text)
            is DocumentEditEvent.Token -> {
                val index = currentState.activeBand
                updateBand(index, currentState.bands[index] + event.token)
            }

            is DocumentEditEvent.Field -> setState { copy(fields = fields + (event.key to event.text.take(MAX_FIELD))) }
            else -> setState { editBookmark(event) }
        }
    }

    /** Loads the required private snapshot only after the file has opened. */
    private fun load() {
        setState { copy(error = null, file = null) }
        val state = currentState
        viewModelScope.launch {
            val outcome = loadPagesToolFile(files, pdf, state.ref).flatMap { file -> loadEditor(state, file) }
            when (outcome) {
                is AppResult.Success -> setState { outcome.value }
                is AppResult.Failure -> setState { copy(error = outcome.error.toUiMessage()) }
            }
        }
    }

    /** Loads [state]'s snapshot for this [file] based on the requested editor. */
    private suspend fun loadEditor(state: DocumentEditState, file: PagesToolFile): AppResult<DocumentEditState> =
        when (state.tool.id) {
            ToolId.Metadata -> repository.details(state.ref).flatMap {
                AppResult.Success(state.copy(file = file, details = it, fields = it.fields))
            }

            ToolId.Bookmarks -> repository.bookmarks(state.ref).flatMap {
                val selected = it.firstOrNull()?.id
                AppResult.Success(state.copy(file = file, originalRows = it, rows = it, selectedId = selected))
            }

            else -> AppResult.Success(state.copy(file = file))
        }

    /** Changes one header/footer [index] to the bounded [text]. */
    private fun updateBand(index: Int, text: String) {
        setState {
            val next = bands.toMutableList()
            next[index] = text.take(MAX_BAND)
            copy(bands = next)
        }
    }

    /** Moves a validated [edit] to the worker without adding its text to persisted route data. */
    private fun start(edit: DocumentEdits) {
        val handle = drafts.put(DocumentEdits.encode(edit))
        sendEffect(DocumentEditEffect.Run(ToolOptions.DocumentEdit(handle)))
    }

    private companion object {
        const val MAX_BAND = 160
        const val MAX_FIELD = 4096
    }
}

/** Creates an empty editor from [route]. */
private fun initialState(route: DocumentEditRoute): DocumentEditState =
    DocumentEditState(
        tool = ToolRegistry.find(route.toolKey) ?: ToolRegistry[ToolId.HeaderFooter],
        ref = PdfDocumentRef(route.documentUri)
    )
