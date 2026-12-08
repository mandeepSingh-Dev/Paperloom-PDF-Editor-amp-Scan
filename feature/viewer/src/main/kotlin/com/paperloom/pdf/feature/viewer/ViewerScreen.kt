/**
 * The viewer UI (`feature:viewer`, P6.1, canvas `Viewer`).
 *
 * [ViewerScreen] is the NavHost entry: it owns the ViewModel, effects (snackbar, leaving),
 * immersive system bars and the "save on pause" hook. [ViewerContent] is stateless and renders a
 * [ViewerUiState]: loading (shimmering blank pages), locked (the password dialog,
 * `ViewerPasswordDialog.kt`, P6.3), error (`ErrorView` with its actions, P6.6) or the pages
 * (`ViewerPages.kt`) under the floating controls (`ViewerChrome.kt`), crossfading between them.
 * The Report action opens the share sheet with a code-only report (`shareErrorReport`, core:ui).
 * Search mode (P6.5, `ViewerSearch.kt`) swaps the top bar for the search bar and the page pill and
 * dock for the results sheet; system back closes it.
 *
 * The viewer draws edge to edge (no bottom navigation, `:app` hides it on this route) and pads
 * the pages with the system-bar insets *ignoring visibility*, so hiding the bars on tap never
 * moves the pages. Differences from the canvas are listed in `PROGRESS.md` (P6.1). Previews:
 * `ViewerScreenPreviews.kt`.
 */
package com.paperloom.pdf.feature.viewer

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.settings.ReaderLayout
import com.paperloom.pdf.core.model.settings.ReaderTheme
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.error.shareErrorReport
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.system.PDF_MIME_TYPE
import com.paperloom.pdf.core.ui.system.printPdf
import com.paperloom.pdf.core.ui.system.sharePdf
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.viewer.speech.ReadAloudPlayer
import com.paperloom.pdf.feature.viewer.speech.SpeechAction
import kotlinx.coroutines.launch

/**
 * Viewer destination.
 *
 * @param onErrorShown receives a displayed document error code.
 * @param onBack leaves the viewer (pops it off the stack).
 * @param modifier applied to the screen root.
 * @param onAnnotate opens the document in Annotate (P11.3, dock button); the second argument is a
 *   `ToolSecretStore` handle for a protected file's password, or null.
 * @param onSign opens the document in Fill & Sign (P12.2, dock button); arguments as [onAnnotate].
 * @param viewModel injected by Hilt; scoped to this back-stack entry (reads the route's URI).
 * @param onOcr opens Make Searchable for the current document.
 * @param onHighlightSelection opens Annotate with selected text bounds prefilled.
 */
