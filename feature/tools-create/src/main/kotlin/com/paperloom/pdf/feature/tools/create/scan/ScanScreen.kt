/**
 * The Scan flow's screen (`feature:tools-create`, P10.3, canvas `Scan` = "Scan review").
 *
 * [ScanScreen] is the NavHost entry: ViewModel, Google's scanner launcher (ML Kit, full mode,
 * gallery import, page limit), system back and effects. [ScanContent] is the stateless layout, always
 * dark like the canvas (the photo is the hero): a top row with back, the file name + page count (tap
 * to rename) and a "Done" pill; the current page big with its filter; a strip of page thumbnails
 * with "+" (scan more); five filter previews (Original, Auto, B/W, Gray, Magic); Page size /
 * Quality; and the action row Rotate · Crop · Retake · Reorder · Delete. Crop opens the shared crop /
 * rotate editor; Reorder opens a full-screen grid of kit `NumberedImageTile`s with long-press drag.
 * Without Google Play services it shows kit `ErrorView` with E60 and "Make a PDF from photos".
 *
 * Searchable output uses the Pro OCR switch (P15.1). Page
 * size / Quality sit under the filters (the canvas shows only filters there).
 */
package com.paperloom.pdf.feature.tools.create.scan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.ImageQuality
import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.ScanFilter
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.FileNameDialog
import com.paperloom.pdf.core.ui.component.NumberedImageTile
import com.paperloom.pdf.core.ui.component.PhotoView
import com.paperloom.pdf.core.ui.component.PhotoViewDefaults
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.ReorderableGridAutoScroll
import com.paperloom.pdf.core.ui.component.ReorderableGridCallbacks
import com.paperloom.pdf.core.ui.component.ReorderableGridDefaults
import com.paperloom.pdf.core.ui.component.rememberReorderableGridState
import com.paperloom.pdf.core.ui.component.reorderableGridHandle
import com.paperloom.pdf.core.ui.component.reorderableGridItem
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.system.PaperloomDialogBars
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.create.R
import com.paperloom.pdf.feature.tools.create.common.PictureEditActions
import com.paperloom.pdf.feature.tools.create.common.PictureEditDialog
import com.paperloom.pdf.feature.tools.create.common.PictureItem
import com.paperloom.pdf.feature.tools.create.common.SettingRow
import com.paperloom.pdf.feature.tools.create.common.rememberDocumentScanner
import kotlinx.coroutines.launch
import com.paperloom.pdf.core.ui.R as UiR

/** Reorder grid columns. */
private const val REORDER_COLUMNS = 3

/**
 * Scan destination.
 *
 * @param onBack leaves the flow.
 * @param onStart "Done": `:app` starts Processing with no files and the `ToolOptions.Scan`.
 * @param onOcrLocked opens Pro plans when the switch requires Pro.
 * @param onOpenImagesToPdf the E60 fallback: replace this flow with Images to PDF.
 * @param viewModel injected by Hilt.
 */
@Composable
fun ScanScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    onOpenImagesToPdf: () -> Unit,
    viewModel: ScanViewModel = hiltViewModel(),
    onOcrLocked: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scanner = rememberDocumentScanner(
        onPages = { viewModel.onEvent(ScanEvent.ScannerPages(it)) },
        onCancelled = { viewModel.onEvent(ScanEvent.ScannerCancelled) },
        onUnavailable = { viewModel.onEvent(ScanEvent.ScannerUnavailable) }
    )
    // Back on Scan review asks before throwing pages away (the ViewModel decides).
    BackHandler(enabled = state.phase == ScanPhase.Review) { viewModel.onEvent(ScanEvent.Back) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ScanEffect.LaunchScanner -> scanner.scan(effect.pageLimit)
            ScanEffect.Leave -> onBack()
            ScanEffect.OpenImagesToPdf -> onOpenImagesToPdf()
            ScanEffect.OcrLocked -> onOcrLocked()
            is ScanEffect.ShowMessage -> {
                val message = effect.message.asString(context)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }
            is ScanEffect.Start -> onStart(ToolId.Scan, emptyList(), effect.options)
        }
    }
    ScanContent(state = state, onEvent = viewModel::onEvent, snackbarHostState = snackbarHostState)
}

