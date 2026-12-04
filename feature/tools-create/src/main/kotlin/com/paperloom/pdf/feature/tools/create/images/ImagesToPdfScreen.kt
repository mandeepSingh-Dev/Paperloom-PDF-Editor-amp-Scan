/**
 * The Images to PDF screen (`feature:tools-create`, P10.1, canvas `ImagesToPdf`).
 *
 * [ImagesToPdfScreen] is the NavHost entry (ViewModel, Photo Picker launcher, effects);
 * [ImagesToPdfContent] is the stateless layout on kit `ToolScaffold` (no file card: this tool
 * starts from pictures, not a PDF): "Images to PDF" with the hint "Hold and drag to reorder. Tap to
 * crop or rotate.", a 3-column grid of kit `NumberedImageTile`s (order badge in the group gradient,
 * ✕, long-press drag via the kit's reorderable grid, TalkBack "Move earlier / later"), the dashed
 * "Add" tile, a card with Page size / Margin / Quality segmented controls, the summary line and the
 * sticky "Create PDF" button. A tapped tile opens the shared crop / rotate editor.
 *
 * Differences from the canvas: no "Date taken" sort chip (Photo Picker results carry no reliable
 * capture date; pictures keep the order they were picked in and can be dragged), and the summary
 * line sits at the end of the grid instead of above the button.
 */
package com.paperloom.pdf.feature.tools.create.images

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.ImageQuality
import com.paperloom.pdf.core.model.tool.PageMargin
import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.NumberedImageTile
import com.paperloom.pdf.core.ui.component.ReorderableGridAutoScroll
import com.paperloom.pdf.core.ui.component.ReorderableGridCallbacks
import com.paperloom.pdf.core.ui.component.ReorderableGridDefaults
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.component.rememberReorderableGridState
import com.paperloom.pdf.core.ui.component.reorderableGridHandle
import com.paperloom.pdf.core.ui.component.reorderableGridItem
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.create.R
import com.paperloom.pdf.feature.tools.create.common.PictureEditActions
import com.paperloom.pdf.feature.tools.create.common.PictureEditDialog
import com.paperloom.pdf.feature.tools.create.common.PictureItem
import com.paperloom.pdf.feature.tools.create.common.SettingRow
import kotlinx.coroutines.launch
import com.paperloom.pdf.core.ui.R as UiR

/** Grid columns (canvas: 3). */
private const val GRID_COLUMNS = 3

/** Grid key of the "Add" tile (picture keys are Longs, so it never takes part in a drag). */
private const val ADD_KEY = "add"

/** Grid key of the settings card. */
private const val SETTINGS_KEY = "settings"

/** Grid key of the summary line. */
private const val SUMMARY_KEY = "summary"

/**
 * Images to PDF destination.
 *
 * @param onBack leaves the tool.
 * @param onStart "Create PDF": `:app` starts Processing with no files and the options.
 * @param viewModel injected by Hilt.
 */
@Composable
fun ImagesToPdfScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: ImagesToPdfViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Android Photo Picker: images only, no storage permission (BUILD_PLAN P10.1).
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(ImagePage.MAX_PAGES)
    ) { uris -> viewModel.onEvent(ImagesToPdfEvent.PicturesPicked(uris.map { it.toString() })) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ImagesToPdfEffect.OpenPhotoPicker ->
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

            is ImagesToPdfEffect.ShowMessage -> {
                val message = effect.message.asString(context)
                scope.launch { snackbarHostState.showSnackbar(message) }
            }

            is ImagesToPdfEffect.Start -> onStart(ToolId.ImagesToPdf, emptyList(), effect.options)
        }
    }
    ImagesToPdfContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        snackbarHostState = snackbarHostState
    )
}

/**
 * Stateless Images to PDF layout.
 *
 * @param state what to show.
 * @param onEvent every tap, drag and choice.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 * @param snackbarHostState host for "Up to 50 images" and similar notes, or null.
 */
