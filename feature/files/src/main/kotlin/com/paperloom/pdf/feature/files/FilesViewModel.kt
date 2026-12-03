/**
 * ViewModel of the Files tab (`feature:files`, P5.1).
 *
 * Combines the file layer's listing (P4.4), the favourites table and the saved list/grid layout
 * (P4.5) into one [FilesUiState]. All file work happens inside the repositories on IO; this class
 * only filters and formats.
 */
package com.paperloom.pdf.feature.files

import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.library.FavoritesRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.settings.LibraryLayout
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Loads, filters and formats the library. */
@HiltViewModel
class FilesViewModel @Inject constructor(
    private val files: FileRepository,
    favorites: FavoritesRepository,
    private val settings: SettingsRepository,
    private val time: TimeSource
) : BaseViewModel<FilesUiState, FilesEvent, FilesEffect>(FilesUiState()) {

    /** Last successful listing, unfiltered. */
    private var entries: List<FileEntry> = emptyList()
    private var favouriteRefs: Set<PdfDocumentRef> = emptySet()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            favorites.observeFavorites().collect { refs ->
                favouriteRefs = refs.toSet()
                publishItems()
            }
        }
        viewModelScope.launch {
            settings.settings.map { it.libraryLayout }.distinctUntilChanged().collect { layout ->
                setState { copy(layout = layout) }
            }
        }
        load(LoadKind.Initial)
    }

    override fun onEvent(event: FilesEvent) {
        when (event) {
            FilesEvent.Refresh -> load(LoadKind.Pull)

            // Coming back from system settings may have changed the access mode. Skipped while a
            // load runs, which also covers the first resume right after init.
            FilesEvent.Resumed -> if (loadJob?.isActive != true) load(LoadKind.Silent)

            is FilesEvent.SelectFilter -> selectFilter(event.filter)

            FilesEvent.ShowAll -> selectFilter(LibraryFilter.All)

            FilesEvent.ToggleLayout -> toggleLayout()

            // The viewer arrives in Phase 6; until then a tap explains that.
            is FilesEvent.OpenFile -> sendEffect(FilesEffect.ShowMessage(UiText.Resource(R.string.files_viewer_soon)))

            FilesEvent.AllowAllFilesAccess -> sendEffect(FilesEffect.RequestAllFilesAccess)

            FilesEvent.ChooseFiles -> sendEffect(FilesEffect.PickFiles)

            is FilesEvent.FilesChosen -> keepChosen(event.uris)

            is FilesEvent.ErrorAction -> onErrorAction(event.action)
        }
    }

    private fun selectFilter(filter: LibraryFilter) {
        setState { copy(filter = filter) }
        publishItems()
    }

    private fun toggleLayout() {
        val next = if (currentState.layout == LibraryLayout.LIST) LibraryLayout.GRID else LibraryLayout.LIST
        // Optimistic: the settings flow confirms it; a failed save only costs persistence.
        setState { copy(layout = next) }
        viewModelScope.launch { settings.update { it.copy(libraryLayout = next) } }
    }

    private fun onErrorAction(action: UiAction) {
        when (action) {
            UiAction.OpenAgain, UiAction.OpenSettings -> sendEffect(FilesEffect.RequestAllFilesAccess)
            else -> load(LoadKind.Initial)
        }
    }

    /** Keeps access to picked files so they stay in the library, then reloads. */
    private fun keepChosen(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            uris.forEach { files.keepAccess(PdfDocumentRef(it)) }
            load(LoadKind.Silent)
        }
    }

    private fun load(kind: LoadKind) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            setState {
                copy(
                    isLoading = kind == LoadKind.Initial && items.isEmpty(),
                    isRefreshing = kind == LoadKind.Pull,
                    error = if (kind == LoadKind.Initial) null else error
                )
            }
            val mode = files.accessMode()
            when (val result = files.listPdfs()) {
                is AppResult.Success -> {
                    entries = result.value
                    setState { copy(accessMode = mode, error = null) }
                    publishItems()
                }

                is AppResult.Failure -> {
                    if (entries.isEmpty()) {
                        setState { copy(accessMode = mode, error = result.error.toUiMessage()) }
                    } else {
                        // Keep showing the last good list; just say the refresh failed.
                        sendEffect(FilesEffect.ShowMessage(result.error.toUiMessage().title))
                    }
                }
            }
            setState { copy(isLoading = false, isRefreshing = false) }
        }
    }

    /** Re-applies the filter and formatting to [entries]. Cheap; runs on every input change. */
    private fun publishItems() {
        val filter = currentState.filter
        val now = time.nowMillis()
        val visible = entries.filter { filter.matches(it, it.ref in favouriteRefs) }
        val items = visible.map { entry ->
            FileItem(
                ref = entry.ref,
                name = entry.displayName,
                details = FileDetailsFormatter.details(entry, now),
                thumbnail = PdfThumbnailRequest(entry.ref)
            )
        }
        val totalBytes = visible.sumOf { it.sizeBytes.coerceAtLeast(0) }
        val summary = if (items.isEmpty()) {
            null
        } else {
            UiText.Plural(R.plurals.files_summary, items.size, listOf(items.size, UiText.FileSize(totalBytes)))
        }
        setState { copy(items = items, summary = summary) }
    }

    /** How a load shows itself. */
    private enum class LoadKind {
        /** Skeleton if nothing is shown yet; clears a previous error. */
        Initial,

        /** Pull-to-refresh indicator. */
        Pull,

        /** No indicator (resume, after picking files). */
        Silent
    }
}