/**
 * Stateless Scan layout (always dark, like the canvas).
 *
 * @param state what to show.
 * @param onEvent every tap, drag and choice.
 * @param modifier position; fills the screen.
 * @param snackbarHostState host for notes ("Scanner unavailable" after pages exist), or null.
 */
@Composable
fun ScanContent(
    state: ScanUiState,
    onEvent: (ScanEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null
) {
    PaperloomTheme(darkTheme = true) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(PaperloomTheme.colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (state.phase) {
                ScanPhase.Scanning -> Text(
                    text = stringResource(R.string.scan_opening),
                    style = PaperloomTheme.typography.bodyMedium,
                    color = PaperloomTheme.colors.contentMuted,
                    modifier = Modifier.align(Alignment.Center)
                )
                ScanPhase.Unavailable -> UnavailableContent(state = state, onEvent = onEvent)
                ScanPhase.Review -> ReviewContent(state = state, onEvent = onEvent)
            }
            snackbarHostState?.let {
                AppSnackbarHost(hostState = it, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
        ScanDialogs(state = state, onEvent = onEvent)
    }
}

/** E60: back arrow and the catalogue message with "Make a PDF from photos". */
@Composable
private fun UnavailableContent(state: ScanUiState, onEvent: (ScanEvent) -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.scan_back),
            onClick = { onEvent(ScanEvent.ErrorAction(UiAction.Cancel)) },
            modifier = Modifier.padding(PaperloomTheme.spacing.xs)
        )
        state.unavailable?.let { message ->
            ErrorView(
                message = message,
                onAction = { onEvent(ScanEvent.ErrorAction(it)) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}

/** Scan review: top row, page, thumbnails, filters, settings, actions. */
@Composable
private fun ReviewContent(state: ScanUiState, onEvent: (ScanEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Column(modifier = Modifier.fillMaxSize()) {
        ReviewTopBar(state = state, onEvent = onEvent)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.sm),
            contentAlignment = Alignment.Center
        ) {
            state.currentPage?.let { item ->
                PhotoView(
                    model = item.page.uri,
                    contentDescription = stringResource(
                        R.string.scan_page_description,
                        state.current + 1,
                        state.pages.size
                    ),
                    rotation = item.page.rotation,
                    crop = item.page.crop,
                    filter = item.page.filter
                )
            }
        }
        ThumbnailStrip(state = state, onEvent = onEvent)
        FilterRow(
            selected = state.currentPage?.page?.filter ?: ScanFilter.Original,
            item = state.currentPage,
            onEvent = onEvent
        )
        Column(
            modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            SettingRow(
                label = stringResource(R.string.create_page_size),
                options = listOf(
                    stringResource(R.string.create_size_fit),
                    stringResource(R.string.create_size_a4),
                    stringResource(R.string.create_size_letter)
                ),
                selectedIndex = PdfPageSize.entries.indexOf(state.pageSize),
                onSelect = { onEvent(ScanEvent.SetPageSize(PdfPageSize.entries[it])) }
            )
            SettingRow(
                label = stringResource(R.string.create_quality),
                options = listOf(
                    stringResource(R.string.create_quality_original),
                    stringResource(R.string.create_quality_balanced),
                    stringResource(R.string.create_quality_small)
                ),
                selectedIndex = ImageQuality.entries.indexOf(state.quality),
                onSelect = { onEvent(ScanEvent.SetQuality(ImageQuality.entries[it])) }
            )
            AppSwitch(
                checked = state.searchable,
                onCheckedChange = { onEvent(ScanEvent.SetSearchable(it)) },
                label = stringResource(R.string.scan_searchable)
            )
        }
        ActionRow(state = state, onEvent = onEvent)
    }
}

/** Back · name and page count (tap to rename) · Done pill. */
@Composable
private fun ReviewTopBar(state: ScanUiState, onEvent: (ScanEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xs, vertical = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.scan_back),
            onClick = { onEvent(ScanEvent.Back) }
        )
        val renameLabel = stringResource(R.string.scan_rename_action)
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
                .debouncedClickable(onClickLabel = renameLabel, role = Role.Button) {
                    onEvent(ScanEvent.StartRename)
                },
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = state.name,
                style = PaperloomTheme.typography.titleMedium,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = state.subtitle.asString(),
                style = PaperloomTheme.typography.bodySmall,
                color = colors.contentMuted,
                maxLines = 1
            )
        }
        PrimaryButton(
            text = stringResource(R.string.scan_done),
            onClick = { onEvent(ScanEvent.Done) },
            enabled = state.canFinish,
            gradient = state.tool.group.gradient,
            modifier = Modifier.widthIn(min = PaperloomTheme.spacing.minTouchTarget * 2)
        )
    }
}