@Composable
fun ViewerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAnnotate: (PdfDocumentRef, String?) -> Unit = { _, _ -> },
    onSign: (PdfDocumentRef, String?) -> Unit = { _, _ -> },
    viewModel: ViewerViewModel = hiltViewModel(),
    onOcr: (PdfDocumentRef) -> Unit = {},
    onHighlightSelection: (PdfDocumentRef, ViewerEffect.HighlightSelection) -> Unit = { _, _ -> },
    onMoreTool: (ToolId, PdfDocumentRef) -> Unit = { _, _ -> },
    onTranslateSelection: (String) -> Unit = {},
    onErrorShown: (ErrorCode) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errorCode = if (state.body == ViewerBody.Error) state.error?.code else null
    LaunchedEffect(errorCode) { errorCode?.let(onErrorShown) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Snackbars are shown from this scope so they never block the effect collector.
    val scope = rememberCoroutineScope()
    val copyPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PDF_MIME_TYPE)) {
        if (it != null) viewModel.onEvent(ViewerMoreEvent.SaveTo(PdfDocumentRef(it.toString())))
    }
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnAnnotate by rememberUpdatedState(onAnnotate)
    val currentOnSign by rememberUpdatedState(onSign)

    // Save the reading position whenever the viewer leaves the foreground or the screen closes
    // (system back included).
    LifecycleResumeEffect(viewModel) {
        onPauseOrDispose { viewModel.onEvent(ViewerEvent.Paused) }
    }
    val contentsOpen = state.contents.tab != null
    val overlayOpen = state.showThumbnails || state.search != null ||
        state.selection != null || state.showReaderSettings || contentsOpen
    val showPages = state.body == ViewerBody.Pages
    if (showPages) ViewerReaderWindow(state.reader.brightness, state.keepScreenOn)
    val lightStatusBar = when (state.reader.theme) {
        ReaderTheme.DEFAULT -> null
        ReaderTheme.SEPIA -> true
        ReaderTheme.NIGHT, ReaderTheme.DARK_GREY -> false
    }
    ImmersiveSystemBars(
        hidden = !overlayOpen && showPages && !state.barsVisible,
        lightStatusBar = lightStatusBar.takeIf {
            showPages && state.search == null && !state.showThumbnails && !contentsOpen
        }
    )
    BackHandler(enabled = state.showThumbnails) { viewModel.onEvent(ViewerEvent.ThumbnailsClosed) }
    // Off while the grid (drawn on top) is open, so back closes the grid first.
    BackHandler(enabled = state.search != null && !state.showThumbnails) {
        viewModel.onEvent(ViewerEvent.Search.Close)
    }

    BackHandler(enabled = state.selection != null && !state.showThumbnails) {
        viewModel.onEvent(TextSelectionEvent.Clear)
    }

    val speechControlsBack = state.readAloud != null && state.search == null && state.selection == null
    BackHandler(enabled = speechControlsBack && !state.showThumbnails && !contentsOpen && !state.showReaderSettings) {
        viewModel.onEvent(ViewerSpeechEvent.Control(SpeechAction.Stop))
    }
    BackHandler(enabled = contentsOpen) { viewModel.onEvent(ContentsEvent.Close) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ViewerMoreEffect -> when (effect) {
                is ViewerMoreEffect.Tool -> onMoreTool(effect.tool, state.document)
                is ViewerMoreEffect.Share -> sharePdf(context, effect.uri, { message ->
                    scope.launch { snackbarHostState.showSnackbar(message) }
                })
                is ViewerMoreEffect.Print -> printPdf(context, scope, effect.title, effect.writer)
                is ViewerMoreEffect.ChooseCopy -> copyPicker.launch(effect.name)
                is ViewerMoreEffect.Link -> if (!runViewerLinkAction(context, effect)) {
                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.viewer_link_unavailable)) }
                }
            }

            is ViewerEffect.ShowMessage -> {
                val message = effect.message.asString(context)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }

            ViewerEffect.Close -> currentOnBack()
            ViewerEffect.OpenOcr -> onOcr(state.document)
            is ViewerEffect.TranslateSelection -> onTranslateSelection(effect.draftId)
            is ViewerEffect.HighlightSelection -> onHighlightSelection(state.document, effect)
            is ViewerEffect.UseSelectedText -> {
                if (!deliverViewerText(context, effect)) {
                    val message = context.getString(R.string.viewer_selection_unavailable)
                    scope.launch { snackbarHostState.showSnackbar(message) }
                }
            }

            is ViewerEffect.OpenAnnotate -> currentOnAnnotate(state.document, effect.passwordId)

            is ViewerEffect.OpenSign -> currentOnSign(state.document, effect.passwordId)

            is ViewerEffect.ShareReport -> {
                if (!shareErrorReport(context, effect.code)) {
                    val message = context.getString(R.string.viewer_report_none)
                    scope.launch { snackbarHostState.showSnackbar(message) }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ViewerContent(state = state, onEvent = viewModel::onEvent)
        state.webLink?.let { ViewerLinkConfirm(it, viewModel::onEvent) }
        if (state.showDocumentInfo) {
            AppBottomSheet(
                title = stringResource(R.string.viewer_more_info),
                onDismissRequest = { viewModel.onEvent(ViewerMoreEvent.Dismiss) }
            ) {
                Text(state.title, style = PaperloomTheme.typography.titleMedium)
                state.subtitle?.let { Text(it.asString(), color = PaperloomTheme.colors.contentMuted) }
            }
        }
        if (state.showReaderSettings) {
            ViewerReaderSheet(state.reader, state.keepScreenOn, state.readerError, viewModel::onEvent)
        }
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                // Above the dock.
                .padding(bottom = PaperloomTheme.sizes.viewerDock + PaperloomTheme.spacing.lg)
        )
    }
}

