/**
 * Page Numbers configure screen in feature:tools-security. Uses the shared tool scaffold and result flow.
 */
package com.paperloom.pdf.feature.tools.security.pagenumbers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.security.R

private const val SKELETON_ROWS = 4

/**
 * Connects the Page Numbers route to its configure content.
 *
 * @param onBack returns to the picker.
 * @param onStart opens Processing with the selected document and options.
 * @param modifier positions the screen.
 */
@Composable
internal fun PageNumbersScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel: PageNumbersViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { options ->
        onStart(ToolId.PageNumbers, listOf(state.ref), options)
    }
    PageNumbersContent(state, viewModel::onEvent, onBack, modifier)
}

/** Shows loading, a catalogue error, or the live preview and numbering controls. */
@Composable
private fun PageNumbersContent(
    state: PageNumbersUiState,
    onEvent: (PageNumbersEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = stringResource(R.string.page_numbers_title)
    ToolScaffold(
        title = title,
        onBack = onBack,
        cta = ToolCta(
            text = stringResource(R.string.page_numbers_add),
            enabled = state.canStart,
            loading = state.isStarting
        ),
        onCta = { onEvent(PageNumbersEvent.Start) },
        modifier = modifier,
        gradient = PaperloomTheme.gradients.pageNumbers,
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger
    ) {
        PaperloomCrossfade(targetState = state.loadError to state.pages.isEmpty()) { (error, loading) ->
            when {
                error != null -> ErrorView(
                    message = error,
                    onAction = { if (it == UiAction.Retry) onEvent(PageNumbersEvent.Retry) else onBack() },
                    modifier = Modifier.fillMaxWidth()
                )

                loading -> SkeletonLoader(rowCount = SKELETON_ROWS)

                else -> Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
                    PageNumbersPreview(state = state)
                    PageNumbersControls(state = state, onEvent = onEvent)
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PageNumbersContentPreview() {
    PaperloomTheme {
        PageNumbersContent(
            state = PageNumbersUiState(
                PdfDocumentRef("file:///preview.pdf"),
                List(3) { PageSize(595f, 842f) }
            ),
            onEvent = {},
            onBack = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PageNumbersLoadingPreview() {
    PaperloomTheme {
        PageNumbersContent(
            state = PageNumbersUiState(PdfDocumentRef("file:///preview.pdf")),
            onEvent = {},
            onBack = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PageNumbersErrorPreview() {
    PaperloomTheme {
        PageNumbersContent(
            state = PageNumbersUiState(
                ref = PdfDocumentRef("file:///preview.pdf"),
                loadError = AppError.ToolFailed().toUiMessage()
            ),
            onEvent = {},
            onBack = {}
        )
    }
}