/** Page thumbnails (tap to show) and "+" (scan more). */
@Composable
private fun ThumbnailStrip(state: ScanUiState, onEvent: (ScanEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(state.pages, key = { _, item -> item.key }) { index, item ->
            Thumbnail(
                item = item,
                selected = index == state.current,
                description = stringResource(R.string.scan_page_description, index + 1, state.pages.size),
                onClick = { onEvent(ScanEvent.SelectPage(index)) }
            )
        }
        if (state.canAddMore) {
            item(key = "add") { AddThumbnail(onClick = { onEvent(ScanEvent.AddPages) }) }
        }
    }
}

/** One page thumbnail; the shown page has a primary outline. */
@Composable
private fun Thumbnail(item: PictureItem, selected: Boolean, description: String, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(
                width = PaperloomTheme.spacing.minTouchTarget + PaperloomTheme.spacing.xs,
                height = PaperloomTheme.spacing.minTouchTarget + PaperloomTheme.spacing.md
            )
            .pressScale(interaction)
            .semantics { this.selected = selected }
            .debouncedClickable(role = Role.Tab, interactionSource = interaction, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(sizes.scanThumbWidth, sizes.scanThumbHeight)
                .clip(shape)
                .background(colors.surfaceVariant)
                .border(
                    if (selected) sizes.borderSelected else sizes.border,
                    if (selected) colors.primary else colors.outlineSubtle,
                    shape
                ),
            contentAlignment = Alignment.Center
        ) {
            PhotoView(
                model = item.page.uri,
                contentDescription = description,
                rotation = item.page.rotation,
                crop = item.page.crop,
                filter = item.page.filter,
                maxPixels = PhotoViewDefaults.THUMBNAIL_PIXELS
            )
        }
    }
}

/** "+" at the end of the strip. */
@Composable
private fun AddThumbnail(onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(
                width = PaperloomTheme.spacing.minTouchTarget + PaperloomTheme.spacing.xs,
                height = PaperloomTheme.spacing.minTouchTarget + PaperloomTheme.spacing.md
            )
            .pressScale(interaction)
            .debouncedClickable(
                onClickLabel = stringResource(R.string.scan_add_pages),
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(sizes.scanThumbWidth, sizes.scanThumbHeight)
                .clip(shape)
                .border(sizes.border, colors.outline, shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_add),
                contentDescription = stringResource(R.string.scan_add_pages),
                tint = colors.content,
                modifier = Modifier.size(sizes.icon)
            )
        }
    }
}

/** The five filters, each previewed on the current page. */
@Composable
private fun FilterRow(selected: ScanFilter, item: PictureItem?, onEvent: (ScanEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = spacing.md, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        ScanFilter.entries.forEach { filter ->
            FilterPreview(
                filter = filter,
                label = stringResource(filter.label),
                selected = filter == selected,
                item = item,
                onClick = { onEvent(ScanEvent.SetFilter(filter)) }
            )
        }
    }
}

/** A filter's name (strings.xml). */
private val ScanFilter.label: Int
    get() = when (this) {
        ScanFilter.Original -> R.string.scan_filter_original
        ScanFilter.Auto -> R.string.scan_filter_auto
        ScanFilter.BlackWhite -> R.string.scan_filter_bw
        ScanFilter.Gray -> R.string.scan_filter_gray
        ScanFilter.Magic -> R.string.scan_filter_magic
    }

