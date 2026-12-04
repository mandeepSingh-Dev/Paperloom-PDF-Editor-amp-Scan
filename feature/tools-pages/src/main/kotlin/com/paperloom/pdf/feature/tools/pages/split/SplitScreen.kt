/**
 * The Split screen (`feature:tools-pages`, P8.3, canvas `Split`).
 *
 * [SplitScreen] is the NavHost entry (ViewModel + effects); [SplitContent] is the stateless layout
 * on kit `ToolScaffold` (scrolling): "Split PDF" with "Report.pdf · 12 pages · 5.8 MB" under it,
 * the 2 × 2 mode tiles, the preview strip with cut marks, then per mode the range rows + "Add
 * range", the pages-per-file slider, or the size chips, a helper card, Separate PDFs / One ZIP,
 * the naming line and the sticky "Split into 3 files" button. A file that can't be read shows the
 * kit `ErrorView` instead.
 */
package com.paperloom.pdf.feature.tools.pages.split

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.SliderWithValue
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile
import kotlin.math.roundToInt

/**
 * Split destination.
 *
 * @param onBack leaves the tool (back to the picker); also used after a load error's "Choose
 *   another file".
 * @param onStart the button: `:app` starts Processing with the file and the options.
 * @param viewModel injected by Hilt; reads the file from the route.
 */
@Composable
fun SplitScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: SplitViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SplitEffect.Start -> onStart(ToolId.Split, listOf(effect.file), effect.options)
            SplitEffect.Back -> onBack()
        }
    }
    SplitContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless Split layout.
 *
 * @param state what to show.
 * @param onEvent every tile, cut, row, slider, chip and switch.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 */
@Composable
fun SplitContent(
    state: SplitUiState,
    onEvent: (SplitEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    ToolScaffold(
        title = stringResource(R.string.split_title),
        onBack = onBack,
        cta = ToolCta(
            text = state.ctaText.asString(),
            enabled = state.canStart,
            loading = state.isStarting,
            disabledReason = state.disabledReason?.asString()
        ),
        onCta = { onEvent(SplitEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        subtitle = state.subtitle?.asString(),
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger
    ) {
        val file = state.file
        when {
            state.loadError != null -> ErrorView(
                message = state.loadError,
                onAction = { onEvent(SplitEvent.ErrorAction(it)) },
                modifier = Modifier.fillMaxWidth()
            )

            file == null -> SkeletonLoader(rowCount = SKELETON_ROWS)

            else -> SplitOptions(state = state, file = file, onEvent = onEvent)
        }
    }
}

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 4

/** Everything under the title once the file is read (one column, spaced like the scaffold). */
@Composable
private fun SplitOptions(state: SplitUiState, file: PagesToolFile, onEvent: (SplitEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
        SplitModeGrid(state = state, onEvent = onEvent)
        SplitPreviewStrip(state = state, file = file, onEvent = onEvent)
        ModeSettings(state = state, onEvent = onEvent)
        state.helper?.let { SplitHelperCard(text = it.asString()) }
        SegmentedControl(
            options = listOf(stringResource(R.string.split_output_pdfs), stringResource(R.string.split_output_zip)),
            selectedIndex = if (state.asZip) 1 else 0,
            onSelect = { onEvent(SplitEvent.SetZip(it == 1)) }
        )
        state.namingLine?.let { line ->
            Text(
                text = line.asString(),
                modifier = Modifier.fillMaxWidth(),
                style = PaperloomTheme.typography.bodySmall,
                color = PaperloomTheme.colors.contentMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** The selected mode's own setting: range rows, the pages-per-file slider or the size chips. */
@Composable
private fun ModeSettings(state: SplitUiState, onEvent: (SplitEvent) -> Unit) {
    when (state.choice) {
        SplitChoice.Ranges -> SplitRangeList(state = state, onEvent = onEvent)
        SplitChoice.EveryN -> EveryNSlider(state = state, onEvent = onEvent)
        SplitChoice.BySize -> ChipRow(
            labels = SplitUiState.SIZE_LIMITS_MB.indices.map { SplitUiState.sizeLabel(it).asString() },
            selectedIndex = state.sizeIndex,
            onSelect = { onEvent(SplitEvent.SetSize(it)) }
        )
        SplitChoice.Single -> Unit
    }
}

/** "Pages per file" slider (only when the file has three pages or more; two pages = one choice). */
@Composable
private fun EveryNSlider(state: SplitUiState, onEvent: (SplitEvent) -> Unit) {
    if (state.maxEveryN < 2) return
    val value = state.effectiveEveryN
    SliderWithValue(
        label = stringResource(R.string.split_every_label),
        value = value.toFloat(),
        valueText = UiText.Plural(R.plurals.split_pages, value, listOf(value)).asString(),
        onValueChange = { onEvent(SplitEvent.SetEveryN(it.roundToInt())) },
        valueRange = 1f..state.maxEveryN.toFloat(),
        // Stops on every whole page for short files; long files slide freely (rounded).
        steps = if (state.maxEveryN <= MAX_SLIDER_STOPS) state.maxEveryN - 2 else 0
    )
}

/** Above this many choices the slider has no tick stops (they'd be a solid line). */
private const val MAX_SLIDER_STOPS = 30
