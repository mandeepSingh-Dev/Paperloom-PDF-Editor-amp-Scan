/**
 * Page Numbers ViewModel in feature:tools-security. The viewer repository owns preview IO.
 */
package com.paperloom.pdf.feature.tools.security.pagenumbers

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.PageNumbering
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.security.PageNumbersRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Holds numbering choices and sends the validated options to Processing as a one-off effect.
 *
 * @param savedStateHandle the configure route containing the input URI.
 * @param files checks access immediately before Processing.
 * @param viewer opens and closes the page preview session.
 */
@HiltViewModel
internal class PageNumbersViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val viewer: ViewerRepository
) : BaseViewModel<PageNumbersUiState, PageNumbersEvent, ToolOptions.PageNumbers>(
    PageNumbersUiState(PdfDocumentRef(savedStateHandle.toRoute<PageNumbersRoute>().documentUri))
) {
    private var hasSession = false

    init {
        load()
    }

    /** Applies [event] to the options, retries the load, or checks access before starting. */
    override fun onEvent(event: PageNumbersEvent) {
        when (event) {
            is PageNumbersEvent.Format -> setState { copy(options = options.copy(format = event.value)) }
            is PageNumbersEvent.Position -> setState { copy(options = options.copy(position = event.value)) }
            is PageNumbersEvent.Step -> setState {
                val next = if (event.increase) options.start.inc() else options.start.dec()
                copy(options = options.copy(start = next.coerceIn(1, PageNumbering.MAX_START)))
            }
            is PageNumbersEvent.SkipCover -> setState { copy(options = options.copy(skipCover = event.enabled)) }
            PageNumbersEvent.Retry -> if (currentState.loadError != null) load()
            PageNumbersEvent.Start -> start()
        }
    }

    /** Opens the render session. Repository errors and empty documents go through the error catalogue. */
    private fun load() {
        setState { copy(loadError = null) }
        viewModelScope.launch {
            when (val result = viewer.open(currentState.ref)) {
                is AppResult.Success -> {
                    hasSession = true
                    if (result.value.pageSizes.isEmpty()) {
                        viewer.close(currentState.ref)
                        hasSession = false
                        setState { copy(loadError = AppError.ToolFailed().toUiMessage()) }
                    } else {
                        setState { copy(pages = result.value.pageSizes) }
                    }
                }
                is AppResult.Failure -> setState { copy(loadError = result.error.toUiMessage()) }
            }
        }
    }

    /** Checks access without exposing file details. The latest choices are used after the check. */
    private fun start() {
        if (!currentState.canStart) return
        setState { copy(isStarting = true, validationError = null) }
        viewModelScope.launch {
            when (val access = files.checkAccess(currentState.ref)) {
                is AppResult.Success -> {
                    sendEffect(currentState.options)
                    setState { copy(isStarting = false) }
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

    /** Releases the render session opened for the selected PDF. */
    override fun onCleared() {
        if (hasSession) viewer.close(currentState.ref)
        super.onCleared()
    }
}
