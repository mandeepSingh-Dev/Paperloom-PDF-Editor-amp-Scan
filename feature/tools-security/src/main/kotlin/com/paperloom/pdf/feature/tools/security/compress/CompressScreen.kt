/**
 * The Compress screen (`feature:tools-security`, P9.1, canvas `Compress`).
 *
 * [CompressScreen] is the NavHost entry (ViewModel + effects); [CompressContent] is the stateless
 * layout on kit `ToolScaffold`: "Compress PDF", the file card ("24 pages", big "24.6 MB"), three
 * kit `OptionCard`s (Light / Balanced "Recommended" / Extreme) with their estimated sizes on the
 * right (shimmering while estimated), "Fit an upload limit" chips (Under 1 / 2 / 5 MB, only those
 * below the file's size), the "Sizes are estimates" note and the sticky "Compress to ~ 8.4 MB"
 * button. A file that can't be read shows the kit `ErrorView` instead.
 */
package com.paperloom.pdf.feature.tools.security.compress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CompressEstimate
import com.paperloom.pdf.core.model.tool.CompressLevel
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.common.SecurityToolFile
import com.paperloom.pdf.feature.tools.security.common.cardInfo

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 3

/**
 * Compress destination.
 *
 * @param onBack leaves the tool (back to the picker); also used after a load error's "Choose
 *   another file".
 * @param onStart the button: `:app` starts Processing with the file and the options.
 * @param viewModel injected by Hilt; reads the file from the route.
 */
@Composable
fun CompressScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: CompressViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is CompressEffect.Start -> onStart(ToolId.Compress, listOf(effect.file), effect.options)
            CompressEffect.Back -> onBack()
        }
    }
    CompressContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless Compress layout.
 *
 * @param state what to show.
 * @param onEvent every tap.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 */
@Composable
fun CompressContent(
    state: CompressUiState,
    onEvent: (CompressEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val file = state.file
    ToolScaffold(
        title = stringResource(R.string.compress_title),
        onBack = onBack,
        cta = ToolCta(text = state.ctaText.asString(), enabled = state.canStart, loading = state.isStarting),
        onCta = { onEvent(CompressEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        selectedFile = file?.let { it.cardInfo(details = state.cardDetails, value = it.size) },
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger
    ) {
        when {
            state.loadError != null -> ErrorView(
                message = state.loadError,
                onAction = { onEvent(CompressEvent.ErrorAction(it)) },
                modifier = Modifier.fillMaxWidth()
            )

            file == null -> SkeletonLoader(rowCount = SKELETON_ROWS)

            else -> {
                LevelCards(state = state, onEvent = onEvent)
                TargetChips(state = state, onEvent = onEvent)
                Text(
                    text = stringResource(R.string.compress_estimates_note),
                    style = PaperloomTheme.typography.bodySmall,
                    color = PaperloomTheme.colors.contentMuted
                )
            }
        }
    }
}

/** Light / Balanced / Extreme with their estimated sizes. */
@Composable
private fun LevelCards(state: CompressUiState, onEvent: (CompressEvent) -> Unit) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        CompressLevel.entries.forEach { level ->
            OptionCard(
                title = stringResource(level.titleRes),
                description = stringResource(level.descriptionRes),
                selected = state.isSelected(level),
                onClick = { onEvent(CompressEvent.SelectLevel(level)) },
                badge = if (level == CompressLevel.Balanced) stringResource(R.string.compress_recommended) else null,
                value = state.estimateText(level)?.asString(),
                valueLoading = state.isEstimating
            )
        }
    }
}

/** "Fit an upload limit" with the chips below the file's size; hidden when none fits. */
@Composable
private fun TargetChips(state: CompressUiState, onEvent: (CompressEvent) -> Unit) {
    val targets = state.targets
    if (targets.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
        Text(
            text = stringResource(R.string.compress_fit_limit),
            style = PaperloomTheme.typography.labelLarge,
            color = PaperloomTheme.colors.content
        )
        ChipRow(
            labels = targets.map { stringResource(R.string.compress_under_mb, it) },
            selectedIndex = targets.indexOf(state.targetMb),
            onSelect = { index -> onEvent(CompressEvent.SelectTarget(targets[index])) }
        )
        if (state.targetMb > 0) {
            Text(
                text = stringResource(R.string.compress_target_hint),
                style = PaperloomTheme.typography.bodySmall,
                color = PaperloomTheme.colors.contentMuted
            )
        }
    }
}

/** Card title of a level. */
private val CompressLevel.titleRes: Int
    get() = when (this) {
        CompressLevel.Light -> R.string.compress_level_light
        CompressLevel.Balanced -> R.string.compress_level_balanced
        CompressLevel.Extreme -> R.string.compress_level_extreme
    }

/** Card description of a level. */
private val CompressLevel.descriptionRes: Int
    get() = when (this) {
        CompressLevel.Light -> R.string.compress_level_light_desc
        CompressLevel.Balanced -> R.string.compress_level_balanced_desc
        CompressLevel.Extreme -> R.string.compress_level_extreme_desc
    }

@PreviewLightDark
@Composable
private fun CompressContentPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            val ref = PdfDocumentRef("file:///preview.pdf")
            CompressContent(
                state = CompressUiState(
                    tool = ToolRegistry[ToolId.Compress],
                    ref = ref,
                    file = SecurityToolFile(ref, "Project_Proposal_v3.pdf", 24_600_000),
                    pageCount = 24,
                    estimate = CompressEstimate(
                        fileBytes = 24_600_000,
                        estimates = mapOf(
                            CompressLevel.Light to 20_100_000L,
                            CompressLevel.Balanced to 8_400_000L,
                            CompressLevel.Extreme to 3_200_000L
                        )
                    )
                ),
                onEvent = {},
                onBack = {}
            )
        }
    }
}
