/**
 * ViewModel of the Files tab (`feature:files`, P5.1–P5.3).
 *
 * Combines the file layer's listing (P4.4), the favourites table and the saved list/grid layout
 * (P4.5) into one [FilesUiState]. All file work happens inside the repositories on IO; this class
 * only filters, formats and sequences.
 *
 * P5.2 adds the actions sheet (share, favourite, print, "coming soon" tool rows); P5.3 adds rename
 * (validated with `FileNameValidator`, duplicates checked against the listing) and delete with a
 * 5 s Undo. Undo works by waiting: the file is hidden at once and only deleted when the window
 * ends, so it works the same for every kind of file (ADR-002, BUILD_PLAN §9.2). When Android asks
 * the user to confirm a change to a file the app doesn't own, the system dialog is launched and
 * the change continues in [onConsent].
 */
package com.paperloom.pdf.feature.files

import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.library.FavoritesRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.file.FileChange
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.file.SystemConsent
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.settings.LibraryLayout
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Loads, filters and formats the library, and runs the file actions. */
@Suppress("TooManyFunctions") // One screen's event handlers; each is small and single-purpose.
@HiltViewModel
class FilesViewModel @Inject constructor(
    private val files: FileRepository,
    private val favorites: FavoritesRepository,
    private val settings: SettingsRepository,
    private val time: TimeSource
) : BaseViewModel<FilesUiState, FilesEvent, FilesEffect>(FilesUiState()) {

    /** Last successful listing, unfiltered. */
    private var entries: List<FileEntry> = emptyList()
    private var favouriteRefs: Set<PdfDocumentRef> = emptySet()
    private var loadJob: Job? = null

    /** Files deleted but still inside their Undo window → the timer that deletes them. */
    private val undoTimers = mutableMapOf<PdfDocumentRef, Job>()

    /** Files hidden from the list: in their Undo window, or being deleted right now. */
    private val hiddenRefs = mutableSetOf<PdfDocumentRef>()

    /** The change waiting for the system confirmation dialog, if any. */
    private var pendingConsent: PendingChange? = null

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

            // The NavHost opens the viewer (P6.1); features can't navigate to each other.
            is FilesEvent.OpenFile -> sendEffect(FilesEffect.OpenViewer(event.ref))

            FilesEvent.AllowAllFilesAccess -> sendEffect(FilesEffect.RequestAllFilesAccess)

            FilesEvent.ChooseFiles -> sendEffect(FilesEffect.PickFiles)

            is FilesEvent.FilesChosen -> keepChosen(event.uris)

            is FilesEvent.ErrorAction -> onErrorAction(event.action)

            is FileSheetEvent -> onSheetEvent(event)

            is FileChangeEvent -> onChangeEvent(event)
        }
    }

    private fun onSheetEvent(event: FileSheetEvent) {
        when (event) {
            is FileSheetEvent.OpenActions ->
                setState { copy(actions = items.firstOrNull { it.ref == event.ref }) }

            FileSheetEvent.DismissActions -> setState { copy(actions = null) }

            is FileSheetEvent.ActionSelected -> currentState.actions?.let { item -> onAction(event.action, item) }
        }
    }

    private fun onChangeEvent(event: FileChangeEvent) {
        when (event) {
            is FileChangeEvent.RenameTextChanged ->
                setState { copy(rename = rename?.copy(text = event.text, error = null)) }

            FileChangeEvent.ConfirmRename -> confirmRename()

            FileChangeEvent.DismissRename -> setState { copy(rename = null) }

            FileChangeEvent.ConfirmDelete -> currentState.deleteConfirm?.let(::scheduleDelete)

            FileChangeEvent.DismissDelete -> setState { copy(deleteConfirm = null) }

            is FileChangeEvent.UndoDelete -> undoDelete(event.ref)

            is FileChangeEvent.ConsentResult -> onConsent(event.granted)
        }
    }

    // --- P5.2 actions sheet ---

    private fun onAction(action: FileAction, item: FileItem) {
        // Favourite keeps the sheet open so the star visibly flips; everything else closes it.
        if (action != FileAction.Favourite) setState { copy(actions = null) }
        when (action) {
            FileAction.Share -> share(item.ref)

            FileAction.Favourite -> toggleFavourite(item)

            FileAction.Rename -> setState { copy(rename = RenameState(ref = item.ref, text = baseName(item.name))) }

            FileAction.Delete -> setState { copy(deleteConfirm = item) }

            FileAction.Print -> sendEffect(FilesEffect.Print(item.name) { output -> files.copyTo(item.ref, output) })

            // Annotate (P11.3): the NavHost opens feature:annotate.
            FileAction.Annotate -> sendEffect(FilesEffect.OpenViewer(item.ref, annotate = true))

            // Fill & sign (P12.2): the NavHost opens feature:sign with this file.
            FileAction.FillSign -> sendEffect(FilesEffect.OpenFillSign(item.ref))

            // Their tools arrive in Phases 8–12 and 17.
            FileAction.Organize, FileAction.Protect,
            FileAction.Compress, FileAction.Vault, FileAction.Info ->
                sendEffect(FilesEffect.ShowMessage(UiText.Resource(R.string.files_action_soon)))
        }
    }

    private fun share(ref: PdfDocumentRef) {
        viewModelScope.launch {
            when (val result = files.shareableUri(ref)) {
                is AppResult.Success -> sendEffect(FilesEffect.Share(result.value))
                is AppResult.Failure -> showError(result.error)
            }
        }
    }

    private fun toggleFavourite(item: FileItem) {
        viewModelScope.launch {
            // The favourites flow updates the star; only a failed write needs a message.
            val result = favorites.setFavorite(item.ref, !item.isFavourite)
            if (result is AppResult.Failure) showError(result.error)
        }
    }

    // --- P5.3 rename ---

    /** Validates the typed name, then renames. Problems show under the field and shake it. */
    private fun confirmRename() {
        val rename = currentState.rename ?: return
        if (rename.isSaving) return
        val entry = entries.firstOrNull { it.ref == rename.ref }
        when (val normalized = FileNameValidator.normalizePdfName(rename.text)) {
            is AppResult.Failure -> rejectName(normalized.error)

            is AppResult.Success -> when {
                // Unchanged name: nothing to do.
                entry != null && normalized.value == entry.displayName -> setState { copy(rename = null) }

                entry != null && nameUsedInFolder(entry, normalized.value) -> rejectName(AppError.NameExists())

                else -> {
                    setState { copy(rename = rename.copy(isSaving = true, error = null)) }
                    performRename(rename.ref, normalized.value)
                }
            }
        }
    }

    /**
     * True when another listed file in the same folder already has [name]. Case-insensitive,
     * because shared storage is (FAT/sdcardfs/FUSE). Files without a known folder (picked with the
     * system picker) can't be checked here; their provider makes the name unique itself.
     */
    private fun nameUsedInFolder(entry: FileEntry, name: String): Boolean {
        val folder = entry.folder ?: return false
        return entries.any { other ->
            other.ref != entry.ref && other.folder == folder && other.displayName.equals(name, ignoreCase = true)
        }
    }

    private fun rejectName(error: AppError) {
        setState {
            copy(
                rename = rename?.let { open ->
                    open.copy(error = error.toUiMessage().body, shakeTrigger = open.shakeTrigger + 1, isSaving = false)
                }
            )
        }
    }

    private fun performRename(ref: PdfDocumentRef, name: String) {
        viewModelScope.launch {
            when (val result = files.rename(ref, name)) {
                is AppResult.Success -> when (val change = result.value) {
                    is FileChange.Done -> onRenamed(ref, change.value)

                    is FileChange.NeedsConsent -> {
                        // Let the user retry from the dialog if they decline the system dialog.
                        setState { copy(rename = rename?.copy(isSaving = false)) }
                        askConsent(PendingChange.Rename(ref, name), change.consent)
                    }
                }

                is AppResult.Failure -> when (result.error) {
                    is AppError.NameInvalid, is AppError.NameExists -> rejectName(result.error)

                    else -> {
                        setState { copy(rename = null) }
                        showError(result.error)
                    }
                }
            }
        }
    }

    private suspend fun onRenamed(oldRef: PdfDocumentRef, newRef: PdfDocumentRef) {
        setState { copy(rename = null) }
        // Favourites are keyed by URI; follow the file if its URI changed.
        if (newRef != oldRef && oldRef in favouriteRefs) {
            favorites.setFavorite(oldRef, false)
            favorites.setFavorite(newRef, true)
        }
        sendEffect(FilesEffect.ShowMessage(UiText.Resource(R.string.files_renamed)))
        load(LoadKind.Silent)
    }

    // --- P5.3 delete with Undo ---

    /** Hides the file, shows Undo and deletes it for real when the window ends. */
    private fun scheduleDelete(item: FileItem) {
        val ref = item.ref
        setState { copy(deleteConfirm = null) }
        hiddenRefs += ref
        undoTimers.remove(ref)?.cancel()
        undoTimers[ref] = viewModelScope.launch {
            delay(UNDO_WINDOW_MILLIS)
            undoTimers.remove(ref)
            sendEffect(FilesEffect.HideUndo(ref))
            commitDelete(ref)
        }
        publishItems()
        sendEffect(FilesEffect.ShowUndo(ref, UiText.Resource(R.string.files_deleted)))
    }

    private fun undoDelete(ref: PdfDocumentRef) {
        // Too late once the timer fired: the delete is already running.
        val timer = undoTimers.remove(ref) ?: return
        timer.cancel()
        hiddenRefs -= ref
        publishItems()
    }

    private suspend fun commitDelete(ref: PdfDocumentRef) {
        when (val result = files.delete(ref)) {
            is AppResult.Success -> when (val change = result.value) {
                is FileChange.Done -> onDeleted(ref)
                is FileChange.NeedsConsent -> askConsent(PendingChange.Delete(ref), change.consent)
            }

            is AppResult.Failure -> {
                restore(ref)
                showError(result.error)
            }
        }
    }

    private suspend fun onDeleted(ref: PdfDocumentRef) {
        entries = entries.filterNot { it.ref == ref }
        hiddenRefs -= ref
        if (ref in favouriteRefs) favorites.setFavorite(ref, false)
        publishItems()
    }

    /** Shows a hidden file again (delete failed or the user declined the system dialog). */
    private fun restore(ref: PdfDocumentRef) {
        hiddenRefs -= ref
        publishItems()
    }

    // --- System confirmation (scoped storage, BUILD_PLAN §9.2) ---

    private fun askConsent(change: PendingChange, consent: SystemConsent) {
        pendingConsent = change.copyWithRetry(consent.retryAfterGrant)
        sendEffect(FilesEffect.RequestConsent(consent.request))
    }

    private fun onConsent(granted: Boolean) {
        val change = pendingConsent ?: return
        pendingConsent = null
        when (change) {
            is PendingChange.Rename -> if (granted) {
                setState { copy(rename = rename?.copy(isSaving = true)) }
                performRename(change.ref, change.name)
            }

            is PendingChange.Delete -> when {
                !granted -> restore(change.ref)

                // Android 10: the grant only allows the delete; run it again.
                change.retryAfterGrant -> viewModelScope.launch { commitDelete(change.ref) }

                // Android 11+: the system already deleted the file.
                else -> viewModelScope.launch { onDeleted(change.ref) }
            }
        }
    }

    private fun showError(error: AppError) {
        sendEffect(FilesEffect.ShowMessage(error.toUiMessage().title))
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
        val visible = entries.filter { it.ref !in hiddenRefs && filter.matches(it, it.ref in favouriteRefs) }
        val items = visible.map { entry ->
            FileItem(
                ref = entry.ref,
                name = entry.displayName,
                details = FileDetailsFormatter.details(entry, now),
                thumbnail = PdfThumbnailRequest(entry.ref),
                isFavourite = entry.ref in favouriteRefs
            )
        }
        val totalBytes = visible.sumOf { it.sizeBytes.coerceAtLeast(0) }
        val summary = if (items.isEmpty()) {
            null
        } else {
            UiText.Plural(R.plurals.files_summary, items.size, listOf(items.size, UiText.FileSize(totalBytes)))
        }
        setState {
            copy(
                items = items,
                summary = summary,
                // Keep the open sheet's star in step with the favourites table.
                actions = actions?.let { open -> open.copy(isFavourite = open.ref in favouriteRefs) }
            )
        }
    }

    /** A change waiting for the system dialog; [retryAfterGrant] from `SystemConsent`. */
    private sealed interface PendingChange {
        val ref: PdfDocumentRef
        val retryAfterGrant: Boolean

        fun copyWithRetry(retry: Boolean): PendingChange

        data class Rename(
            override val ref: PdfDocumentRef,
            val name: String,
            override val retryAfterGrant: Boolean = true
        ) : PendingChange {
            override fun copyWithRetry(retry: Boolean) = copy(retryAfterGrant = retry)
            override fun toString(): String = "Rename(<redacted>)"
        }

        data class Delete(override val ref: PdfDocumentRef, override val retryAfterGrant: Boolean = true) :
            PendingChange {
            override fun copyWithRetry(retry: Boolean) = copy(retryAfterGrant = retry)
        }
    }

    private companion object {
        /** How long Undo is offered after a delete (BUILD_PLAN P5.3). */
        const val UNDO_WINDOW_MILLIS = 5_000L

        /** The name without its `.pdf` extension, for the rename field. */
        fun baseName(name: String): String = if (name.endsWith(FileNameValidator.PDF_EXTENSION, ignoreCase = true)) {
            name.dropLast(FileNameValidator.PDF_EXTENSION.length)
        } else {
            name
        }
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
