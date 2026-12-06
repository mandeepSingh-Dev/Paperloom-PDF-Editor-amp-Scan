/**
 * The Annotate screen (`feature:annotate`, P11.3 drawing layer, canvas `Annotate`).
 *
 * [AnnotateScreen] is the NavHost entry (ViewModel, effects, back handling, snackbar);
 * [AnnotateContent] is the stateless layout: the compact top bar (✕ close, "Annotate", Undo,
 * Redo), the zoomable pages with their drawing layers (`AnnotatePageList`) and the toolbar sheet
 * (`AnnotateToolbar`). A file that can't be opened shows the kit `ErrorView`; while loading, the
 * kit `SkeletonLoader`. Leaving with unsaved drawings asks first (since P11.6 with Save, Discard
 * and Keep editing; see below).
 *
 * P11.4: the selection bar floats over the top of the pages while something is selected; the
 * text dialog (kit `TextEntryDialog`) types a text box or a note; the system photo picker chooses
 * a picture to place.
 *
 * P11.6: the top bar has the canvas Save pill (coral dot while unsaved) opening the save options
 * sheet; leaving with unsaved annotations asks "Save your changes?" (Save / Discard / Keep
 * editing) instead of the kit `AppDialog`; after a crash, a dialog offers the auto-saved draft.
 * The UI pieces are in `AnnotateSaveUi.kt`.
 */
package com.paperloom.pdf.feature.annotate

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.PageListZoomState
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.TextEntryDialog
import com.paperloom.pdf.core.ui.error.shareErrorReport
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.launch
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Annotate destination.
 *
 * @param onClose leaves the screen (pops it).
 * @param modifier position; fills the screen, edge to edge.
 * @param viewModel injected by Hilt; reads the document from the route.
 */
@Composable
fun AnnotateScreen(onClose: () -> Unit, modifier: Modifier = Modifier, viewModel: AnnotateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Snackbars are shown from this scope so they never block the effect collector.
    val scope = rememberCoroutineScope()
    val currentOnClose by rememberUpdatedState(onClose)
    // The system photo picker needs no storage permission; its answer always reaches the ViewModel.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onEvent(AnnotatePlaceEvent.ImagePicked(uri?.toString()))
    }
    // Android 9 only (P11.6): saving a copy to Downloads needs WRITE_EXTERNAL_STORAGE there.
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onEvent(AnnotateSaveEvent.StoragePermissionResult(it))
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AnnotateEffect.Close -> currentOnClose()
            is AnnotateEffect.ShowMessage -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(effect.message.asString(context))
            }
            is AnnotateEffect.ShareReport -> if (!shareErrorReport(context, effect.code)) {
                val message = context.getString(R.string.annotate_report_none)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
            AnnotateEffect.PickImage ->
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            AnnotateEffect.RequestStoragePermission ->
                storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
    // With drawings on the pages, back asks first (the ViewModel shows the discard dialog).
    BackHandler(enabled = state.hasChanges && !state.showDiscard) { viewModel.onEvent(AnnotateEvent.Close) }
    AnnotateContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}

/**
 * Stateless Annotate layout.
 *
 * @param state what to show.
 * @param onEvent every tap and finished gesture.
 * @param modifier position; fills the screen.
 * @param snackbarHostState host for the screen's messages, or null (previews).
 */
