/**
 * The Extract pages screen (`feature:tools-pages`, P8.4, canvas `Extract`).
 *
 * [ExtractScreen] is the NavHost entry (ViewModel + effects); [ExtractContent] is the stateless
 * layout on kit `ToolScaffold` (non-scrolling, because the page grid is its own lazy grid):
 * "Extract pages" with "Report.pdf · 12 pages" under it, the quick chips (All · Odd · Even ·
 * Clear), the 4-column grid of kit `SelectablePageTile`s, "4 selected", the range field synced
 * with the grid, the One PDF / One PDF per page switch and the sticky "Extract 4 pages" button.
 * A file that can't be read shows the kit `ErrorView` instead of the grid.
 */
package com.paperloom.pdf.feature.tools.pages.extract

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.PageRangeField
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SelectablePageTile
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.category
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

/** Columns of the page grid (canvas: 4). */
private const val GRID_COLUMNS = 4

/**
 * Extract pages destination.
 *
 * @param onBack leaves the tool (back to the picker); also used after a load error's "Choose
 *   another file".
 * @param onStart the button: `:app` starts Processing with the file and the options.
 * @param viewModel injected by Hilt; reads the file from the route.
 */
@Composable
fun ExtractScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: ExtractViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ExtractEffect.Start -> onStart(ToolId.ExtractPages, listOf(effect.file), effect.options)
            ExtractEffect.Back -> onBack()
        }
    }
    ExtractContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless Extract layout.
 *
 * @param state what to show.
 * @param onEvent every tap, chip and keystroke.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 */
@Composable
fun ExtractContent(
    state: ExtractUiState,
    onEvent: (ExtractEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    ToolScaffold(
        title = stringResource(R.string.extract_title),
        onBack = onBack,
        cta = ToolCta(
            text = state.ctaText.asString(),
            enabled = state.canStart,
            loading = state.isStarting,
            disabledReason = state.disabledReason?.asString()
        ),
        onCta = { onEvent(ExtractEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        subtitle = state.subtitle?.asString(),
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger,
        scrollable = false
    ) {
        val file = state.file
        when {
            state.loadError != null -> ErrorView(
                message = state.loadError,
                onAction = { onEvent(ExtractEvent.ErrorAction(it)) },
                modifier = Modifier.fillMaxWidth()
            )

            file == null -> SkeletonLoader(rowCount = SKELETON_ROWS)

            else -> {
                QuickChips(state = state, onEvent = onEvent)
                PageGrid(state = state, file = file, onEvent = onEvent, modifier = Modifier.weight(1f))
                RangeSection(state = state, onEvent = onEvent)
                SegmentedControl(
                    options = listOf(
                        stringResource(R.string.extract_one_pdf),
                        stringResource(R.string.extract_one_per_page)
                    ),
                    selectedIndex = if (state.onePerPage) 1 else 0,
                    onSelect = { onEvent(ExtractEvent.SetOnePerPage(it == 1)) }
                )
            }
        }
    }
}

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 3

/** All · Odd · Even · Clear; the chip matching the selection is highlighted. */
@Composable
private fun QuickChips(state: ExtractUiState, onEvent: (ExtractEvent) -> Unit) {
    val labels = QuickSelection.entries.map { quick ->
        stringResource(
            when (quick) {
                QuickSelection.All -> R.string.extract_quick_all
                QuickSelection.Odd -> R.string.extract_quick_odd
                QuickSelection.Even -> R.string.extract_quick_even
                QuickSelection.Clear -> R.string.extract_quick_clear
            }
        )
    }
    ChipRow(
        labels = labels,
        selectedIndex = state.activeQuickSelection?.ordinal ?: -1,
        onSelect = { index -> onEvent(ExtractEvent.Quick(QuickSelection.entries[index])) }
    )
}

/** The 4-column page grid; pages render lazily as they scroll in. */
@Composable
private fun PageGrid(
    state: ExtractUiState,
    file: PagesToolFile,
    onEvent: (ExtractEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    LazyVerticalGrid(
        columns = GridCells.Fixed(GRID_COLUMNS),
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        items(items = List(file.pageCount) { it + 1 }, key = { it }) { page ->
            SelectablePageTile(
                // One fixed width (the file thumbnail width) so every visit hits the image cache.
                model = file.page(page - 1, PdfThumbnailRequest.DEFAULT_WIDTH_PX),
                pageNumber = page,
                pageCount = file.pageCount,
                selected = page in state.selected,
                onClick = { onEvent(ExtractEvent.TogglePage(page)) }
            )
        }
    }
}

/** "4 selected" over the range field that mirrors the grid. */
@Composable
private fun RangeSection(state: ExtractUiState, onEvent: (ExtractEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
        SelectedCount(state = state)
        PageRangeField(
            value = state.rangeText,
            onValueChange = { onEvent(ExtractEvent.RangeChanged(it)) },
            pageCount = state.pageCount,
            error = state.rangeError,
            shakeTrigger = state.shakeTrigger,
            onImeAction = { onEvent(ExtractEvent.RangeDone) }
        )
    }
}

/** The "4 selected" pill, right-aligned in the group's pale tint. */
@Composable
private fun SelectedCount(state: ExtractUiState) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(
            text = state.selectedLabel.asString(),
            style = PaperloomTheme.typography.labelMedium,
            color = colors.primaryStrong,
            modifier = Modifier
                .background(
                    PaperloomTheme.gradients.tintFor(state.tool.group.category).container.start,
                    RoundedCornerShape(PaperloomTheme.radii.sm)
                )
                .padding(horizontal = spacing.xs, vertical = spacing.xxs / 2)
        )
    }
}
