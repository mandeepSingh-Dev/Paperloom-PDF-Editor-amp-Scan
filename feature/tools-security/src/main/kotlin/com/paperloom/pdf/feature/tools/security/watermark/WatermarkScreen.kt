/**
 * The Watermark screen (`feature:tools-security`, P12.4, session 12D, canvas `Watermark`).
 *
 * [WatermarkScreen] is the NavHost entry (ViewModel, Photo Picker, effects); [WatermarkContent] is the
 * stateless layout on kit `ToolScaffold` (pick → **configure** → process → result): "Watermark" with
 * "Page 1 of 8" under it, the live preview pages ([WatermarkPreview]), the settings ([WatermarkOptions]) and the
 * sticky "Add to all 8 pages" button. A file that can't be read shows the kit `ErrorView`; loading shows the kit
 * `SkeletonLoader`.
 */
package com.paperloom.pdf.feature.tools.security.watermark

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.common.SecurityToolFile

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 4

/**
 * Watermark destination.
 *
 * @param onBack leaves the tool (back to the picker); also used after a load error's "Choose another file".
 * @param onStart the button: `:app` starts Processing with the file and the options.
 * @param viewModel injected by Hilt; reads the file from the route.
 */
@Composable
fun WatermarkScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: WatermarkViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onEvent(WatermarkEvent.ImagePicked(uri?.toString()))
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is WatermarkEffect.Start -> onStart(ToolId.Watermark, listOf(effect.file), effect.options)
            WatermarkEffect.PickImage ->
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            WatermarkEffect.Back -> onBack()
        }
    }
    WatermarkContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless Watermark layout.
 *
 * @param state what to show.
 * @param onEvent every tap.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 */
@Composable
fun WatermarkContent(
    state: WatermarkUiState,
    onEvent: (WatermarkEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState { state.pageCount }
    // Resources live in the UI: the chosen preset's words are resolved here and sent with Start.
    val presetText = state.preset?.let { stringResource(it.stampRes) }.orEmpty()
    val markText = if (state.preset == null) state.customText else presetText
    val pageOf = if (state.pageCount > 0) {
        stringResource(R.string.watermark_page_of, pagerState.currentPage + 1, state.pageCount)
    } else {
        null
    }
    ToolScaffold(
        title = stringResource(R.string.watermark_title),
        onBack = onBack,
        cta = ToolCta(text = state.ctaText.asString(), enabled = state.canStart, loading = state.isStarting),
        onCta = { onEvent(WatermarkEvent.Start(presetText)) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        subtitle = pageOf,
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger
    ) {
        when {
            state.loadError != null -> ErrorView(
                message = state.loadError,
                onAction = { onEvent(WatermarkEvent.ErrorAction(it)) },
                modifier = Modifier.fillMaxWidth()
            )

            state.isLoading -> SkeletonLoader(rowCount = SKELETON_ROWS)

            else -> {
                WatermarkPreview(state = state, markText = markText, pagerState = pagerState)
                WatermarkOptions(state = state, onEvent = onEvent)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun WatermarkContentPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            val ref = PdfDocumentRef("file:///preview.pdf")
            WatermarkContent(
                state = WatermarkUiState(
                    tool = ToolRegistry[ToolId.Watermark],
                    ref = ref,
                    file = SecurityToolFile(ref, "Offer_Letter.pdf", 1_200_000),
                    pageSizes = List(8) { PageSize(595f, 842f) }
                ),
                onEvent = {},
                onBack = {}
            )
        }
    }
}