@Composable
fun AnnotateContent(
    state: AnnotateUiState,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null
) {
    val colors = PaperloomTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surfaceVariant)
    ) {
        AnnotateTopBar(
            canUndo = state.canUndo,
            canRedo = state.canRedo,
            onEvent = onEvent,
            showSave = state.body == AnnotateBody.Pages,
            unsaved = state.hasChanges
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AnnotateBodyContent(state = state, onEvent = onEvent)
            if (state.body == AnnotateBody.Pages && state.selected.isNotEmpty()) {
                SelectionBar(
                    canEdit = state.canEditSelected,
                    onEvent = onEvent,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = PaperloomTheme.spacing.sm)
                )
            }
            snackbarHostState?.let {
                AppSnackbarHost(hostState = it, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
        if (state.body == AnnotateBody.Pages) AnnotateToolbar(state = state, onEvent = onEvent)
    }
    // P11.6: "Save your changes?" (Save / Discard / Keep editing) replaced the two-button kit dialog.
    if (state.showDiscard) SaveChangesDialog(unsavedCount = state.unsavedCount, onEvent = onEvent)
    state.saveSheet?.let { sheet -> SaveOptionsSheet(sheet = sheet, isSaving = state.isSaving, onEvent = onEvent) }
    if (state.showRestore) RestoreDraftDialog(onEvent = onEvent)
    AnnotationOverlays(state, onEvent)
}

@Composable
private fun AnnotationOverlays(state: AnnotateUiState, onEvent: (AnnotateEvent) -> Unit) {
    when (state.panels.open) {
        AnnotationPanel.List -> AnnotationListScreen(state, onEvent)
        AnnotationPanel.Stamps -> StampPicker(state.panels.presets.stamps, onEvent)
        AnnotationPanel.Colour -> AnnotationColourPicker(state.colorArgb, state.panels.presets.recentColors, onEvent)
        null -> Unit
    }
    state.textEntry?.let { entry ->
        if (entry.isNote) {
            val page = when (val target = entry.target) {
                is TextTarget.NewNote -> target.placement.pageIndex
                is TextTarget.Edit -> state.editor.document.find(target.id)?.pageIndex
                is TextTarget.NewText -> target.placement.pageIndex
            }
            NoteEditor(entry, page, onEvent)
        } else {
            TextDialog(entry, onEvent)
        }
    }
}

/** The original text-box dialog (P11.4, kit `TextEntryDialog`). */
@Composable
private fun TextDialog(entry: TextEntry, onEvent: (AnnotateEvent) -> Unit) {
    TextEntryDialog(
        title = stringResource(R.string.annotate_text_title),
        value = entry.text,
        onValueChange = { onEvent(AnnotatePlaceEvent.TextEntryChanged(it)) },
        confirmText = stringResource(R.string.annotate_text_done),
        onConfirm = { onEvent(AnnotatePlaceEvent.TextEntryConfirmed) },
        onDismissRequest = { onEvent(AnnotatePlaceEvent.TextEntryDismissed) },
        placeholder = stringResource(R.string.annotate_text_hint),
        confirmEnabled = entry.canConfirm
    )
}

/** Loading skeleton, error view, or the pages. */
@Composable
private fun AnnotateBodyContent(state: AnnotateUiState, onEvent: (AnnotateEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    when (state.body) {
        AnnotateBody.Loading -> SkeletonLoader(
            rowCount = SKELETON_ROWS,
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg)
        )

        AnnotateBody.Error -> state.error?.let { error ->
            ErrorView(
                message = error,
                onAction = { onEvent(AnnotateEvent.ErrorAction(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg)
            )
        }

        AnnotateBody.Pages -> {
            val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.initialPage)
            val zoom = remember { PageListZoomState() }
            LaunchedEffect(state.panels.jumpPage) {
                state.panels.jumpPage?.let { page ->
                    listState.scrollToItem(page)
                    onEvent(AnnotatePanelEvent.JumpHandled)
                }
            }
            AnnotatePageList(
                state = state,
                listState = listState,
                zoom = zoom,
                onEvent = onEvent,
                contentPadding = PaddingValues(vertical = spacing.lg)
            )
        }
    }
}

/**
 * ✕ close, "Annotate", Undo, Redo and (P11.6) the Save pill (canvas top bar).
 *
 * @param showSave the pill shows once the pages are open.
 * @param unsaved the pill's coral dot.
 */
@Composable
private fun AnnotateTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    onEvent: (AnnotateEvent) -> Unit,
    showSave: Boolean = false,
    unsaved: Boolean = false
) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .statusBarsPadding()
            .padding(start = spacing.xs, end = spacing.sm, top = spacing.xs, bottom = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xxs / 2)
    ) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(R.string.annotate_close),
            onClick = { onEvent(AnnotateEvent.Close) }
        )
        Text(
            text = stringResource(R.string.annotate_title),
            style = PaperloomTheme.textStyles.sectionTitle,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        AppIconButton(
            icon = painterResource(R.drawable.ic_annotate_undo),
            contentDescription = stringResource(R.string.annotate_undo),
            onClick = { onEvent(AnnotateEvent.Undo) },
            enabled = canUndo
        )
        AppIconButton(
            icon = painterResource(R.drawable.ic_annotate_redo),
            contentDescription = stringResource(R.string.annotate_redo),
            onClick = { onEvent(AnnotateEvent.Redo) },
            enabled = canRedo
        )
        if (showSave) {
            AppIconButton(
                icon = painterResource(R.drawable.ic_annotate_list),
                contentDescription = stringResource(R.string.annotate_list_title),
                onClick = { onEvent(AnnotatePanelEvent.Open(AnnotationPanel.List)) }
            )
            SavePill(unsaved = unsaved, onClick = { onEvent(AnnotateSaveEvent.SaveTapped) })
        }
    }
}

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 4
