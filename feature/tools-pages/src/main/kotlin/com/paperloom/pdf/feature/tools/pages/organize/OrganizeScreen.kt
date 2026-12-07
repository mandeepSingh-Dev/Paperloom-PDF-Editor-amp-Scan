/**
 * The Page organizer screen (`feature:tools-pages`, P8.2, canvas `Organize`).
 *
 * [OrganizeScreen] is the NavHost entry (ViewModel, effects, back handling, snackbar);
 * [OrganizeContent] is the stateless layout: the compact title row with Undo / Redo / Save, the
 * selection card, a 3-column lazy grid of kit `SelectablePageTile`s (tap = select, long press =
 * lift and drag to reorder, rotated pages drawn turned) and the dark floating action dock. The
 * grid leaves room under its last row so the dock never hides a page. A file that can't be read
 * shows the kit `ErrorView`; while loading, the kit `SkeletonLoader`.
 */
package com.paperloom.pdf.feature.tools.pages.organize

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SelectablePageTile
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile
import kotlinx.coroutines.launch

/** Columns of the page grid (canvas: 3). */
private const val GRID_COLUMNS = 3

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 3

/** The lifted page tilts like the canvas (−4°) … */
private const val LIFTED_TILT_DEGREES = -4f

/** … and grows a little more than a lifted list row (canvas: 1.06). */
private const val LIFTED_TILE_SCALE = 1.06f

/**
 * Page organizer destination.
 *
 * @param onBack leaves the tool (back to the picker); after "Discard" or a load error's
 *   "Choose another file" too.
 * @param onStart Save: `:app` starts Processing with the file and the finished page order.
 * @param rememberScan composable factory for the app's one-page scanner launcher.
 * @param viewModel injected by Hilt; reads the file from the route.
 */
@Composable
fun OrganizeScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    rememberScan: @Composable ((List<String>?) -> Unit) -> (() -> Unit),
    viewModel: OrganizeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val refs = listOfNotNull(uri?.toString()?.let(::PdfDocumentRef))
        viewModel.onEvent(InsertPagesEvent.Picked(InsertSource.Pdf, refs))
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.onEvent(InsertPagesEvent.Picked(InsertSource.Images, uris.map { PdfDocumentRef(it.toString()) }))
    }
    val scan = rememberScan { uris ->
        viewModel.onEvent(InsertPagesEvent.Picked(InsertSource.Scan, uris?.map(::PdfDocumentRef)))
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is OrganizeEffect.Start ->
                onStart(ToolId.Organize, listOf(effect.file) + effect.additionalInputs, effect.options)
            is OrganizeEffect.PickInsertSource -> when (effect.source) {
                InsertSource.Pdf -> pdfPicker.launch(arrayOf("application/pdf"))
                InsertSource.Images -> imagePicker.launch(arrayOf("image/*"))
                InsertSource.Scan -> scan()
                InsertSource.Blank -> Unit
            }
            OrganizeEffect.Back -> onBack()
            is OrganizeEffect.Message -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(effect.text.asString(context))
            }
        }
    }
    // Unsaved changes (or an open drag / sheet) are handled by the ViewModel before leaving.
    BackHandler(enabled = state.hasChanges || state.drag != null || state.showMore) {
        viewModel.onEvent(OrganizeEvent.Back)
    }
    OrganizeContent(state = state, onEvent = viewModel::onEvent, snackbarHostState = snackbarHostState)
}

/**
 * Stateless organizer layout.
 *
 * @param state what to show.
 * @param onEvent every tap, drag and action.
 * @param modifier position; fills the screen.
 * @param snackbarHostState host for the screen's messages, or null (previews).
 */
