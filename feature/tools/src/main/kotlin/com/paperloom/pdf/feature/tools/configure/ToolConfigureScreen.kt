/**
 * The generic configure screen (`feature:tools`, P7.4; layout from canvas `Merge`, `Compress`).
 *
 * [ToolConfigureScreen] is the NavHost entry (ViewModel + effects); [ToolConfigureContent] is the
 * stateless layout: `ToolScaffold` with the tool's title and group glow, the selected-file card
 * with "Change", a skeleton while details load, the inline validation line and the sticky button
 * (disabled with "… comes in a later update." for unbuilt tools).
 */
package com.paperloom.pdf.feature.tools.configure

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.component.SelectedFileInfo
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R

/**
 * Configure destination.
 *
 * @param onBack leaves the tool.
 * @param onChangeFiles "Change": back to the picker with the current files.
 * @param onStart the button on a built tool: start Processing (P7.5).
 * @param viewModel injected by Hilt; reads the tool and files from the route.
 */
@Composable
fun ToolConfigureScreen(
    onBack: () -> Unit,
    onChangeFiles: (ToolId, List<PdfDocumentRef>) -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>) -> Unit,
    viewModel: ToolConfigureViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ToolConfigureEffect.Start -> onStart(effect.tool, effect.files)
            is ToolConfigureEffect.ChangeFiles -> onChangeFiles(effect.tool, effect.files)
        }
    }
    ToolConfigureContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless configure layout.
 *
 * @param state what to show.
 * @param onEvent button and "Change" taps.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 */
@Composable
fun ToolConfigureContent(
    state: ToolConfigureUiState,
    onEvent: (ToolConfigureEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toolName = stringResource(state.tool.id.labelRes)
    ToolScaffold(
        title = toolName,
        onBack = onBack,
        cta = ToolCta(
            text = toolName,
            enabled = state.canStart,
            loading = state.isStarting,
            disabledReason = state.disabledReason?.asString()
        ),
        onCta = { onEvent(ToolConfigureEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        subtitle = stringResource(R.string.configure_hint),
        selectedFile = if (state.isLoading) {
            null
        } else {
            SelectedFileInfo(
                name = state.cardTitle.asString(),
                details = state.cardDetails.asString(),
                thumbnail = state.thumbnail
            )
        },
        onChangeFile = if (state.tool.takesFiles) ({ onEvent(ToolConfigureEvent.ChangeFiles) }) else null,
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger
    ) {
        if (state.isLoading) SkeletonLoader(rowCount = 1)
    }
}
