/**
 * The Blank PDF screen (`feature:tools-create`, P10.2, opened from the Home Create sheet).
 *
 * [BlankPdfScreen] is the NavHost entry; [BlankPdfContent] is the stateless layout on kit
 * `ToolScaffold` with no file card: a settings card with Page size (A4 / Letter), Orientation
 * (Portrait / Landscape) and a 1–50 page slider, and the sticky "Create N blank pages" button.
 */
package com.paperloom.pdf.feature.tools.create.blank

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.component.SliderWithValue
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.create.R
import com.paperloom.pdf.feature.tools.create.common.SettingRow
import kotlin.math.roundToInt

/** The two sizes offered (Fit image needs a picture). */
private val BlankSizes = listOf(PdfPageSize.A4, PdfPageSize.Letter)

/**
 * Blank PDF destination.
 *
 * @param onBack leaves the tool.
 * @param onStart the button: `:app` starts Processing with no files and the options.
 * @param viewModel injected by Hilt.
 */
@Composable
fun BlankPdfScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: BlankPdfViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is BlankPdfEffect.Start -> onStart(ToolId.BlankPdf, emptyList(), effect.options)
        }
    }
    BlankPdfContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless Blank PDF layout.
 *
 * @param state what to show.
 * @param onEvent every choice and the button.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 */
@Composable
fun BlankPdfContent(
    state: BlankPdfUiState,
    onEvent: (BlankPdfEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    ToolScaffold(
        title = stringResource(R.string.blank_title),
        onBack = onBack,
        cta = ToolCta(text = state.ctaText.asString()),
        onCta = { onEvent(BlankPdfEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        subtitle = stringResource(R.string.blank_hint)
    ) {
        SettingsGroup {
            Column(
                modifier = Modifier.padding(vertical = PaperloomTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
            ) {
                SettingRow(
                    label = stringResource(R.string.create_page_size),
                    options = listOf(
                        stringResource(R.string.create_size_a4),
                        stringResource(R.string.create_size_letter)
                    ),
                    selectedIndex = BlankSizes.indexOf(state.pageSize).coerceAtLeast(0),
                    onSelect = { onEvent(BlankPdfEvent.SetPageSize(BlankSizes[it])) }
                )
                SettingRow(
                    label = stringResource(R.string.blank_orientation),
                    options = listOf(
                        stringResource(R.string.blank_portrait),
                        stringResource(R.string.blank_landscape)
                    ),
                    selectedIndex = if (state.landscape) 1 else 0,
                    onSelect = { onEvent(BlankPdfEvent.SetLandscape(it == 1)) }
                )
                SliderWithValue(
                    label = stringResource(R.string.blank_pages),
                    value = state.pageCount.toFloat(),
                    valueText = pluralStringResource(R.plurals.blank_pages_value, state.pageCount, state.pageCount),
                    onValueChange = { onEvent(BlankPdfEvent.SetPageCount(it.roundToInt())) },
                    valueRange = 1f..ToolOptions.BLANK_MAX_PAGES.toFloat(),
                    // One stop per whole page between the ends.
                    steps = ToolOptions.BLANK_MAX_PAGES - 2
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BlankPdfPreview() {
    PaperloomTheme {
        BlankPdfContent(
            state = BlankPdfUiState(tool = ToolRegistry[ToolId.BlankPdf], pageCount = 3),
            onEvent = {},
            onBack = {}
        )
    }
}
