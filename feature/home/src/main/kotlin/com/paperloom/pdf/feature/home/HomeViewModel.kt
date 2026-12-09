/**
 * ViewModel of the Home tab (`feature:home`, P5.4).
 *
 * Combines recents and the saved reading position (Room, P4.5) with the file layer's listing
 * (P4.4) into one [HomeUiState]. All file and database work happens inside the repositories on IO;
 * this class only picks, formats and sequences.
 *
 * - **Continue reading:** the most recently opened document, if the viewer saved a page for it
 *   (the viewer records opens and positions since P6.1). "Continue" and Recent rows open the
 *   viewer through the screen's `onOpenPdf` callback.
 * - **Recent:** the last [RECENT_ROWS] opened documents. While nothing has been opened yet, the
 *   newest PDFs on the phone fill the card, so Home isn't empty on first launch.
 * - Quick actions, popular tools and the Create sheet route built tools and Pro entries through
 *   the app. The PRO badge opens the paywall. Unreleased Free tools show coming-soon
 *   feedback. "Import from device" opens the system picker, keeps access and opens the viewer.
 */
package com.paperloom.pdf.feature.home

import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.library.ReadingPositionRepository
import com.paperloom.pdf.core.domain.library.RecentFilesRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.library.RecentFile
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.core.ui.text.FileDetailsText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Loads and formats what Home shows, and answers its taps. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val files: FileRepository,
    private val recents: RecentFilesRepository,
    private val positions: ReadingPositionRepository,
    private val time: TimeSource,
    private val settings: SettingsRepository
) : BaseViewModel<HomeUiState, HomeEvent, HomeEffect>(HomeUiState()) {

    /** Latest recents from Room, newest first. */
    private var recentFiles: List<RecentFile> = emptyList()

    /** Newest PDFs on the phone (fallback for the Recent card), newest first. */
    private var libraryFiles: List<FileEntry> = emptyList()

    /** Why the last listing failed, or null. Only shown when there is nothing else to show. */
    private var libraryError: UiMessage? = null

    private var libraryJob: Job? = null
    private var continueJob: Job? = null

    init {
        refreshGreeting()
        viewModelScope.launch {
            recents.observeRecent(RECENT_ROWS).collect { list ->
                recentFiles = list
                publishRecent()
                loadContinueReading()
            }
        }
        viewModelScope.launch {
            settings.settings.map { it.pinnedToolKeys }.distinctUntilChanged().collect { pinned ->
                val ids = pinned.mapNotNull { key -> ToolId.entries.firstOrNull { it.key == key } }
                    .filter { ToolRegistry[it].isAvailable }
                setState { copy(pinnedTools = ids) }
            }
        }
        loadLibrary()
    }

    override fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.Resumed -> {
                refreshGreeting()
                // The viewer may have saved a new page while Home was in the background.
                loadContinueReading()
                // Skipped while a load runs, which also covers the first resume right after init.
                if (libraryJob?.isActive != true) loadLibrary()
            }

            // The NavHost opens the viewer (P6.1), which starts at the remembered page.
            HomeEvent.ContinueReading -> currentState.continueReading?.let { sendEffect(HomeEffect.OpenViewer(it.ref)) }

            HomeEvent.PickReadingPdf -> sendEffect(HomeEffect.PickPdf)

            is HomeEvent.OpenFile -> sendEffect(HomeEffect.OpenViewer(event.ref))

            HomeEvent.SeeAllFiles -> sendEffect(HomeEffect.OpenFiles)

            HomeEvent.OpenCreate -> setState { copy(showCreateSheet = true) }

            HomeEvent.DismissCreate -> setState { copy(showCreateSheet = false) }

            is HomeEvent.CreateSelected -> {
                setState { copy(showCreateSheet = false) }
                val tool = event.option.toolId
                if (tool == null) sendEffect(HomeEffect.PickPdf) else openTool(tool)
            }

            is HomeEvent.Imported -> event.uri?.let(::openImported)

            // Built tools open (P10.2); the rest still say "later update".
            is HomeEvent.QuickActionSelected -> openTool(event.action.toolId)

            is HomeEvent.ToolSelected -> openTool(event.tool.toolId)
            is HomeEvent.OpenPinnedTool -> openTool(event.tool)

            HomeEvent.Upgrade -> sendEffect(HomeEffect.OpenPaywall)
            HomeEvent.Search -> sendEffect(HomeEffect.OpenSearch)

            is HomeEvent.ErrorAction -> onErrorAction(event.action)
        }
    }

    /** Routes built tools and Pro entries to the app; free tools in development keep their message. */
    private fun openTool(tool: ToolId) {
        val registered = ToolRegistry[tool]
        if (registered.isAvailable || registered.isPro) {
            sendEffect(HomeEffect.OpenTool(tool))
        } else {
            showMessage(R.string.home_soon)
        }
    }

    /**
     * "Import from device": keeps the picked PDF readable across restarts when the provider allows
     * it (a refused grant still opens it for now), then opens it in the viewer.
     */
    private fun openImported(uri: String) {
        val ref = PdfDocumentRef(uri)
        viewModelScope.launch {
            files.keepAccess(ref)
            sendEffect(HomeEffect.OpenViewer(ref))
        }
    }

    private fun onErrorAction(action: UiAction) {
        when (action) {
            // Access problems are solved on the Files tab, which has the access prompts (ADR-002).
            UiAction.OpenAgain, UiAction.OpenSettings -> sendEffect(HomeEffect.OpenFiles)
            else -> loadLibrary()
        }
    }

    /** Lists the phone's PDFs and keeps the newest few for the Recent card's fallback. */
    private fun loadLibrary() {
        libraryJob?.cancel()
        libraryJob = viewModelScope.launch {
            when (val result = files.listPdfs()) {
                is AppResult.Success -> {
                    libraryFiles = result.value.sortedByDescending { it.lastModifiedMillis }.take(RECENT_ROWS)
                    libraryError = null
                }

                is AppResult.Failure -> {
                    // Keep the last good list; the error only shows if there is nothing at all.
                    libraryError = result.error.toUiMessage()
                }
            }
            setState { copy(isLoading = false) }
            publishRecent()
        }
    }

    /** Reads the saved page of the most recently opened document for the hero card. */
    private fun loadContinueReading() {
        val top = recentFiles.firstOrNull()
        continueJob?.cancel()
        if (top == null) {
            setState { copy(continueReading = null) }
            return
        }
        continueJob = viewModelScope.launch {
            // A failed read falls back to the first-use card so the picker stays available.
            val position = when (val result = positions.get(top.ref)) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> null
            }
            val item = position?.let {
                ContinueItem(ref = top.ref, name = top.displayName, page = it.pageIndex + 1, pageCount = top.pageCount)
            }
            setState { copy(continueReading = item) }
        }
    }

    /** Rebuilds the Recent rows from recents, or from the library while there are no recents. */
    private fun publishRecent() {
        val now = time.nowMillis()
        val items = if (recentFiles.isNotEmpty()) {
            recentFiles.map { file ->
                RecentItem(
                    ref = file.ref,
                    name = file.displayName,
                    details = FileDetailsText.details(file.sizeBytes, file.lastOpenedMillis, now),
                    thumbnail = PdfThumbnailRequest(file.ref)
                )
            }
        } else {
            libraryFiles.map { entry ->
                RecentItem(
                    ref = entry.ref,
                    name = entry.displayName,
                    details = FileDetailsText.details(entry.sizeBytes, entry.lastModifiedMillis, now),
                    thumbnail = PdfThumbnailRequest(entry.ref)
                )
            }
        }
        setState { copy(recent = items, error = if (items.isEmpty()) libraryError else null) }
    }

    private fun refreshGreeting() {
        val hour = Instant.ofEpochMilli(time.nowMillis()).atZone(ZoneId.systemDefault()).hour
        setState { copy(greeting = Greeting.forHour(hour)) }
    }

    private fun showMessage(resId: Int) {
        sendEffect(HomeEffect.ShowMessage(UiText.Resource(resId)))
    }

    private companion object {
        /** Rows in the Recent card (canvas `Main` shows three). */
        const val RECENT_ROWS = 3
    }
}
