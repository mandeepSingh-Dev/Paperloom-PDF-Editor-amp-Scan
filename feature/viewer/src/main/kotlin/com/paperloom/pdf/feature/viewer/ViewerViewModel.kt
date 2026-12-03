/**
 * ViewModel of the viewer (`feature:viewer`, P6.1).
 *
 * Opens the document through `ViewerRepository` (which keeps one render session open for the
 * page images and reads every page size), restores the remembered page and zoom
 * (`ReadingPositionRepository`), and records the open in `RecentFilesRepository` with the page
 * count, which is what makes Home's "Continue reading" and Recent cards work. All file and PDF
 * work runs on IO inside those repositories; this class only sequences and formats.
 *
 * The reading position is saved a moment after the page or zoom settles (so a fast scroll writes
 * once, not per page) and again right away when the screen pauses or closes.
 */
package com.paperloom.pdf.feature.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.library.ReadingPositionRepository
import com.paperloom.pdf.core.domain.library.RecentFilesRepository
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.library.ReadingPosition
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Opens one document, remembers where the user is in it and answers the viewer's taps. */
@HiltViewModel
class ViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val viewer: ViewerRepository,
    private val files: FileRepository,
    private val recents: RecentFilesRepository,
    private val positions: ReadingPositionRepository
) : BaseViewModel<ViewerUiState, ViewerEvent, ViewerEffect>(
    ViewerUiState(document = PdfDocumentRef(savedStateHandle.toRoute<ViewerRoute>().documentUri))
) {

    private val document: PdfDocumentRef = currentState.document

    /** True between a successful `viewer.open` and `viewer.close`. */
    private var isOpen = false

    /** Latest settled zoom, saved with the page. */
    private var zoom = 1f

    private var loadJob: Job? = null
    private var saveJob: Job? = null

    init {
        load()
    }

    override fun onEvent(event: ViewerEvent) {
        when (event) {
            is ViewerEvent.PageChanged -> {
                if (event.index == currentState.currentPage) return
                setState { copy(currentPage = event.index) }
                scheduleSave()
            }

            is ViewerEvent.ZoomChanged -> {
                zoom = event.zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
                scheduleSave()
            }

            ViewerEvent.ToggleBars -> setState { copy(barsVisible = !barsVisible) }

            ViewerEvent.Paused -> saveNow()

            ViewerEvent.Back -> {
                saveNow()
                sendEffect(ViewerEffect.Close)
            }

            // Search, thumbnails, outline, annotate, sign, reader mode and bookmarks come later.
            is ViewerEvent.ToolSelected -> sendEffect(ViewerEffect.ShowMessage(UiText.Resource(R.string.viewer_soon)))

            is ViewerEvent.ErrorAction -> onErrorAction(event.action)
        }
    }

    override fun onCleared() {
        // close() returns at once and releases the render session in the background.
        if (isOpen) viewer.close(document)
        super.onCleared()
    }

    private fun onErrorAction(action: UiAction) {
        when (action) {
            UiAction.Retry -> load()
            // Password entry is P6.3; until then the message says what is needed.
            UiAction.EnterPassword -> sendEffect(ViewerEffect.ShowMessage(UiText.Resource(R.string.viewer_soon)))
            // Choose another file, open again, OK…: back to the list the user came from.
            else -> sendEffect(ViewerEffect.Close)
        }
    }

    /** Opens the document, then restores the position and records the open. */
    private fun load() {
        loadJob?.cancel()
        setState { copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            val pages = when (val opened = viewer.open(document)) {
                is AppResult.Success -> opened.value
                is AppResult.Failure -> {
                    setState { copy(isLoading = false, error = opened.error.toUiMessage()) }
                    return@launch
                }
            }
            isOpen = true
            // Name and size only decorate the top bar; a failure here doesn't stop reading.
            val entry = files.describe(document).getOrNull()
            val saved = positions.get(document).getOrNull()
            val lastPage = pages.pageCount - 1
            val startPage = saved?.pageIndex?.coerceIn(0, lastPage) ?: 0
            zoom = saved?.zoom?.coerceIn(MIN_ZOOM, MAX_ZOOM) ?: 1f
            setState {
                copy(
                    title = entry?.displayName.orEmpty(),
                    subtitle = subtitle(pages.pageCount, entry),
                    pages = pages.pageSizes,
                    isLoading = false,
                    initialPage = startPage,
                    initialZoom = zoom,
                    currentPage = startPage
                )
            }
            // Recents need the name; without it (rare provider failure) the open isn't recorded.
            // A failed write only loses a shortcut on Home, so it isn't reported.
            entry?.let { recents.recordOpened(it, pages.pageCount) }
        }
    }

    /** Saves the position once the page or zoom has been still for [SAVE_DELAY_MILLIS]. */
    private fun scheduleSave() {
        if (!isOpen) return
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DELAY_MILLIS)
            positions.save(document, ReadingPosition(currentState.currentPage, zoom))
        }
    }

    /**
     * Saves the position immediately. The write runs non-cancellable: this is called when the
     * screen is closing, and `viewModelScope` is cancelled right after. `launch` on the main
     * dispatcher starts the block at once, so the write is under way before that happens.
     */
    private fun saveNow() {
        if (!isOpen) return
        saveJob?.cancel()
        val position = ReadingPosition(currentState.currentPage, zoom)
        viewModelScope.launch { withContext(NonCancellable) { positions.save(document, position) } }
    }

    /** "3 pages · 2.4 MB", or just "3 pages" when the size is unknown. */
    private fun subtitle(pageCount: Int, entry: FileEntry?): UiText {
        val pagesText = UiText.Plural(R.plurals.viewer_pages, pageCount, listOf(pageCount))
        val size = entry?.sizeBytes?.takeIf { it >= 0 } ?: return pagesText
        return UiText.Resource(R.string.viewer_subtitle, listOf(pagesText, UiText.FileSize(size)))
    }

    /** Zoom limits and save timing, shared with the screen's gesture code. */
    companion object {
        /** Fit width. */
        const val MIN_ZOOM = 1f

        /** Five times fit width: enough to read footnotes on a phone. */
        const val MAX_ZOOM = 5f

        /** Quiet time before the position is written while reading. */
        private const val SAVE_DELAY_MILLIS = 600L
    }
}