/**
 * Stateless viewer.
 *
 * @param state what to show.
 * @param onEvent receives every user action.
 * @param modifier applied to the root box.
 */
@Composable
fun ViewerContent(state: ViewerUiState, onEvent: (ViewerEvent) -> Unit, modifier: Modifier = Modifier) {
    val contentPadding = viewerContentPadding(readingAloud = state.readAloud != null)
    val motion = PaperloomTheme.motion
    val stage = when {
        state.body != ViewerBody.Pages -> PaperloomTheme.colors.surfaceVariant
        state.reader.theme == ReaderTheme.DEFAULT -> PaperloomTheme.colors.surfaceVariant
        else -> state.reader.theme.colors().stage
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(stage)
    ) {
        val pageSemantics = if (state.contents.tab == null) Modifier else Modifier.clearAndSetSemantics {}
        PaperloomCrossfade(targetState = state.body, label = "viewerBody", modifier = pageSemantics) { body ->
            when (body) {
                ViewerBody.Loading -> ViewerLoading(contentPadding)
                // Nothing behind the password dialog until the file is unlocked.
                ViewerBody.Locked -> Box(modifier = Modifier.fillMaxSize())
                ViewerBody.Error -> state.error?.let { message ->
                    ErrorView(
                        message = message,
                        onAction = { onEvent(ViewerEvent.ErrorAction(it)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding)
                    )
                }

                ViewerBody.Pages -> key(state.reader.layout) {
                    ViewerPagesBody(state = state, onEvent = onEvent, contentPadding = contentPadding)
                }
            }
        }
        // While loading, locked or failed, only the back arrow and name are offered.
        if (state.body != ViewerBody.Pages) {
            ViewerTopBar(
                title = state.title,
                subtitle = null,
                onBack = { onEvent(ViewerEvent.Back) },
                onTool = null,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
        state.passwordPrompt?.let { prompt ->
            ViewerPasswordDialog(prompt = prompt, fileName = state.title, onEvent = onEvent)
        }
        AnimatedVisibility(
            visible = state.showThumbnails,
            enter = fadeIn(motion.enter()) + slideInVertically(motion.enter()) { it / 4 },
            exit = fadeOut(motion.exit()) + slideOutVertically(motion.exit()) { it / 4 },
            modifier = Modifier.fillMaxSize()
        ) {
            ViewerThumbnails(state = state, onEvent = onEvent)
        }
        if (state.contents.tab != null) ViewerContents(state, onEvent)
    }
}

/** The open document: page list plus the floating controls, which hide on tap. */
@Composable
private fun ViewerPagesBody(state: ViewerUiState, onEvent: (ViewerEvent) -> Unit, contentPadding: PaddingValues) {
    val motion = PaperloomTheme.motion
    // Created once the document is open, so they start at the remembered page and zoom.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.currentPage)
    val zoom = remember { ViewerZoomState(state.initialZoom) }
    val onTool: (ViewerTool) -> Unit = { onEvent(ViewerEvent.ToolSelected(it)) }

    JumpToPage(listState = listState, page = state.jumpToPage, onEvent = onEvent)
    val vertical = state.reader.layout == ReaderLayout.VERTICAL
    val showFastScroll = state.barsVisible && state.pageCount > 1 && vertical
    val readerColors = state.reader.theme.takeUnless { it == ReaderTheme.DEFAULT }?.colors()

    Box(modifier = Modifier.fillMaxSize()) {
        ViewerPageList(
            state = state,
            listState = listState,
            zoom = zoom,
            onEvent = onEvent,
            contentPadding = if (vertical) contentPadding else PaddingValues(),
            modifier = if (vertical) Modifier else Modifier.padding(contentPadding)
        )
        AnimatedVisibility(
            // The results sheet covers the lower part of the handle's track while searching.
            visible = showFastScroll && state.search == null && state.selection == null,
            enter = fadeIn(motion.enter()),
            exit = fadeOut(motion.exit())
        ) {
            FastScrollHandle(
                listState = listState,
                pageCount = state.pageCount,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            )
        }
        AnimatedVisibility(
            visible = state.selection != null || (state.barsVisible && state.search == null),
            enter = fadeIn(motion.enter()) + slideInVertically(motion.enter()) { -it },
            exit = fadeOut(motion.exit()) + slideOutVertically(motion.exit()) { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            ViewerTopBar(
                title = state.title,
                subtitle = state.subtitle,
                onBack = { onEvent(ViewerEvent.Back) },
                onTool = onTool.takeIf { state.selection == null },
                readerColors = readerColors,
                currentPageBookmarked = state.contents.bookmarks?.contains(state.currentPage) == true,
                showMore = state.showMore,
                onMoreEvent = onEvent
            )
        }
        val player = state.readAloud
        if (player != null && state.search == null) {
            val spacing = PaperloomTheme.spacing
            ReadAloudPlayer(
                player = player,
                onAction = { onEvent(ViewerSpeechEvent.Control(it)) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.md, vertical = spacing.lg)
            )
        } else {
            BottomControls(
                state = state,
                onTool = onTool,
                onOpenThumbnails = { onEvent(ViewerEvent.OpenThumbnails) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        ViewerSearchOverlay(search = state.search, onEvent = onEvent)
    }
}

/**
 * Scrolls the list to [page] once (thumbnail tap, P6.4, or a search match, P6.5), then reports
 * the jump as handled so the same page can be asked for again later.
 */
@Composable
private fun JumpToPage(listState: LazyListState, page: Int?, onEvent: (ViewerEvent) -> Unit) {
    LaunchedEffect(page) {
        page?.let { index ->
            listState.scrollToItem(index)
            onEvent(ViewerEvent.JumpHandled)
        }
    }
}

/** Page pill and dock, sliding down out of sight in immersive mode. */
@Composable
private fun BottomControls(
    state: ViewerUiState,
    onTool: (ViewerTool) -> Unit,
    onOpenThumbnails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val motion = PaperloomTheme.motion
    val interaction = remember { MutableInteractionSource() }
    val cdOpen = stringResource(R.string.viewer_cd_open_thumbnails)
    AnimatedVisibility(
        // The search sheet takes their place while searching (P6.5).
        visible = state.barsVisible && state.search == null && state.selection == null,
        enter = fadeIn(motion.enter()) + slideInVertically(motion.enter()) { it },
        exit = fadeOut(motion.exit()) + slideOutVertically(motion.exit()) { it },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(start = spacing.md, end = spacing.md, bottom = spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = spacing.minTouchTarget)
                    .pressScale(interaction)
                    .debouncedClickable(
                        interactionSource = interaction,
                        role = Role.Button,
                        onClick = onOpenThumbnails
                    )
                    .semantics { contentDescription = cdOpen },
                contentAlignment = Alignment.Center
            ) {
                PageIndicator(page = state.currentPage + 1, count = state.pageCount)
            }
            ViewerDock(onTool = onTool)
        }
    }
}

/** Two shimmering blank pages while the document opens. */
@Composable
private fun ViewerLoading(contentPadding: PaddingValues) {
    val spacing = PaperloomTheme.spacing
    val description = stringResource(R.string.viewer_cd_loading)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        repeat(LoadingPlaceholder.PAGES) {
            PdfPageImage(model = null, aspectRatio = LoadingPlaceholder.A4_ASPECT, contentDescription = description)
        }
    }
}

/**
 * Room above and below the pages for the bars: status bar + top bar, and page pill + dock +
 * navigation bar. Uses the insets *ignoring visibility* so the padding stays put in immersive mode.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun viewerContentPadding(readingAloud: Boolean): PaddingValues {
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val top = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
    val controls = sizes.viewerDock + sizes.pageIndicatorHeight + spacing.lg + spacing.md * 2
    val playerRoom = if (readingAloud) spacing.xl else 0.dp
    return PaddingValues(top = top + sizes.viewerTopBar + spacing.md, bottom = bottom + controls + playerRoom)
}

/** Loading placeholder values (in an object: Detekt wants PascalCase top-level constants). */
private object LoadingPlaceholder {
    /** Blank pages shown while opening. */
    const val PAGES = 2

    /** A4 portrait width ÷ height, the shape of the placeholders. */
    const val A4_ASPECT = 0.707f
}