/** One filter: a small preview of the page with that filter, and its name. */
@Composable
private fun FilterPreview(
    filter: ScanFilter,
    label: String,
    selected: Boolean,
    item: PictureItem?,
    onClick: () -> Unit
) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .widthIn(min = PaperloomTheme.spacing.minTouchTarget)
            .pressScale(interaction)
            .semantics { this.selected = selected }
            .debouncedClickable(role = Role.RadioButton, interactionSource = interaction, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)
    ) {
        Box(
            modifier = Modifier
                .size(sizes.scanFilterPreview)
                .clip(shape)
                .background(colors.surfaceVariant)
                .border(
                    if (selected) sizes.borderSelected else sizes.border,
                    if (selected) colors.primary else colors.outlineSubtle,
                    shape
                ),
            contentAlignment = Alignment.Center
        ) {
            item?.let {
                PhotoView(
                    model = it.page.uri,
                    contentDescription = null,
                    rotation = it.page.rotation,
                    crop = it.page.crop,
                    filter = filter,
                    maxPixels = PhotoViewDefaults.THUMBNAIL_PIXELS
                )
            }
        }
        Text(
            text = label,
            style = PaperloomTheme.typography.labelSmall,
            color = if (selected) colors.primary else colors.contentMuted
        )
    }
}

/** Rotate · Crop · Retake · Reorder · Delete. */
@Composable
private fun ActionRow(state: ScanUiState, onEvent: (ScanEvent) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PaperloomTheme.spacing.xs, vertical = PaperloomTheme.spacing.xs),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ActionItem(painterResource(UiR.drawable.ic_tool_rotate), stringResource(R.string.scan_action_rotate)) {
            onEvent(ScanEvent.Rotate)
        }
        ActionItem(painterResource(UiR.drawable.ic_tool_crop), stringResource(R.string.scan_action_crop)) {
            onEvent(ScanEvent.Crop)
        }
        ActionItem(painterResource(R.drawable.ic_retake), stringResource(R.string.scan_action_retake)) {
            onEvent(ScanEvent.Retake)
        }
        ActionItem(
            painterResource(R.drawable.ic_reorder),
            stringResource(R.string.scan_action_reorder),
            enabled = state.pages.size > 1
        ) { onEvent(ScanEvent.OpenReorder) }
        ActionItem(
            painterResource(R.drawable.ic_delete),
            stringResource(R.string.scan_action_delete),
            enabled = state.canDelete
        ) { onEvent(ScanEvent.Delete) }
    }
}

/** Icon over a label, one 48 dp target. */
@Composable
private fun ActionItem(icon: Painter, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val tint = if (enabled) colors.content else colors.contentSubtle
    Column(
        modifier = Modifier
            .widthIn(min = PaperloomTheme.spacing.minTouchTarget)
            .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
            .pressScale(interaction)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            )
            .padding(PaperloomTheme.spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs, Alignment.CenterVertically)
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(PaperloomTheme.sizes.icon)
        )
        Text(text = label, style = PaperloomTheme.typography.labelSmall, color = tint)
    }
}

