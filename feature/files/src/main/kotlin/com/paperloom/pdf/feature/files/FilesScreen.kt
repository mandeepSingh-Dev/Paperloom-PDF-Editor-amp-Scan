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
 * "size · date" without a page count (see `FileDetailsFormatter`); the ⋮ button appears with the
 * actions sheet in P5.2. Empty states live in `FilesEmptyState.kt`, previews in
 * `FilesScreenPreviews.kt`.
 */
package com.paperloom.pdf.feature.files

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.FileCard
import com.paperloom.pdf.core.ui.component.FileRow
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.ScreenTitleBar
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Files tab destination.
 *
 * @param modifier applied to the screen root.
 * @param viewModel injected by Hilt; scoped to the tab's back-stack entry.
 */
@Composable
fun FilesScreen(modifier: Modifier = Modifier, viewModel: FilesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Android 9–10: All files access = the plain storage read permission (ADR-002).
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onEvent(FilesEvent.Resumed)
    }
    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.onEvent(FilesEvent.FilesChosen(uris.map(Uri::toString)))
    }

    // Re-check access and the listing when the user comes back, e.g. from system settings.
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(FilesEvent.Resumed)
        onPauseOrDispose { }
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            FilesEffect.RequestAllFilesAccess ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    openAllFilesAccessSettings(context)
                } else {
                    permissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                }

            FilesEffect.PickFiles -> pickerLauncher.launch(arrayOf(FilesScreenConstants.PDF_MIME_TYPE))

            is FilesEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message.asString(context))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        FilesContent(state = state, onEvent = viewModel::onEvent)
        AppSnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * Opens this app's "All files access" page (Android 11+). Some OEM builds lack the per-app page;
 * fall back to the list of all apps with that access.
 */
@RequiresApi(Build.VERSION_CODES.R)
private fun openAllFilesAccessSettings(context: Context) {
    val perApp = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.fromParts(FilesScreenConstants.PACKAGE_SCHEME, context.packageName, null)
    )
    try {
        context.startActivity(perApp)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
    }
}

/** Constants of this screen (kept in an object: Detekt wants PascalCase top-level constants). */
private object FilesScreenConstants {
    const val PDF_MIME_TYPE = "application/pdf"
    const val PACKAGE_SCHEME = "package"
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
fun FilesContent(state: FilesUiState, onEvent: (FilesEvent) -> Unit, modifier: Modifier = Modifier) {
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
        ScreenTitleBar(title = stringResource(R.string.files_title)) {
            LayoutToggle(layout = state.layout, onClick = { onEvent(FilesEvent.ToggleLayout) })
        }
        ChipRow(
            labels = LibraryFilter.entries.map { stringResource(it.label) },
            selectedIndex = state.filter.ordinal,
            onSelect = { onEvent(FilesEvent.SelectFilter(LibraryFilter.entries[it])) },
            modifier = Modifier.padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.md
            )
        )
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

                    FilesBody.Empty -> ScrollableBox { FilesEmptyState(state = state, onEvent = onEvent) }

                    FilesBody.Files -> if (state.layout == LibraryLayout.GRID) {
                        FilesGrid(state = state, onEvent = onEvent)
                    } else {
                        FilesList(state = state, onEvent = onEvent)
                    }
                }
            }
        }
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = PaperloomTheme.spacing.lg)) {
        item(key = FilesScreenConstants.HEADER_KEY) {
            FilesHeader(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.padding(horizontal = PaperloomTheme.spacing.screenHorizontal)
            )
        }
        items(items = state.items, key = { it.ref.uri }) { item ->
            FileRow(
                name = item.name,
                details = item.details.asString(),
                onClick = { onEvent(FilesEvent.OpenFile(item.ref)) },
                thumbnail = item.thumbnail
            )
        }
    }
}

@Composable
private fun FilesGrid(state: FilesUiState, onEvent: (FilesEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    LazyVerticalGrid(
        columns = GridCells.Fixed(FilesScreenConstants.GRID_COLUMNS),
        modifier = Modifier.fillMaxSize(),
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
        items(items = state.items, key = { it.ref.uri }) { item ->
            FileCard(
                name = item.name,
                details = item.details.asString(),
                onClick = { onEvent(FilesEvent.OpenFile(item.ref)) },
                thumbnail = item.thumbnail
            )
        }
    }
}
