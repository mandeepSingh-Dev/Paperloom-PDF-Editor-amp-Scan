/**
 * The Files tab UI (`feature:files`, P5.1, canvas `Files` list part + `EmptyState`).
 *
 * [FilesScreen] is the NavHost entry: it owns the ViewModel, effects (system settings, picker,
 * snackbar) and resume handling. [FilesContent] is stateless and renders a [FilesUiState] with kit
 * components only: `ScreenTitleBar`, `ChipRow`, `FileRow` / `FileCard`, `SkeletonLoader`,
 * `EmptyView`, `ErrorView`. Loading, list, empty and error crossfade; pull to refresh wraps all.
 *
 * Differences from the canvas (plan wins on behaviour): the title bar has the list/grid toggle
 * instead of Search and Sort (search arrives with Phase 15's library upgrades); rows show
 * "size · date" without a page count (see `FileDetailsFormatter`). Empty states live in
 * `FilesEmptyState.kt`, previews in `FilesScreenPreviews.kt`.
 *
 * P5.2–P5.3: each file's ⋮ opens `FileActionsSheet`; Rename uses the kit's `FileNameDialog`,
 * Delete an `AppDialog` and then a "File deleted · Undo" snackbar. [FilesScreen] turns effects
 * into system calls, which live in `FilesSystemActions.kt` (settings page, share sheet, print,
 * Undo snackbar, scoped-storage confirmation dialogs, BUILD_PLAN §9.2).
 *
 * P6.1: tapping a file opens it in the viewer through the `onOpenPdf` callback (the NavHost
 * navigates; features can't depend on each other).
 */
package com.paperloom.pdf.feature.files

import android.app.Activity
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.file.FileAccessMode
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.settings.LibraryLayout
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.FileCard
import com.paperloom.pdf.core.ui.component.FileNameDialog
import com.paperloom.pdf.core.ui.component.FileRow
import com.paperloom.pdf.core.ui.component.FolderRow
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.ScreenTitleBar
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.motion.scrollEdgeFade
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch

/**
 * Files tab destination.
 *
 * @param onOpenPdf opens a tapped file in the viewer (the NavHost navigates, P6.1).
 * @param modifier applied to the screen root.
 * @param onOpenAnnotate opens a file in Annotate from the actions sheet (P11.3; the NavHost
 *   navigates to `feature:annotate`).
 * @param onOpenFillSign opens a file in Fill & Sign from the actions sheet (P12.2; the NavHost
 *   navigates to `feature:sign`).
 * @param viewModel injected by Hilt; scoped to the tab's back-stack entry.
 */
