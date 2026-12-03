/**
 * ViewModel of the file picker (`feature:tools`, P7.3; canvas `FilePicker`).
 *
 * The picker is driven by the tool's rules (`Tool` from `ToolRegistry`, P7.1):
 * - **Single select** (`maxFiles == 1`): tapping a file picks it and leaves at once.
 * - **Multi select**: taps add/remove files; badges show the order (1, 2, 3…); "Next · N selected"
 *   works once `minFiles` are picked; more than `maxFiles` is refused with a snackbar.
 * - **File rules** (`AcceptedFiles`): for Unlock / Protect the listed files are checked in the
 *   background ([FileEligibility]) and greyed out with the reason ("Not password-protected").
 *
 * Tabs: Recent (Room recents), All PDFs (`FileRepository.listPdfs`, newest first) and Browse
 * (folders from the same listing, plus the system picker for Drive, other apps and anything the
 * app can't list). All file and PDF work happens inside the repositories on IO; this class only
 * picks, formats and sequences.
 */
package com.paperloom.pdf.feature.tools.picker

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.library.RecentFilesRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R
import com.paperloom.pdf.feature.tools.ToolPickerRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Lists files for one tool and turns taps into a picked list. */
@HiltViewModel
class FilePickerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val recents: RecentFilesRepository,
    private val eligibility: FileEligibility,
    private val time: TimeSource
) : BaseViewModel<FilePickerUiState, FilePickerEvent, FilePickerEffect>(initialState(savedStateHandle)) {

    private val tool = currentState.tool

    private var recentFiles: List<PickerFile> = emptyList()
    private var libraryFiles: List<PickerFile> = emptyList()

    /** Files added through the system picker this time, newest first. */
    private var pickedFiles: List<PickerFile> = emptyList()

    private var libraryJob: Job? = null
    private var checkJob: Job? = null

    init {
        viewModelScope.launch {
            recents.observeRecent(RECENT_LIMIT).collect { list ->
                recentFiles = list.map { it.toPickerFile() }
                publish()
                scheduleChecks()
            }
        }
        loadLibrary()
    }

    override fun onEvent(event: FilePickerEvent) {
        when (event) {
            is FilePickerEvent.TabSelected -> showList { copy(tab = event.tab, openFolder = null) }
            is FilePickerEvent.FolderOpened -> showList { copy(openFolder = event.folder) }
            FilePickerEvent.FolderClosed -> showList { copy(openFolder = null) }
            is FilePickerEvent.RowTapped -> viewModelScope.launch { pickOrToggle(event.ref) }
            FilePickerEvent.BrowseStorage -> sendEffect(FilePickerEffect.LaunchStoragePicker(tool.isMultiSelect))
            is FilePickerEvent.StorageFilesPicked -> onStorageFilesPicked(event.uris)
            FilePickerEvent.Next -> if (currentState.canContinue) {
                sendEffect(FilePickerEffect.FilesPicked(tool.id, currentState.selection))
            }
            // Every listing error offers Retry (or "Open again"/settings, which a relist also covers).
            is FilePickerEvent.ErrorAction -> loadLibrary()
        }
    }

    /** Lists the phone's PDFs (All PDFs and Browse). Keeps the last good list on failure. */
    private fun loadLibrary() {
        libraryJob?.cancel()
        setState { copy(isLoading = true) }
        libraryJob = viewModelScope.launch {
            when (val result = files.listPdfs()) {
                is AppResult.Success -> {
                    libraryFiles = result.value.sortedByDescending { it.lastModifiedMillis }.map { it.toPickerFile() }
                    setState { copy(error = null) }
                }

                is AppResult.Failure -> setState { copy(error = result.error.toUiMessage()) }
            }
            setState { copy(isLoading = false) }
            publish()
            scheduleChecks()
        }
    }

    /**
     * A tap (or a file from the system picker): checks the file when the tool has rules, then
     * leaves with it (single select) or toggles it (multi select).
     */
    private suspend fun pickOrToggle(ref: PdfDocumentRef) {
        val state = if (tool.checksFiles) eligibility.check(ref) else null
        val rejection = tool.rejectionFor(state)
        when {
            rejection != null -> {
                publish()
                showMessage(UiText.Resource(rejection.labelRes))
            }

            !tool.isMultiSelect -> sendEffect(FilePickerEffect.FilesPicked(tool.id, listOf(ref)))

            else -> when (val toggle = currentState.selection.toggled(ref, tool.maxFiles)) {
                is Toggle.Changed -> {
                    setState { copy(selection = toggle.selection) }
                    publish()
                }

                Toggle.Full -> showMessage(UiText.Plural(R.plurals.picker_limit, tool.maxFiles, listOf(tool.maxFiles)))
            }
        }
    }

    /**
     * Files from the system picker: keeps access across restarts, reads their names, lists them on
     * the Browse tab and picks them (the first one in single select; each new one in multi select).
     */
    private fun onStorageFilesPicked(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val results = uris.map { uri ->
                val ref = PdfDocumentRef(uri)
                files.keepAccess(ref)
                files.describe(ref)
            }
            val entries = results.mapNotNull { (it as? AppResult.Success)?.value?.toPickerFile() }
            val failure = results.firstNotNullOfOrNull { (it as? AppResult.Failure)?.error }
            failure?.let { showMessage(it.toUiMessage().title) }
            pickedFiles = (entries + pickedFiles).distinctBy { it.ref }
            publish()
            val selected = currentState.selection
            val toPick = if (tool.isMultiSelect) entries.filter { it.ref !in selected } else entries.take(1)
            toPick.forEach { pickOrToggle(it.ref) }
        }
    }

    /** Applies a tab or folder change, then redraws and re-checks what is now visible. */
    private fun showList(change: FilePickerUiState.() -> FilePickerUiState) {
        setState(change)
        publish()
        scheduleChecks()
    }

    /** Rebuilds the rows of the visible list from the current sources, selection and checks. */
    private fun publish() {
        val now = time.nowMillis()
        val state = currentState
        val rows = visibleFiles().toRows(tool, state.selection, eligibility::stateOf, now)
        val picked = pickedFiles.toRows(tool, state.selection, eligibility::stateOf, now)
        setState { copy(rows = rows, pickedRows = picked, folders = libraryFiles.toFolders()) }
    }

    /** Files of the current tab (or open Browse folder). */
    private fun visibleFiles(): List<PickerFile> {
        val state = currentState
        return when (state.tab) {
            PickerTab.Recent -> recentFiles
            PickerTab.AllPdfs -> libraryFiles
            PickerTab.Browse -> state.openFolder?.let { open -> libraryFiles.filter { it.folder == open.path } }
                ?: emptyList()
        }
    }

    /**
     * For tools with file rules, checks the visible files in the background (at most
     * [CHECK_LIMIT] per pass, so a 2 000-file library doesn't open every file). Restarted when
     * the visible list changes; rows grey out as answers arrive.
     */
    private fun scheduleChecks() {
        if (!tool.checksFiles) return
        checkJob?.cancel()
        val refs = (pickedFiles + visibleFiles()).map { it.ref }
        checkJob = viewModelScope.launch { eligibility.checkAll(refs, CHECK_LIMIT) { publish() } }
    }

    private fun showMessage(message: UiText) {
        sendEffect(FilePickerEffect.ShowMessage(message))
    }

    private companion object {
        /** Recent tab length. */
        const val RECENT_LIMIT = 50

        /** Files checked per pass for tools with file rules. */
        const val CHECK_LIMIT = 200

        /**
         * First state from the route. An unknown tool key (never produced by this app's routes)
         * falls back to a single-file, any-PDF tool so the screen still works.
         */
        fun initialState(handle: SavedStateHandle): FilePickerUiState {
            val route = handle.toRoute<ToolPickerRoute>()
            val tool = ToolRegistry.find(route.toolKey) ?: ToolRegistry[ToolId.Organize]
            return FilePickerUiState(tool = tool, selection = route.preselectedUris.map(::PdfDocumentRef))
        }
    }
}
