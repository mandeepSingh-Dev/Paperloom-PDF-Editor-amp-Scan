/**
 * ViewModel of the Compress screen (`feature:tools-security`, P9.1).
 *
 * Reads the picked file's name, size and page count (IO inside the repositories), then asks
 * `CompressRepository` for size estimates in the background; the screen is usable before (and
 * without) them. Keeps the chosen level or upload limit and hands the job to Processing with
 * `ToolOptions.Compress` after re-checking the file's access. Choices live in memory: after
 * process death the screen starts again from the route's file.
 */
package com.paperloom.pdf.feature.tools.security.compress

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.tool.CompressRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.security.CompressRoute
import com.paperloom.pdf.feature.tools.security.common.loadSecurityToolFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Holds the Compress choices and starts the tool. */
@HiltViewModel
class CompressViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val pdf: PdfRepository,
    private val compress: CompressRepository
) : BaseViewModel<CompressUiState, CompressEvent, CompressEffect>(initialState(savedStateHandle)) {

    init {
        load()
    }

    override fun onEvent(event: CompressEvent) {
        when (event) {
            is CompressEvent.SelectLevel -> setState { copy(level = event.level, targetMb = 0) }
            is CompressEvent.SelectTarget -> setState {
                copy(targetMb = if (targetMb == event.megabytes) 0 else event.megabytes)
            }
            is CompressEvent.ErrorAction -> onErrorAction(event.action)
            CompressEvent.Start -> start()
        }
    }

    /**
     * Name, size and page count (a failure becomes the screen's error), then the estimates (a
     * failure there only hides the sizes: the tool still works).
     */
    private fun load() {
        setState { copy(file = null, loadError = null, estimate = null) }
        viewModelScope.launch {
            val ref = currentState.ref
            val loaded = loadSecurityToolFile(files, ref).flatMap { file ->
                pdf.inspect(ref).flatMap { info -> AppResult.Success(file to info.pageCount) }
            }
            when (loaded) {
                is AppResult.Success -> {
                    val (file, pages) = loaded.value
                    setState { copy(file = file, pageCount = pages, isEstimating = true) }
                    val estimate = (compress.estimate(ref) as? AppResult.Success)?.value
                    setState { copy(estimate = estimate, isEstimating = false) }
                }

                is AppResult.Failure -> setState { copy(loadError = loaded.error.toUiMessage()) }
            }
        }
    }

    /** Retry reads the file again; every other action (e.g. "Choose another file") goes back to the picker. */
    private fun onErrorAction(action: UiAction) {
        if (action == UiAction.Retry) load() else sendEffect(CompressEffect.Back)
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
                    sendEffect(CompressEffect.Start(state.ref, state.options))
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
        fun initialState(handle: SavedStateHandle): CompressUiState {
            val route = handle.toRoute<CompressRoute>()
            return CompressUiState(tool = ToolRegistry[ToolId.Compress], ref = PdfDocumentRef(route.documentUri))
        }
    }
}