@Composable
fun FilesScreen(
    onOpenPdf: (PdfDocumentRef) -> Unit,
    modifier: Modifier = Modifier,
    onOpenAnnotate: (PdfDocumentRef) -> Unit = {},
    onOpenFillSign: (PdfDocumentRef) -> Unit = {},
    onOpenVault: (PdfDocumentRef) -> Unit = {},
    viewModel: FilesViewModel = hiltViewModel(),
    onOpenMerge: (List<PdfDocumentRef>) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenTrash: (() -> Unit)? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnOpenPdf by rememberUpdatedState(onOpenPdf)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Snackbars are shown from this scope so a long one (Undo) never blocks the effect collector.
    val scope = rememberCoroutineScope()
    val undoSnackbar = remember { UndoSnackbarSlot() }

    // Android 9–10: All files access = the plain storage permissions (ADR-002). Android 9 also
    // needs WRITE to rename and delete (P5.3); from 10 the manifest caps it, so it isn't asked.
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            viewModel.onEvent(FilesEvent.Resumed)
        }
    // System confirmation for changing a file the app doesn't own (BUILD_PLAN §9.2).
    val consentLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            viewModel.onEvent(FileChangeEvent.ConsentResult(granted = result.resultCode == Activity.RESULT_OK))
        }
    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.onEvent(FilesEvent.FilesChosen(uris.map(Uri::toString)))
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val id = android.provider.DocumentsContract.getTreeDocumentId(uri)
            val label = id.substringAfter(':').substringAfterLast('/').ifBlank { id }
            viewModel.onEvent(LibraryEvent.Destination(MoveDestination(uri.toString(), label)))
        }
    }
    BackHandler(enabled = state.library.selecting || state.library.folder != null) {
        viewModel.onEvent(if (state.library.selecting) LibraryEvent.LeaveSelection else LibraryEvent.Parent)
    }

    // Re-check access and the listing when the user comes back, e.g. from system settings.
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(FilesEvent.Resumed)
        onPauseOrDispose { }
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            LibraryEffect.PickDestination -> folderPicker.launch(null)
            is LibraryEffect.OpenMerge -> onOpenMerge(effect.documents)
            is LibraryEffect.ShareMany -> sharePdfs(context, effect.uris) { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
            FilesEffect.RequestAllFilesAccess ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    openAllFilesAccessSettings(context)
                } else {
                    permissionLauncher.launch(legacyStoragePermissions())
                }

            FilesEffect.PickFiles -> pickerLauncher.launch(arrayOf(FilesSystemConstants.PDF_MIME_TYPE))

            // One line since P12.2 (keeps this function under detekt's length limit); same behaviour.
            is FilesEffect.ShowMessage ->
                scope.launch { snackbarHostState.showSnackbar(effect.message.asString(context)) }

            // CollectEffects always calls the latest lambda, so onOpenAnnotate is current here.
            is FilesEffect.OpenViewer -> (if (effect.annotate) onOpenAnnotate else currentOnOpenPdf)(effect.ref)

            // P12.2, same as above: the latest lambda.
            is FilesEffect.OpenFillSign -> onOpenFillSign(effect.ref)
            is FilesEffect.OpenVault -> onOpenVault(effect.ref)

            is FilesEffect.Share -> sharePdf(context, effect.uri) { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            }

            is FilesEffect.Print -> printPdf(context, scope, effect)

            is FilesEffect.ShowUndo -> undoSnackbar.show(scope, snackbarHostState, context, effect) {
                viewModel.onEvent(FileChangeEvent.UndoDelete(effect.ref))
            }

            is FilesEffect.HideUndo -> undoSnackbar.hide(effect.ref)

            is FilesEffect.RequestConsent -> launchConsent(consentLauncher, effect.request) {
                viewModel.onEvent(FileChangeEvent.ConsentResult(granted = false))
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        FilesContent(
            state = state,
            onEvent = viewModel::onEvent,
            onOpenSearch = onOpenSearch,
            onOpenTrash = onOpenTrash
        )
        AppSnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** Constants of this screen (kept in an object: Detekt wants PascalCase top-level constants). */
private object FilesScreenConstants {
    const val GRID_COLUMNS = 2
    const val HEADER_KEY = "header"
}

/** What fills the area below the chips. */
private enum class FilesBody { Loading, Error, Empty, Files }

/**
 * Stateless Files screen.
 *
 * @param state what to show.
 * @param onEvent receives every user action.
 * @param modifier applied to the root column.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesContent(
    state: FilesUiState,
    onEvent: (FilesEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSearch: () -> Unit = {},
    onOpenTrash: (() -> Unit)? = null
) {
    val spacing = PaperloomTheme.spacing
    val body = when {
        state.isLoading -> FilesBody.Loading
        state.error != null -> FilesBody.Error
        state.empty != null -> FilesBody.Empty
        else -> FilesBody.Files
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PaperloomTheme.colors.background)
    ) {
        LibraryHeader(state, onEvent, onOpenSearch)
        if (!state.library.selecting && state.library.folder == null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.md
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChipRow(
                    labels = LibraryFilter.entries.map { stringResource(it.label) },
                    selectedIndex = state.filter.ordinal,
                    onSelect = { onEvent(FilesEvent.SelectFilter(LibraryFilter.entries[it])) },
                    modifier = Modifier.weight(1f)
                )
                if (onOpenTrash != null) {
                    AppTextButton(stringResource(R.string.files_trash), onOpenTrash, enabled = !state.library.busy)
                }
            }
        }
        if (state.library.scanning) {
            Text(
                stringResource(R.string.library_scanning),
                Modifier.padding(horizontal = spacing.screenHorizontal),
                color = PaperloomTheme.colors.contentMuted
            )
        }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onEvent(FilesEvent.Refresh) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = spacing.sm)
        ) {
            PaperloomCrossfade(targetState = body, label = "filesBody") { shown ->
                when (shown) {
                    FilesBody.Loading -> ScrollableBox { SkeletonLoader() }

                    FilesBody.Error -> ScrollableBox {
                        state.error?.let { message ->
                            ErrorView(message = message, onAction = { onEvent(FilesEvent.ErrorAction(it)) })
                        }
                    }

                    FilesBody.Empty -> ScrollableBox {
                        if (state.library.folder != null) EmptyView(stringResource(R.string.library_empty_folder))
                        else FilesEmptyState(state = state, onEvent = onEvent)
                    }

                    FilesBody.Files -> if (state.layout == LibraryLayout.GRID && !state.library.selecting) {
                        FilesGrid(state = state, onEvent = onEvent)
                    } else {
                        FilesList(state = state, onEvent = onEvent)
                    }
                }
            }
        }
        if (state.library.selecting) LibrarySelectionBar(state.library, onEvent)
        LibraryPanels(state.library, onEvent)
        // Sheet and dialogs open in their own windows, so they take no space in this column.
        FilesOverlays(state = state, onEvent = onEvent)
    }
}

@Composable
private fun LibraryHeader(
    state: FilesUiState,
    onEvent: (FilesEvent) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val library = state.library
    val title = when {
        library.selecting -> pluralStringResource(
            R.plurals.library_selected, library.selected.size, library.selected.size
        )
        library.folder != null -> library.folder.substringAfterLast('/')
        else -> stringResource(R.string.files_title)
    }
    ScreenTitleBar(title, modifier) {
        if (library.selecting) {
            AppTextButton(stringResource(R.string.library_cancel), { onEvent(LibraryEvent.LeaveSelection) })
            AppTextButton(stringResource(R.string.library_select_all), { onEvent(LibraryEvent.SelectAll) })
        } else {
            if (library.folder != null) {
                AppIconButton(
                    painterResource(com.paperloom.pdf.core.ui.R.drawable.ic_arrow_back),
                    stringResource(R.string.library_folder_up),
                    { onEvent(LibraryEvent.Parent) }
                )
            }
            AppIconButton(
                painterResource(com.paperloom.pdf.core.ui.R.drawable.ic_search),
                stringResource(R.string.global_search_title),
                onOpenSearch
            )
            LayoutToggle(layout = state.layout, onClick = { onEvent(FilesEvent.ToggleLayout) })
            AppTextButton(stringResource(R.string.library_sort), { onEvent(LibraryEvent.OpenSort) })
            AppTextButton(stringResource(R.string.library_select), { onEvent(LibraryEvent.StartSelection) },
                enabled = state.items.isNotEmpty())
        }
    }
    library.folder?.let { path ->
        Text(
            path.replace("/", " / "),
            modifier = Modifier.padding(horizontal = PaperloomTheme.spacing.screenHorizontal),
            color = PaperloomTheme.colors.contentMuted,
            style = PaperloomTheme.typography.bodySmall
        )
    }
}

/** Actions sheet (P5.2), rename dialog and delete confirmation (P5.3), each shown while its state is set. */
@Composable
private fun FilesOverlays(state: FilesUiState, onEvent: (FilesEvent) -> Unit) {
    state.actions?.let { item ->
        FileActionsSheet(
            item = item,
            onAction = { onEvent(FileSheetEvent.ActionSelected(it)) },
            onDismissRequest = { onEvent(FileSheetEvent.DismissActions) }
        )
    }
    state.rename?.let { rename ->
        FileNameDialog(
            title = stringResource(R.string.files_rename_title),
            value = rename.text,
            onValueChange = { onEvent(FileChangeEvent.RenameTextChanged(it)) },
            confirmText = stringResource(R.string.files_rename_confirm),
            onConfirm = { onEvent(FileChangeEvent.ConfirmRename) },
            onDismissRequest = { onEvent(FileChangeEvent.DismissRename) },
            error = rename.error,
            shakeTrigger = rename.shakeTrigger,
            enabled = !rename.isSaving
        )
    }
    state.deleteConfirm?.let { item ->
        AppDialog(
            title = stringResource(R.string.files_delete_title),
            body = stringResource(R.string.files_delete_body, item.name),
            confirmText = stringResource(R.string.files_delete_confirm),
            dismissText = stringResource(R.string.files_delete_cancel),
            onConfirm = { onEvent(FileChangeEvent.ConfirmDelete) },
            onDismissRequest = { onEvent(FileChangeEvent.DismissDelete) },
            destructive = true
        )
    }
}

/** List/grid switch; shows the layout a tap switches *to*. */
@Composable
private fun LayoutToggle(layout: LibraryLayout, onClick: () -> Unit) {
    val toGrid = layout == LibraryLayout.LIST
    AppIconButton(
        icon = painterResource(if (toGrid) R.drawable.ic_view_grid else R.drawable.ic_view_list),
        contentDescription = stringResource(if (toGrid) R.string.files_layout_grid else R.string.files_layout_list),
        onClick = onClick,
        style = IconButtonStyle.Outlined
    )
}

/** Vertically scrollable full-size box, so pull to refresh also works on short content. */
@Composable
private fun ScrollableBox(content: @Composable () -> Unit) {
    val scrollState = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .scrollEdgeFade(scrollState)
            .verticalScroll(scrollState)
    ) { content() }
}

