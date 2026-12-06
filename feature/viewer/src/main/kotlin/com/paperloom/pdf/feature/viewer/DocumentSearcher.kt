/**
 * Search mode of the viewer (`feature:viewer`, P6.5, canvas `ViewerSearch`).
 *
 * Kept out of `ViewerViewModel` (which stays within Detekt's function limit) and owns
 * [SearchUiState]: it runs `DocumentSearchRepository.search` as the user types (after a short
 * pause), restarts it when a chip changes, moves the current match and turns failures into
 * catalogue messages. The ViewModel mirrors [state] into `ViewerUiState.search` and scrolls to
 * the current match when [SearchUiState.navigation] changes. All PDF work runs on IO inside the
 * repository; the typed words are never logged (ADR-007).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.viewer.DocumentSearchRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.SearchProgress
import com.paperloom.pdf.core.ui.error.toUiMessage
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Runs searches for one viewer. Use from the main thread only. */
class DocumentSearcher @Inject constructor(
    /** Shared PDF text source for search and selection in this viewer. */
    internal val repository: DocumentSearchRepository
) {

    private val mutableState = MutableStateFlow<SearchUiState?>(null)

    /** Search mode's state; null while search mode is closed. */
    val state: StateFlow<SearchUiState?> = mutableState.asStateFlow()

    private var scope: CoroutineScope? = null
    private var document: PdfDocumentRef? = null
    private var password: String? = null
    private var onMessage: (UiText) -> Unit = {}
    private var job: Job? = null

    /**
     * Connects this searcher to its viewer. Call once, from the ViewModel's `init`.
     *
     * @param scope the ViewModel's scope; searches stop with it.
     * @param document the open PDF.
     * @param onMessage shows a snackbar (used for "Run OCR", which comes in Phase 15).
     */
    fun attach(scope: CoroutineScope, document: PdfDocumentRef, onMessage: (UiText) -> Unit) {
        this.scope = scope
        this.document = document
        this.onMessage = onMessage
    }

    /**
     * Opens search mode (kept as it was if already open).
     *
     * @param password the password that opened the document, or null; kept only in memory.
     */
    fun open(password: String?) {
        this.password = password
        if (mutableState.value == null) mutableState.value = SearchUiState()
    }

    /** Handles one search-mode action. Ignored while search mode is closed. */
    fun onEvent(event: ViewerEvent.Search) {
        val current = mutableState.value ?: return
        when (event) {
            is ViewerEvent.Search.QueryChanged -> restart(current.copy(query = current.query.copy(text = event.text)))
            ViewerEvent.Search.MatchCaseToggled ->
                restart(current.copy(query = current.query.copy(matchCase = !current.query.matchCase)), pause = false)
            ViewerEvent.Search.WholeWordToggled ->
                restart(current.copy(query = current.query.copy(wholeWord = !current.query.wholeWord)), pause = false)
            ViewerEvent.Search.Next -> moveBy(1)
            ViewerEvent.Search.Previous -> moveBy(-1)
            is ViewerEvent.Search.ResultTapped -> mutableState.update {
                // Hide the list so the page with the match can be seen.
                it?.copy(currentIndex = event.index, resultsVisible = false, navigation = it.navigation + 1)
            }
            ViewerEvent.Search.ResultsToggled -> mutableState.update { it?.copy(resultsVisible = !it.resultsVisible) }
            ViewerEvent.Search.Retry -> restart(current, pause = false)
            ViewerEvent.Search.RunOcr -> onMessage(UiText.Resource(R.string.viewer_soon))
            ViewerEvent.Search.Close -> {
                job?.cancel()
                mutableState.value = null
            }
        }
    }

    /** Drops the document's kept page text; call when the viewer closes. */
    fun release() {
        job?.cancel()
        document?.let(repository::release)
    }

    /**
     * Shows [next] (with its new query) and searches again from scratch.
     *
     * @param pause wait [TYPING_PAUSE_MILLIS] first, so typing a word runs one search, not one per
     *   letter. Chips and Retry search at once.
     */
    private fun restart(next: SearchUiState, pause: Boolean = true) {
        job?.cancel()
        val reset = next.copy(
            matches = emptyList(),
            currentIndex = -1,
            isSearching = next.hasQuery,
            limitReached = false,
            noText = false,
            error = null,
            resultsVisible = true
        )
        mutableState.value = reset
        val scope = scope
        val document = document
        if (scope == null || document == null || !reset.hasQuery) return
        job = scope.launch {
            if (pause) delay(TYPING_PAUSE_MILLIS)
            repository.search(document, reset.query, password).collect(::onResult)
        }
    }

    /** Folds one progress value (or the failure) into the state. */
    private fun onResult(result: AppResult<SearchProgress>) {
        mutableState.update { state ->
            state ?: return@update null
            when (result) {
                is AppResult.Failure -> state.copy(isSearching = false, error = result.error.toUiMessage())
                is AppResult.Success -> {
                    val progress = result.value
                    // The first match becomes current as soon as it is found, and is scrolled to.
                    val first = state.currentIndex < 0 && progress.matches.isNotEmpty()
                    val noText = progress.done && progress.pagesWithText == 0
                    state.copy(
                        matches = progress.matches,
                        currentIndex = if (first) 0 else state.currentIndex,
                        navigation = if (first) state.navigation + 1 else state.navigation,
                        isSearching = !progress.done,
                        limitReached = progress.limitReached,
                        noText = noText,
                        // A scanned PDF: the E26 message ("Run OCR to make its text searchable").
                        error = if (noText) AppError.NoText().toUiMessage() else null
                    )
                }
            }
        }
    }

    /** Moves the current match by [step], wrapping around at either end. */
    private fun moveBy(step: Int) {
        mutableState.update { state ->
            val count = state?.matches?.size ?: 0
            if (state == null || count == 0) return@update state
            val next = (state.currentIndex + step + count) % count
            state.copy(currentIndex = next, navigation = state.navigation + 1)
        }
    }

    private companion object {
        /** Quiet time after the last keystroke before searching. */
        const val TYPING_PAUSE_MILLIS = 300L
    }
}