/** Rename, discard, crop / rotate editor and the reorder grid. */
@Composable
private fun ScanDialogs(state: ScanUiState, onEvent: (ScanEvent) -> Unit) {
    state.rename?.let { rename ->
        FileNameDialog(
            title = stringResource(R.string.scan_rename_title),
            value = rename.text,
            onValueChange = { onEvent(ScanEvent.RenameChanged(it)) },
            confirmText = stringResource(R.string.scan_rename_confirm),
            onConfirm = { onEvent(ScanEvent.RenameConfirm) },
            onDismissRequest = { onEvent(ScanEvent.RenameDismiss) },
            error = rename.error,
            shakeTrigger = rename.shakeTrigger
        )
    }
    if (state.confirmDiscard) {
        AppDialog(
            title = stringResource(R.string.scan_discard_title),
            body = stringResource(R.string.scan_discard_body),
            confirmText = stringResource(R.string.scan_discard_confirm),
            onConfirm = { onEvent(ScanEvent.DiscardConfirm) },
            onDismissRequest = { onEvent(ScanEvent.DiscardDismiss) },
            dismissText = stringResource(R.string.scan_discard_keep),
            destructive = true
        )
    }
    state.editing?.let { edit ->
        PictureEditDialog(
            edit = edit,
            actions = PictureEditActions(
                onRotateLeft = { onEvent(ScanEvent.EditRotateLeft) },
                onRotateRight = { onEvent(ScanEvent.EditRotateRight) },
                onCropChange = { onEvent(ScanEvent.EditCrop(it)) },
                onResetCrop = { onEvent(ScanEvent.EditResetCrop) },
                onDone = { onEvent(ScanEvent.EditDone) },
                onCancel = { onEvent(ScanEvent.EditCancel) }
            )
        )
    }
    if (state.reordering) {
        Dialog(
            onDismissRequest = { onEvent(ScanEvent.CloseReorder) },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            PaperloomDialogBars()
            ReorderContent(state = state, onEvent = onEvent)
        }
    }
}

/** Full-screen grid of numbered pages: hold and drag to reorder. */
@Composable
private fun ReorderContent(state: ScanUiState, onEvent: (ScanEvent) -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val reduced = PaperloomTheme.motion.reduced
    val gridState = rememberLazyGridState()
    val reorder = rememberReorderableGridState(
        gridState,
        ReorderableGridCallbacks(onMove = { from, to -> onEvent(ScanEvent.Move(from, to)) })
    )
    ReorderableGridAutoScroll(reorder, gridState)
    val moveEarlier = stringResource(R.string.create_move_earlier)
    val moveLater = stringResource(R.string.create_move_later)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = spacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.scan_reorder_title),
                    style = PaperloomTheme.typography.titleMedium,
                    color = colors.content,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.scan_reorder_hint),
                    style = PaperloomTheme.typography.bodySmall,
                    color = colors.contentMuted
                )
            }
            AppTextButton(text = stringResource(R.string.scan_done), onClick = { onEvent(ScanEvent.CloseReorder) })
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(REORDER_COLUMNS),
            state = gridState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            itemsIndexed(state.pages, key = { _, item -> item.key }) { index, item ->
                val count = state.pages.size
                val actions = buildList {
                    if (index > 0) add(moveEarlier to { onEvent(ScanEvent.Move(index, index - 1)) })
                    if (index < count - 1) add(moveLater to { onEvent(ScanEvent.Move(index, index + 1)) })
                }
                NumberedImageTile(
                    model = item.page.uri,
                    number = index + 1,
                    contentDescription = stringResource(R.string.scan_page_description, index + 1, count),
                    onClick = { onEvent(ScanEvent.SelectPage(index)) },
                    modifier = Modifier
                        .reorderableGridItem(
                            reorder,
                            item.key,
                            liftedScale = if (reduced) 1f else ReorderableGridDefaults.LIFTED_SCALE,
                            liftedTilt = if (reduced) 0f else ReorderableGridDefaults.LIFTED_TILT
                        )
                        .reorderableGridHandle(reorder, item.key),
                    rotation = item.page.rotation,
                    crop = item.page.crop,
                    filter = item.page.filter,
                    badgeGradient = state.tool.group.gradient,
                    accessibilityActions = actions
                )
            }
        }
    }
}

@Preview
@Composable
private fun ScanReviewPreview() {
    ScanContent(
        state = ScanUiState(
            tool = ToolRegistry[ToolId.Scan],
            phase = ScanPhase.Review,
            pages = List(3) { PictureItem(key = it.toLong(), page = ImagePage(uri = "")) },
            name = "Scan_2026-12-04_18-42"
        ),
        onEvent = {}
    )
}

@Preview
@Composable
private fun ScanUnavailablePreview() {
    ScanContent(
        state = ScanUiState(
            tool = ToolRegistry[ToolId.Scan],
            phase = ScanPhase.Unavailable,
            unavailable = AppError.ScannerUnavailable().toUiMessage()
        ),
        onEvent = {}
    )
}