/** Summary line ("148 PDFs · 1.2 GB") and the scoped-access banner above the files. */
@Composable
private fun FilesHeader(state: FilesUiState, onEvent: (FilesEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Column(modifier = modifier) {
        state.summary?.let { summary ->
            Text(
                text = summary.asString(),
                style = PaperloomTheme.typography.bodySmall,
                color = PaperloomTheme.colors.contentMuted,
                modifier = Modifier.padding(vertical = spacing.xxs)
            )
        }
        if (state.showAccessBanner) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.files_access_banner),
                    style = PaperloomTheme.typography.bodySmall,
                    color = PaperloomTheme.colors.contentMuted,
                    modifier = Modifier.weight(1f)
                )
                AppTextButton(
                    text = stringResource(R.string.files_access_allow),
                    onClick = { onEvent(FilesEvent.AllowAllFilesAccess) }
                )
            }
        }
    }
}

@Composable
private fun FilesList(state: FilesUiState, onEvent: (FilesEvent) -> Unit) {
    val scrollState = rememberLazyListState()
    LazyColumn(
        modifier = Modifier.fillMaxSize().scrollEdgeFade(scrollState),
        state = scrollState,
        contentPadding = PaddingValues(bottom = PaperloomTheme.spacing.lg)
    ) {
        item(key = FilesScreenConstants.HEADER_KEY) {
            FilesHeader(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.padding(horizontal = PaperloomTheme.spacing.screenHorizontal)
            )
        }
        if (!state.library.selecting) {
            items(state.library.folders, key = { "folder:${it.path}" }) { folder ->
                LibraryFolderItem(folder, onEvent)
            }
        }
        items(items = state.items, key = { it.ref.uri }) { item ->
            FileRow(
                name = item.name,
                details = item.details.asString(),
                onClick = { onEvent(FilesEvent.OpenFile(item.ref)) },
                thumbnail = item.thumbnail,
                onMoreClick = { onEvent(FileSheetEvent.OpenActions(item.ref)) },
                selected = item.ref in state.library.selected,
                selectionMode = state.library.selecting
            )
        }
    }
}