@Composable
fun ImagesToPdfContent(
    state: ImagesToPdfUiState,
    onEvent: (ImagesToPdfEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null
) {
    ToolScaffold(
        title = stringResource(R.string.images_title),
        onBack = onBack,
        cta = ToolCta(
            text = state.ctaText.asString(),
            enabled = state.canStart,
            loading = state.isStarting,
            disabledReason = state.disabledReason?.asString()
        ),
        onCta = { onEvent(ImagesToPdfEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        subtitle = stringResource(R.string.images_hint),
        snackbarHostState = snackbarHostState,
        scrollable = false
    ) {
        PictureGrid(state = state, onEvent = onEvent, modifier = Modifier.fillMaxSize())
    }
    state.editing?.let { edit ->
        PictureEditDialog(
            edit = edit,
            actions = PictureEditActions(
                onRotateLeft = { onEvent(ImagesToPdfEvent.EditRotateLeft) },
                onRotateRight = { onEvent(ImagesToPdfEvent.EditRotateRight) },
                onCropChange = { onEvent(ImagesToPdfEvent.EditCrop(it)) },
                onResetCrop = { onEvent(ImagesToPdfEvent.EditResetCrop) },
                onDone = { onEvent(ImagesToPdfEvent.EditDone) },
                onCancel = { onEvent(ImagesToPdfEvent.EditCancel) }
            )
        )
    }
}

/** The pictures, the Add tile, the settings card and the summary, in one lazy grid. */
@Composable
private fun PictureGrid(
    state: ImagesToPdfUiState,
    onEvent: (ImagesToPdfEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val reduced = PaperloomTheme.motion.reduced
    val gridState = rememberLazyGridState()
    val reorder = rememberReorderableGridState(
        gridState,
        ReorderableGridCallbacks(onMove = { from, to -> onEvent(ImagesToPdfEvent.Move(from, to)) })
    )
    ReorderableGridAutoScroll(reorder, gridState)
    val gradient = state.tool.group.gradient
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        state = gridState,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm - spacing.xxs / 2),
        verticalArrangement = Arrangement.spacedBy(spacing.sm - spacing.xxs / 2)
    ) {
        itemsIndexed(state.pictures, key = { _, item -> item.key }) { index, item ->
            PictureTile(
                item = item,
                index = index,
                count = state.pictures.size,
                onEvent = onEvent,
                modifier = Modifier
                    .reorderableGridItem(
                        reorder,
                        item.key,
                        liftedScale = if (reduced) 1f else ReorderableGridDefaults.LIFTED_SCALE,
                        liftedTilt = if (reduced) 0f else ReorderableGridDefaults.LIFTED_TILT
                    )
                    .reorderableGridHandle(reorder, item.key),
                badgeGradient = gradient
            )
        }
        if (state.canAddMore) {
            item(key = ADD_KEY) { AddTile(onClick = { onEvent(ImagesToPdfEvent.AddPictures) }) }
        }
        item(key = SETTINGS_KEY, span = { GridItemSpan(maxLineSpan) }) {
            SettingsCard(state = state, onEvent = onEvent, modifier = Modifier.padding(top = spacing.xs))
        }
        state.summary?.let { summary ->
            item(key = SUMMARY_KEY, span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = summary.asString(),
                    style = PaperloomTheme.typography.bodySmall,
                    color = PaperloomTheme.colors.contentMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.xs)
                )
            }
        }
    }
}

/** One picture: tap edits, ✕ removes, TalkBack can move it. */
@Composable
private fun PictureTile(
    item: PictureItem,
    index: Int,
    count: Int,
    onEvent: (ImagesToPdfEvent) -> Unit,
    badgeGradient: GradientPair,
    modifier: Modifier = Modifier
) {
    val moveEarlier = stringResource(R.string.create_move_earlier)
    val moveLater = stringResource(R.string.create_move_later)
    val actions = buildList {
        if (index > 0) add(moveEarlier to { onEvent(ImagesToPdfEvent.Move(index, index - 1)) })
        if (index < count - 1) add(moveLater to { onEvent(ImagesToPdfEvent.Move(index, index + 1)) })
    }
    NumberedImageTile(
        model = item.page.uri,
        number = index + 1,
        contentDescription = stringResource(R.string.images_tile_description, index + 1, count),
        onClick = { onEvent(ImagesToPdfEvent.Edit(item.key)) },
        modifier = modifier,
        rotation = item.page.rotation,
        crop = item.page.crop,
        badgeGradient = badgeGradient,
        onRemove = { onEvent(ImagesToPdfEvent.Remove(item.key)) },
        removeLabel = stringResource(R.string.images_remove),
        accessibilityActions = actions
    )
}

