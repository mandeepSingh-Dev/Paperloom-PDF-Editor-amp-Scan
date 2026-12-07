/**
 * ViewModel of the viewer (`feature:viewer`, P6.1; password P6.3; thumbnails P6.4; search P6.5;
 * error actions P6.6; Annotate button P11.3).
 *
 * Opens the document through [DocumentUnlocker] (which tries a known or remembered password and
 * calls `ViewerRepository`, keeping one render session open for the page images), restores the
 * remembered page and zoom (`ReadingPositionRepository`), and records the open in
 * `RecentFilesRepository` with the page count, which is what makes Home's "Continue reading" and
 * Recent cards work. All file and PDF work runs on IO inside the repositories; this class only
 * sequences and formats.
 *
 * Protected files (P6.3) show the password dialog: a wrong password shakes the field with the E22
 * message, Cancel leaves. Errors (P6.6) fill the screen through `ErrorView`; [onErrorAction] says
 * what each button does.
 *
 * Search (P6.5) lives in [DocumentSearcher]; this class mirrors its state into
 * `ViewerUiState.search` and scrolls to the current match whenever the user moves to one.
 *
 * The reading position is saved a moment after the page or zoom settles (so a fast scroll writes
 * once, not per page) and again right away when the screen pauses or closes.
 */
