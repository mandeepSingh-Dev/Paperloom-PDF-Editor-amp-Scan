/**
 * Make Searchable configure screen (feature:tools-create, P15.1). Uses the shared PDF tool scaffold.
 */
package com.paperloom.pdf.feature.tools.create.ocr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.domain.ocr.OcrInspection
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.OcrScript
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.SelectedFileInfo
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory
import com.paperloom.pdf.feature.tools.create.R

/**
 * Hosts Make Searchable for the chosen file.
 *
 * @param onBack closes configuration.
 * @param onStart sends the selected PDF and OCR script to Processing.
 * @param modifier positions the screen.
 */
@Composable
internal fun OcrScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: OcrViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { options -> onStart(ToolId.Ocr, listOf(state.ref), options) }
    OcrContent(state, viewModel::onEvent, onBack, modifier)
}

@Composable
private fun OcrContent(
    state: OcrUiState,
    onEvent: (OcrEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inspection = state.inspection
    val count = inspection?.imageOnlyCount ?: 0
    val error = state.error
    ToolScaffold(
        title = stringResource(R.string.ocr_title),
        onBack = onBack,
        cta = ToolCta(
            text = if (count > 0) pluralStringResource(R.plurals.ocr_run_pages, count, count)
            else stringResource(R.string.ocr_run),
            enabled = count > 0 && !state.starting,
            loading = state.starting
        ),
        onCta = { onEvent(OcrEvent.Start) },
        modifier = modifier,
        gradient = PaperloomTheme.gradients.forCategory(ToolCategory.CreateConvert),
        selectedFile = inspection?.let {
            SelectedFileInfo(
                name = state.name,
                details = stringResource(R.string.ocr_pages_without_text, it.imageOnlyCount, it.pageCount),
                thumbnail = PdfThumbnailRequest(state.ref)
            )
        }
    ) {
        when {
            error != null -> ErrorView(
                message = error,
                onAction = { if (it == UiAction.Retry) onEvent(OcrEvent.Retry) else onBack() },
                modifier = Modifier.fillMaxWidth()
            )

            inspection == null -> SkeletonLoader()
            count == 0 -> Text(
                text = stringResource(R.string.ocr_already_searchable),
                style = PaperloomTheme.typography.bodyLarge,
                color = PaperloomTheme.colors.content
            )

            else -> OcrOptions(state.script, state.starting) { onEvent(OcrEvent.SelectScript(it)) }
        }
    }
}

@Composable
private fun OcrOptions(
    selected: OcrScript,
    starting: Boolean,
    modifier: Modifier = Modifier,
    onSelect: (OcrScript) -> Unit
) {
    val colors = PaperloomTheme.colors
    val typography = PaperloomTheme.typography
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        Text(stringResource(R.string.ocr_script_title), style = typography.titleMedium, color = colors.content)
        OcrScript.entries.forEach { script ->
            OptionCard(
                title = stringResource(if (script == OcrScript.Latin) R.string.ocr_latin else R.string.ocr_devanagari),
                description = stringResource(
                    if (script == OcrScript.Latin) R.string.ocr_latin_description
                    else R.string.ocr_devanagari_description
                ),
                selected = script == selected,
                onClick = { onSelect(script) },
                enabled = !starting
            )
        }
        Text(stringResource(R.string.ocr_pdf_description), style = typography.bodyMedium, color = colors.contentMuted)
    }
}

@PreviewLightDark
@Composable
private fun OcrPreview() {
    PaperloomTheme {
        OcrContent(
            OcrUiState(PdfDocumentRef("file:///preview.pdf"), "Sample.pdf", OcrInspection(4, 3)),
            {},
            {}
        )
    }
}