/** The dashed "Add" tile (canvas: soft tint, dashed outline in the group colour, + and "Add"). */
@Composable
private fun AddTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val interaction = remember { MutableInteractionSource() }
    val tint = PaperloomTheme.gradients.tintFor(ToolCategory.CreateConvert)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(sizes.imageTileHeight)
            .pressScale(interaction)
            .clip(shape)
            .background(tint.container.linear())
            .border(sizes.border * 2, tint.ink.copy(alpha = ADD_BORDER_ALPHA), shape)
            .debouncedClickable(role = Role.Button, interactionSource = interaction, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(UiR.drawable.ic_add),
            contentDescription = null,
            tint = tint.ink,
            modifier = Modifier.size(sizes.icon)
        )
        Text(
            text = stringResource(R.string.images_add),
            style = PaperloomTheme.typography.labelMedium,
            color = tint.ink
        )
    }
}

/** Soft outline of the Add tile (canvas: dashed light blue). */
private const val ADD_BORDER_ALPHA = 0.45f

/** Page size, Margin and Quality (canvas: one white card, three segmented controls). */
@Composable
private fun SettingsCard(
    state: ImagesToPdfUiState,
    onEvent: (ImagesToPdfEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
            .padding(spacing.sm + spacing.xxs / 2),
        verticalArrangement = Arrangement.spacedBy(spacing.sm + spacing.xxs / 2)
    ) {
        SettingRow(
            label = stringResource(R.string.create_page_size),
            options = listOf(
                stringResource(R.string.create_size_fit),
                stringResource(R.string.create_size_a4),
                stringResource(R.string.create_size_letter)
            ),
            selectedIndex = PdfPageSize.entries.indexOf(state.pageSize),
            onSelect = { onEvent(ImagesToPdfEvent.SetPageSize(PdfPageSize.entries[it])) }
        )
        SettingRow(
            label = stringResource(R.string.images_margin),
            options = listOf(
                stringResource(R.string.images_margin_none),
                stringResource(R.string.images_margin_small),
                stringResource(R.string.images_margin_large)
            ),
            selectedIndex = PageMargin.entries.indexOf(state.margin),
            onSelect = { onEvent(ImagesToPdfEvent.SetMargin(PageMargin.entries[it])) },
            enabled = state.marginEnabled
        )
        SettingRow(
            label = stringResource(R.string.create_quality),
            options = listOf(
                stringResource(R.string.create_quality_original),
                stringResource(R.string.create_quality_balanced),
                stringResource(R.string.create_quality_small)
            ),
            selectedIndex = ImageQuality.entries.indexOf(state.quality),
            onSelect = { onEvent(ImagesToPdfEvent.SetQuality(ImageQuality.entries[it])) }
        )
    }
}

@PreviewLightDark
@Composable
private fun ImagesToPdfEmptyPreview() {
    PaperloomTheme {
        ImagesToPdfContent(
            state = ImagesToPdfUiState(tool = ToolRegistry[ToolId.ImagesToPdf]),
            onEvent = {},
            onBack = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun ImagesToPdfFilledPreview() {
    val pictures = List(5) { PictureItem(key = it.toLong(), page = ImagePage(uri = "")) }
    PaperloomTheme {
        ImagesToPdfContent(
            state = ImagesToPdfUiState(
                tool = ToolRegistry[ToolId.ImagesToPdf],
                pictures = pictures,
                sizes = pictures.associate { it.key to PREVIEW_PHOTO_BYTES }
            ),
            onEvent = {},
            onBack = {}
        )
    }
}

/** A typical phone photo's size, for the preview's estimate. */
private const val PREVIEW_PHOTO_BYTES = 2_000_000L