@Composable
fun OrganizeContent(
    state: OrganizeUiState,
    onEvent: (OrganizeEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null
) {
    val spacing = PaperloomTheme.spacing
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PaperloomTheme.colors.background,
        // The title row pads for the status bar, the dock for the navigation bar.
        contentWindowInsets = WindowInsets(0),
        // Messages appear above the floating dock, not under it.
        snackbarHost = {
            snackbarHostState?.let {
                AppSnackbarHost(
                    hostState = it,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = PaperloomTheme.sizes.organizeDockHeight + spacing.lg)
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                OrganizeTopBar(
                    subtitle = state.subtitle?.asString(),
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    canSave = state.canSave,
                    saving = state.isStarting,
                    gradient = state.tool.group.gradient,
                    onEvent = onEvent,
                    modifier = Modifier.statusBarsPadding()
                )
                OrganizeBody(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
            }
            if (state.file != null) {
                ActionDock(
                    enabled = state.hasSelection && state.drag == null,
                    onEvent = onEvent,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = spacing.md, end = spacing.md, bottom = spacing.lg)
                )
            }
        }
    }
    if (state.showMore) MoreSheet(hasSelection = state.hasSelection, onEvent = onEvent)
    state.insertion?.let { InsertPagesSheet(it, state.pages.size, onEvent) }
    if (state.showDiscard) {
        AppDialog(
            title = stringResource(R.string.organize_discard_title),
            body = stringResource(R.string.organize_discard_body),
            confirmText = stringResource(R.string.organize_discard_confirm),
            dismissText = stringResource(R.string.organize_discard_keep),
            destructive = true,
            onConfirm = { onEvent(OrganizeEvent.ConfirmDiscard) },
            onDismissRequest = { onEvent(OrganizeEvent.DismissDiscard) }
        )
    }
}

/** Error, loading skeleton, or the selection card over the page grid. */
@Composable
private fun OrganizeBody(state: OrganizeUiState, onEvent: (OrganizeEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val file = state.file
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        when {
            state.loadError != null -> ErrorView(
                message = state.loadError,
                onAction = { onEvent(OrganizeEvent.ErrorAction(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.lg)
            )

            file == null -> SkeletonLoader(rowCount = SKELETON_ROWS, modifier = Modifier.padding(top = spacing.xxs))

            else -> {
                SelectionBar(
                    count = state.selected.size,
                    active = state.activeQuickSelection,
                    onQuick = { onEvent(OrganizeEvent.Quick(it)) },
                    modifier = Modifier.padding(top = spacing.xxs)
                )
                PageGrid(state = state, file = file, onEvent = onEvent, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** The 3-column page grid; pages render lazily as they scroll in; long press drags. */
@Composable
private fun PageGrid(
    state: OrganizeUiState,
    file: PagesToolFile,
    onEvent: (OrganizeEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val gridState: LazyGridState = rememberLazyGridState()
    val reorder = rememberGridReorderState(
        gridState,
        GridReorderCallbacks(
            onStart = { onEvent(OrganizeEvent.DragStart(it)) },
            onMove = { from, to -> onEvent(OrganizeEvent.DragMove(from, to)) },
            onEnd = { commit -> onEvent(OrganizeEvent.DragEnd(commit)) }
        )
    )
    GridAutoScroll(reorder, gridState)
    val reduced = PaperloomTheme.motion.reduced
    val liftedScale = if (reduced) 1f else LIFTED_TILE_SCALE
    val liftedTilt = if (reduced) 0f else LIFTED_TILT_DEGREES
    val pages = state.displayPages
    val moveEarlier = stringResource(R.string.organize_move_earlier)
    val moveLater = stringResource(R.string.organize_move_later)
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        state = gridState,
        modifier = modifier.fillMaxWidth(),
        // Room above for the lifted tile's tilt, below for the floating dock (+ its margin).
        contentPadding = PaddingValues(top = spacing.xs, bottom = sizes.organizeDockHeight + spacing.lg * 2),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm + spacing.xxs / 2),
        verticalArrangement = Arrangement.spacedBy(spacing.md + spacing.xxs / 2)
    ) {
        itemsIndexed(items = pages, key = { _, page -> page.key }) { index, page ->
            SelectablePageTile(
                // One fixed width (the file thumbnail width) so every visit hits the image cache.
                model = file.page(page.originalIndex, PdfThumbnailRequest.DEFAULT_WIDTH_PX),
                pageNumber = index + 1,
                pageCount = pages.size,
                selected = page.key in state.selected,
                onClick = { onEvent(OrganizeEvent.TogglePage(page.key)) },
                tintKey = page.originalIndex,
                rotation = page.rotation,
                modifier = Modifier
                    .gridReorderItem(reorder, page.key, liftedScale, liftedTilt)
                    .gridReorderHandle(reorder, page.key)
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(moveEarlier) {
                                onEvent(OrganizeEvent.MoveBy(page.key, -1))
                                true
                            },
                            CustomAccessibilityAction(moveLater) {
                                onEvent(OrganizeEvent.MoveBy(page.key, 1))
                                true
                            }
                        )
                    }
            )
        }
    }
}