@Composable
private fun FilesGrid(state: FilesUiState, onEvent: (FilesEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    val scrollState = rememberLazyGridState()
    LazyVerticalGrid(
        columns = GridCells.Fixed(FilesScreenConstants.GRID_COLUMNS),
        modifier = Modifier.fillMaxSize().scrollEdgeFade(scrollState),
        state = scrollState,
        contentPadding = PaddingValues(
            start = spacing.screenHorizontal,
            end = spacing.screenHorizontal,
            bottom = spacing.lg
        ),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        item(key = FilesScreenConstants.HEADER_KEY, span = { GridItemSpan(maxLineSpan) }) {
            // The grid's content padding already insets it, so no extra side padding here.
            FilesHeader(state = state, onEvent = onEvent)
        }
        items(state.library.folders, key = { "folder:${it.path}" }, span = { GridItemSpan(maxLineSpan) }) { folder ->
            LibraryFolderItem(folder, onEvent)
        }
        items(items = state.items, key = { it.ref.uri }) { item ->
            FileCard(
                name = item.name,
                details = item.details.asString(),
                onClick = { onEvent(FilesEvent.OpenFile(item.ref)) },
                thumbnail = item.thumbnail,
                onMoreClick = { onEvent(FileSheetEvent.OpenActions(item.ref)) }
            )
        }
    }
}

@Composable
private fun LibraryFolderItem(folder: LibraryFolder, onEvent: (FilesEvent) -> Unit, modifier: Modifier = Modifier) {
    FolderRow(
        name = folder.path.substringAfterLast('/'),
        details = pluralStringResource(R.plurals.library_folder_items, folder.count, folder.count),
        onClick = { onEvent(LibraryEvent.Folder(folder.path)) },
        modifier = modifier
    )
}