package com.paperloom.pdf.feature.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.library.ReadingPositionRepository
import com.paperloom.pdf.core.domain.library.RecentFilesRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.library.ReadingPosition
import com.paperloom.pdf.core.model.pdf.DocumentPages
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfLinkTarget
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.viewer.speech.ReadAloudBridge
import com.paperloom.pdf.feature.viewer.speech.SpeechAction
import com.paperloom.pdf.feature.viewer.speech.SpeechRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Opens one document, remembers where the user is in it and answers the viewer's taps. */
@HiltViewModel
class ViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val viewer: ViewerRepository,
    private val unlocker: DocumentUnlocker,
    private val searcher: DocumentSearcher,
    private val files: FileRepository,
    private val recents: RecentFilesRepository,
    private val positions: ReadingPositionRepository,
    private val secrets: ToolSecretStore,
    private val settings: SettingsRepository,
    private val contentsController: ViewerContentsController,
    private val speech: ReadAloudBridge,
    private val moreActions: ViewerMoreActions
) : BaseViewModel<ViewerUiState, ViewerEvent, ViewerEffect>(
    ViewerUiState(document = PdfDocumentRef(savedStateHandle.toRoute<ViewerRoute>().documentUri))
) {

    private val document: PdfDocumentRef = currentState.document
    private val destinationPage = savedStateHandle.toRoute<ViewerRoute>().pageIndex.takeIf { it >= 0 }
    private var usedDestination = false
    private val speechOwner = Any()

    private val selection = ViewerSelectionController(
        repository = searcher.repository,
        document = document,
        scope = viewModelScope,
        stageTranslation = secrets::put,
        update = { value -> setState { copy(selection = value) } },
        effect = { effect ->
            sendEffect(
                if (effect is ViewerEffect.HighlightSelection) {
                    effect.copy(passwordId = unlocker.openPassword?.let(secrets::put))
                } else {
                    effect
                }
            )
        }
    )

    /** True between a successful open and `viewer.close`. */
    private var isOpen = false

    /** Latest settled zoom, saved with the page. */
    private var zoom = 1f

    private val readerWrites = Mutex()
    private var tapJob: Job? = null
    private var loadJob: Job? = null
    private var saveJob: Job? = null

    init {
        observeSpeech()
        contentsController.attach(document, viewModelScope, object : ViewerContentsHost {
            override val state: ViewerContentsState get() = currentState.contents

            override fun update(transform: ViewerContentsState.() -> ViewerContentsState) {
                setState { copy(contents = contents.transform()) }
            }

            override fun message(text: UiText) = sendEffect(ViewerEffect.ShowMessage(text))
        })
        viewModelScope.launch {
            var started = false
            settings.settings.collect { stored ->
                setState {
                    copy(reader = stored.reader, keepScreenOn = stored.keepScreenOn, initialZoom = zoom)
                }
                // Open with the persisted layout before measuring or saving a reading position.
                if (!started) {
                    started = true
                    load()
                }
            }
        }
        searcher.attach(viewModelScope, document) { sendEffect(ViewerEffect.ShowMessage(it)) }
        viewModelScope.launch {
            // Scroll to the current match only when the user moved to one (navigation changed),
            // not on every progress update, so reading elsewhere isn't interrupted.
            var navigation = 0
            searcher.state.collect { search ->
                val jump = search?.takeIf { it.navigation != navigation }?.current?.pageIndex
                navigation = search?.navigation ?: 0
                setState {
                    if (jump == null || jump == currentPage) {
                        copy(search = search)
                    } else {
                        copy(search = search, jumpToPage = jump, currentPage = jump)
                    }
                }
            }
        }
    }

    override fun onEvent(event: ViewerEvent) {
        when (event) {
            is ViewerEvent.PageChanged -> {
                if (event.index == currentState.currentPage) return
                selection.clear()
                setState { copy(currentPage = event.index) }
                scheduleSave()
            }

            is ViewerEvent.ZoomChanged -> {
                zoom = event.zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
                scheduleSave()
            }

            ViewerEvent.ToggleBars -> if (currentState.selection == null) {
                selection.clear()
                setState { copy(barsVisible = !barsVisible) }
            } else {
                selection.clear()
            }

            ViewerEvent.Paused -> {
                tapJob?.cancel()
                moreActions.releaseLinks()
                saveNow()
            }

            ViewerEvent.Back -> if (currentState.selection != null) {
                selection.clear()
            } else {
                selection.clear()
                saveNow()
                sendEffect(ViewerEffect.Close)
            }

            is ViewerEvent.ToolSelected -> {
                selection.clear()
                onTool(event.tool)
            }

            is ViewerMoreEvent -> onMoreEvent(event)

            is ViewerSpeechEvent -> onSpeechEvent(event)

            is ContentsEvent -> onContentsEvent(event)

            is ReaderSettingEvent -> onReaderSetting(event)

            is TextSelectionEvent -> selection.handle(event, unlocker.openPassword)

            is ViewerEvent.Thumbnails -> {
                selection.clear()
                setState { afterThumbnailEvent(event) }
                if (event is ViewerEvent.PageJumpRequested) scheduleSave()
            }

            is ViewerEvent.ErrorAction -> onErrorAction(event.action)

            is ViewerEvent.Password -> onPasswordEvent(event)

            ViewerEvent.Search.RunOcr -> sendEffect(ViewerEffect.OpenOcr)
            is ViewerEvent.Search -> searcher.onEvent(event)
        }
    }

    override fun onCleared() {
        speech.send(speechOwner, SpeechAction.Stop)
        // close() returns at once and releases the render session in the background; for a
        // protected file that also deletes its decrypted temp copy.
        if (isOpen) viewer.close(document)
        // Drops the page text kept for search.
        searcher.release()
        super.onCleared()
    }

    private fun onPasswordEvent(event: ViewerEvent.Password) {
        val prompt = currentState.passwordPrompt ?: return
        when (event) {
            // Typing clears the "wrong password" line, as the field now holds something new.
            is ViewerEvent.Password.Changed ->
                setState { copy(passwordPrompt = prompt.copy(password = event.password, error = null)) }

            is ViewerEvent.Password.RememberChanged ->
                setState { copy(passwordPrompt = prompt.copy(remember = event.remember)) }

            // Ignored while empty or while an attempt is running.
            ViewerEvent.Password.Submit -> if (prompt.canSubmit) {
                loadJob?.cancel()
                setState { copy(passwordPrompt = prompt.copy(isChecking = true, error = null)) }
                loadJob = viewModelScope.launch {
                    onOutcome(unlocker.unlock(document, prompt.password, prompt.remember))
                }
            }

            ViewerEvent.Password.Cancel -> {
                loadJob?.cancel()
                sendEffect(ViewerEffect.Close)
            }
        }
    }

    /**
     * What each error-view button does (P6.6). The catalogue (ADR-006) picks the buttons per error:
     * E40 out of memory and E04 read failed offer Retry; E01 moved/deleted, E10 not a PDF and E20
     * damaged offer "Choose another file"; E02 permission lost offers "Open again"; E20/E40/E99 also
     * offer Report.
     */
    private fun onErrorAction(action: UiAction) {
        when (action) {
            UiAction.Retry -> load()
            UiAction.EnterPassword -> setState { copy(error = null, passwordPrompt = PasswordPrompt()) }
            UiAction.Report -> currentState.error?.let { sendEffect(ViewerEffect.ShareReport(it.code)) }
            // Choose another file, open again (the list asks for access again), OK, cancel…: back
            // to the screen the user came from (or the calling app, P6.2).
            else -> sendEffect(ViewerEffect.Close)
        }
    }

    /**
     * A top-bar or dock button: Pages opens the thumbnails grid (P6.4), Search opens search mode
     * (P6.5) with the password that opened the file, Annotate opens the Annotate screen (P11.3)
     * with that password behind a short-lived `ToolSecretStore` handle (ADR-010); the rest come in
     * later steps. P12.2: Sign opens Fill & Sign the same way as Annotate.
     */
    private fun onTool(tool: ViewerTool) {
        tapJob?.cancel()
        when (tool) {
            ViewerTool.More -> setState { copy(showMore = true) }
            ViewerTool.Bookmark -> contentsController.toggleBookmark(currentState.currentPage)
            ViewerTool.Outline -> contentsController.open(unlocker.openPassword)
            ViewerTool.Reader -> setState { copy(showReaderSettings = true, readerError = null) }
            ViewerTool.Pages -> setState { copy(showThumbnails = true) }
            ViewerTool.Search -> searcher.open(unlocker.openPassword)
            ViewerTool.Annotate, ViewerTool.Sign -> if (isOpen) {
                saveNow()
                val passwordId = unlocker.openPassword?.let(secrets::put)
                val effect: ViewerEffect = if (tool == ViewerTool.Sign) {
                    ViewerEffect.OpenSign(passwordId)
                } else {
                    ViewerEffect.OpenAnnotate(passwordId)
                }
                sendEffect(effect)
            }
        }
    }

    /** Handles one request from More or the link confirmation sheet. */
    private fun onMoreEvent(event: ViewerMoreEvent) {
        when (event) {
            ViewerMoreEvent.Dismiss -> setState { copy(showMore = false, showDocumentInfo = false, webLink = null) }
            is ViewerMoreEvent.Select -> selectMore(event.action)
            is ViewerMoreEvent.PageTapped -> checkLink(event)
            ViewerMoreEvent.OpenLink, ViewerMoreEvent.CopyLink -> currentState.webLink?.let {
                setState { copy(webLink = null) }
                sendEffect(ViewerMoreEffect.Link(it, event == ViewerMoreEvent.CopyLink))
            }

            is ViewerMoreEvent.SaveTo -> viewModelScope.launch {
                reportMoreResult(moreActions.copy(document, event.destination)) {
                    sendEffect(ViewerEffect.ShowMessage(UiText.Resource(R.string.viewer_more_saved)))
                }
            }
        }
    }

    private fun selectMore(action: MoreAction) {
        setState { copy(showMore = false, showThumbnails = false) }
        when (action) {
            MoreAction.Annotate -> onTool(ViewerTool.Annotate)
            MoreAction.Bookmark -> onTool(ViewerTool.Bookmark)
            MoreAction.Pages -> sendEffect(ViewerMoreEffect.Tool(ToolId.Organize))
            MoreAction.Protect -> sendEffect(ViewerMoreEffect.Tool(ToolId.Protect))
            MoreAction.ReadAloud -> onSpeechEvent(ViewerSpeechEvent.Start)
            MoreAction.SaveCopy -> sendEffect(ViewerMoreEffect.ChooseCopy(currentState.title))
            MoreAction.Rotate -> setState {
                copy(viewTurns = (viewTurns + 1) % VIEW_TURN_COUNT, jumpToPage = currentPage)
            }
            MoreAction.Info -> setState { copy(showDocumentInfo = true) }
            MoreAction.Share -> viewModelScope.launch {
                reportMoreResult(moreActions.share(document)) { sendEffect(ViewerMoreEffect.Share(it)) }
            }

            MoreAction.Print -> viewModelScope.launch {
                reportMoreResult(moreActions.print(document, unlocker.openPassword)) {
                    sendEffect(ViewerMoreEffect.Print(currentState.title, it))
                }
            }
        }
    }

    private fun checkLink(event: ViewerMoreEvent.PageTapped) {
        tapJob?.cancel()
        if (currentState.selection != null || currentState.search != null) {
            onEvent(ViewerEvent.ToggleBars)
            return
        }
        tapJob = viewModelScope.launch {
            when (val target = moreActions.hit(document, unlocker.openPassword, event)) {
                null -> onEvent(ViewerEvent.ToggleBars)
                is PdfLinkTarget.Page -> {
                    setState { copy(currentPage = target.index, jumpToPage = target.index) }
                    scheduleSave()
                }
                is PdfLinkTarget.Web -> {
                    val safe = validatedViewerLink(target.address)
                    if (safe == null) unavailableLink() else setState { copy(webLink = safe) }
                }
                PdfLinkTarget.Unsupported -> unavailableLink()
            }
        }
    }

    private fun unavailableLink() {
        sendEffect(ViewerEffect.ShowMessage(UiText.Resource(R.string.viewer_link_unsupported)))
    }

    private fun <T> reportMoreResult(result: AppResult<T>, success: (T) -> Unit) {
        when (result) {
            is AppResult.Success -> success(result.value)
            is AppResult.Failure -> {
                val message = result.error.toUiMessage()
                sendEffect(ViewerEffect.ShowMessage(UiText.Resource(R.string.viewer_more_error,
                    listOf(message.body, message.codeLabel))))
            }
        }
    }

    /** Opens playback from the current page, or forwards a player control to the service. */
    private fun onSpeechEvent(event: ViewerSpeechEvent) {
        when (event) {
            ViewerSpeechEvent.Start -> if (isOpen) {
                selection.clear()
                setState { copy(showReaderSettings = false) }
                speech.start(
                    SpeechRequest(
                        speechOwner,
                        document,
                        unlocker.openPassword,
                        currentState.currentPage,
                        currentState.pageCount
                    )
                )
            }

            is ViewerSpeechEvent.Control -> speech.send(speechOwner, event.action)
        }
    }

    /** Updates the player and follows it when a spoken sentence moves to another page. */
    private fun observeSpeech() {
        viewModelScope.launch {
            speech.state.collect { snapshot ->
                val player = snapshot?.takeIf { it.owner === speechOwner }?.player
                setState {
                    val followed = player?.takeIf {
                        it.pageIndex != readAloud?.pageIndex && it.pageIndex in pages.indices && it.bounds.isNotEmpty()
                    }
                    if (followed == null) copy(readAloud = player)
                    else copy(readAloud = player, jumpToPage = followed.pageIndex, currentPage = followed.pageIndex)
                }
            }
        }
    }

    /** Delivers the panel event and scrolls the underlying reader for a valid page jump. */
    private fun onContentsEvent(event: ContentsEvent) {
        if (currentState.contents.tab == null) return
        contentsController.onEvent(event, unlocker.openPassword)
        if (event is ContentsEvent.Jump && event.pageIndex in currentState.pages.indices) {
            setState { copy(currentPage = event.pageIndex, jumpToPage = event.pageIndex) }
            scheduleSave()
        }
    }

    /** Serializes Reader writes in event order while DataStore atomically updates shared settings. */
    private fun onReaderSetting(event: ReaderSettingEvent) {
        if (event == ReaderSettingEvent.Close) {
            setState { copy(showReaderSettings = false) }
        } else {
            viewModelScope.launch {
                readerWrites.withLock {
                    val failure = settings.update { it.applyReaderSetting(event) } as? AppResult.Failure
                    setState { copy(readerError = failure?.error?.toUiMessage()) }
                }
            }
        }
    }

    /** Opens the document (with a known or remembered password), then shows it or what's wrong. */
    private fun load() {
        loadJob?.cancel()
        setState { copy(isLoading = true, error = null, passwordPrompt = null) }
        loadJob = viewModelScope.launch { onOutcome(unlocker.open(document)) }
    }

    /** Turns the result of an open attempt into screen state. */
    private suspend fun onOutcome(outcome: OpenOutcome) {
        when (outcome) {
            is OpenOutcome.Opened -> showDocument(outcome.pages)

            is OpenOutcome.NeedsPassword -> {
                // The dialog names the file; look the name up once, the first time it is asked.
                val name = currentState.title.ifEmpty { files.describe(document).getOrNull()?.displayName.orEmpty() }
                setState { withPasswordPrompt(name, outcome.wrongPassword) }
            }

            is OpenOutcome.Failed -> setState {
                copy(isLoading = false, passwordPrompt = null, error = outcome.error.toUiMessage())
            }
        }
    }

    /** The document is open: restore the position, fill the screen and record the open. */
    private suspend fun showDocument(pages: DocumentPages) {
        isOpen = true
        // Name and size only decorate the top bar; a failure here doesn't stop reading.
        val entry = files.describe(document).getOrNull()
        val saved = positions.get(document).getOrNull()
        val lastPage = pages.pageCount - 1
        val explicitPage = destinationPage?.takeUnless { usedDestination }
        val startPage = (explicitPage ?: saved?.pageIndex ?: 0).coerceIn(0, lastPage)
        zoom = if (explicitPage != null) MIN_ZOOM else saved?.zoom?.coerceIn(MIN_ZOOM, MAX_ZOOM) ?: MIN_ZOOM
        usedDestination = true
        setState {
            copy(
                title = entry?.displayName.orEmpty(),
                subtitle = viewerSubtitle(pages.pageCount, entry),
                pages = pages.pageSizes,
                isLoading = false,
                error = null,
                // The typed password leaves memory with the dialog.
                passwordPrompt = null,
                initialPage = startPage,
                initialZoom = zoom,
                currentPage = startPage
            )
        }
        // Recents need the name; without it (rare provider failure) the open isn't recorded.
        // A failed write only loses a shortcut on Home, so it isn't reported.
        entry?.let { recents.recordOpened(it, pages.pageCount) }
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

    /** Zoom limits and save timing, shared with the screen's gesture code. */
    companion object {
        private const val VIEW_TURN_COUNT = 4
        /** Fit width. */
        const val MIN_ZOOM = 1f

        /** Five times fit width: enough to read footnotes on a phone. */
        const val MAX_ZOOM = 5f

        /** Quiet time before the position is written while reading. */
        private const val SAVE_DELAY_MILLIS = 600L
    }
}

/**
 * This state with the password dialog shown (or kept) for the file called [name].
 *
 * @param wrongPassword the password just typed was rejected: keep the text so a typo can be fixed,
 *   show the E22 message and bump the counter that shakes the field.
 */
private fun ViewerUiState.withPasswordPrompt(name: String, wrongPassword: Boolean): ViewerUiState {
    val shown = passwordPrompt ?: PasswordPrompt()
    val prompt = if (wrongPassword) {
        shown.copy(
            isChecking = false,
            error = AppError.WrongPassword().toUiMessage().body,
            wrongAttempts = shown.wrongAttempts + 1
        )
    } else {
        shown.copy(isChecking = false)
    }
    return copy(title = name, isLoading = false, error = null, passwordPrompt = prompt)
}

/** This state after a thumbnails-grid event (P6.4). */
private fun ViewerUiState.afterThumbnailEvent(event: ViewerEvent.Thumbnails): ViewerUiState = when (event) {
    ViewerEvent.OpenThumbnails -> copy(showThumbnails = true)
    ViewerEvent.ThumbnailsClosed -> copy(showThumbnails = false)
    is ViewerEvent.PageJumpRequested ->
        copy(showThumbnails = false, jumpToPage = event.index, currentPage = event.index)
    ViewerEvent.JumpHandled -> copy(jumpToPage = null)
}

/** "3 pages · 2.4 MB", or just "3 pages" when the size is unknown. */
private fun viewerSubtitle(pageCount: Int, entry: FileEntry?): UiText {
    val pagesText = UiText.Plural(R.plurals.viewer_pages, pageCount, listOf(pageCount))
    val size = entry?.sizeBytes?.takeIf { it >= 0 } ?: return pagesText
    return UiText.Resource(R.string.viewer_subtitle, listOf(pagesText, UiText.FileSize(size)))
}
