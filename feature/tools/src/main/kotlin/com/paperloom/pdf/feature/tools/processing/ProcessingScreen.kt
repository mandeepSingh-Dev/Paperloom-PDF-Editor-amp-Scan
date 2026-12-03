/**
 * The Processing screen (`feature:tools`, P7.5 + P7.8; canvas `Processing`, `ErrorState`).
 *
 * [ProcessingScreen] is the NavHost entry (ViewModel, effects, back handling, the Android 13+
 * notification permission); [ProcessingContent] is the stateless layout, crossfading between:
 * - **Working:** animated mesh background, ✕, big progress ring with the percentage, tool name,
 *   step text ("Working on page 7 of 24"), the step list (done / current / pending), the "you can
 *   leave the app" tip and an outlined Cancel. Cancel and ✕ ask first ("Stop Copy PDF?").
 * - **Failed (P7.8):** the catalogue message in `ErrorView` (title, body, code, Retry / Report …)
 *   with ✕, shaking when it appears.
 * No logic here: every tap becomes a [ProcessingEvent].
 */
package com.paperloom.pdf.feature.tools.processing

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.ProgressRing
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.shareErrorReport
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R
import kotlin.math.roundToInt
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Processing destination.
 *
 * @param onFinished the job succeeded with these outputs: `:app` shows the result (P7.6).
 * @param onLeave cancelled, or closed after a failure: back to the configure step.
 * @param onChangeFiles "Choose another file" on a failure: back to the picker.
 * @param viewModel injected by Hilt; reads the tool and files from the route.
 */
@Composable
fun ProcessingScreen(
    onFinished: (ToolId, List<PdfDocumentRef>) -> Unit,
    onLeave: () -> Unit,
    onChangeFiles: (ToolId, List<PdfDocumentRef>) -> Unit,
    viewModel: ProcessingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ProcessingEffect.Finished -> onFinished(effect.tool, effect.outputs)
            ProcessingEffect.Leave -> onLeave()
            is ProcessingEffect.ChangeFiles -> onChangeFiles(effect.tool, effect.files)
            // False = no app can take the report; the error stays on screen, nothing else to do.
            is ProcessingEffect.ShareReport -> shareErrorReport(context, effect.code)
        }
    }
    RequestNotificationPermission()
    BackHandler { viewModel.onEvent(ProcessingEvent.Close) }
    ProcessingContent(state = state, onEvent = viewModel::onEvent)
}

/**
 * Asks once per screen for the Android 13+ notification permission, so the progress and
 * "finished" notifications can show when the user leaves the app. A refusal is fine: the job
 * still runs, and Android won't show the prompt again after two refusals.
 */
@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!asked && !granted) {
            asked = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/**
 * Stateless Processing layout.
 *
 * @param state what to show.
 * @param onEvent every tap.
 * @param modifier position; fills the screen.
 */
@Composable
fun ProcessingContent(state: ProcessingUiState, onEvent: (ProcessingEvent) -> Unit, modifier: Modifier = Modifier) {
    val failure = (state.phase as? ProcessingPhase.Failed)?.message
    PaperloomCrossfade(targetState = failure, modifier = modifier.fillMaxSize(), label = "processing") { message ->
        if (message == null) {
            WorkingLayout(state = state, onEvent = onEvent)
        } else {
            FailedLayout(message = message, shakeTrigger = state.shakeTrigger, onEvent = onEvent)
        }
    }
    if (state.showCancelDialog) {
        AppDialog(
            title = stringResource(R.string.processing_cancel_title, stringResource(state.tool.id.labelRes)),
            body = stringResource(R.string.processing_cancel_body),
            confirmText = stringResource(R.string.processing_cancel_confirm),
            dismissText = stringResource(R.string.processing_cancel_dismiss),
            onConfirm = { onEvent(ProcessingEvent.CancelConfirmed) },
            onDismissRequest = { onEvent(ProcessingEvent.CancelDismissed) },
            destructive = true
        )
    }
}

/** Canvas `Processing`: mesh, ring, texts, steps, tip, Cancel. */
@Composable
private fun WorkingLayout(state: ProcessingUiState, onEvent: (ProcessingEvent) -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    AnimatedMeshGradient(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs)
        ) {
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_close),
                contentDescription = stringResource(R.string.processing_cd_close),
                onClick = { onEvent(ProcessingEvent.Close) },
                tint = colors.onGradient,
                enabled = !state.isCancelling
            )
            Spacer(modifier = Modifier.weight(1f))
            ProgressHero(fraction = state.fraction, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(modifier = Modifier.height(spacing.lg))
            Text(
                text = stringResource(state.tool.id.labelRes),
                style = PaperloomTheme.typography.headlineMedium,
                color = colors.onGradient,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() }
            )
            Spacer(modifier = Modifier.height(spacing.xs))
            Text(
                text = state.stepText.asString(),
                style = PaperloomTheme.typography.bodyMedium,
                color = colors.onGradient.copy(alpha = Glass.SOFT_TEXT_ALPHA),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            Spacer(modifier = Modifier.height(spacing.lg))
            StepList(steps = state.steps, modifier = Modifier.padding(horizontal = spacing.xs))
            Spacer(modifier = Modifier.weight(1f))
            TipCard()
            Spacer(modifier = Modifier.height(spacing.md))
            SecondaryButton(
                text = stringResource(R.string.processing_cancel),
                onClick = { onEvent(ProcessingEvent.CancelClicked) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isCancelling,
                color = colors.onGradient
            )
        }
    }
}

/** The big ring; the percentage sits in the middle in the gradient's text colour. */
@Composable
private fun ProgressHero(fraction: Float?, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        ProgressRing(progress = fraction, showLabel = false, diameter = PaperloomTheme.sizes.processingRing)
        if (fraction != null) {
            Text(
                text = stringResource(UiR.string.progress_percent, (fraction * PERCENT).roundToInt()),
                style = PaperloomTheme.typography.displayMedium,
                color = PaperloomTheme.colors.onGradient
            )
        }
    }
}

/** "Read file ✓ · Work on pages ● · Save file ○". */
@Composable
private fun StepList(steps: List<Pair<ToolStep, StepStatus>>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        steps.forEach { (step, status) -> StepRow(label = stringResource(step.labelRes), status = status) }
    }
}

@Composable
private fun StepRow(label: String, status: StepStatus) {
    val colors = PaperloomTheme.colors
    val description = stringResource(
        when (status) {
            StepStatus.Done -> R.string.processing_cd_step_done
            StepStatus.Current -> R.string.processing_cd_step_current
            StepStatus.Pending -> R.string.processing_cd_step_pending
        },
        label
    )
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        StepMarker(status)
        Text(
            text = label,
            style = PaperloomTheme.typography.bodyMedium,
            color = if (status == StepStatus.Pending) {
                colors.onGradient.copy(alpha = Glass.MUTED_TEXT_ALPHA)
            } else {
                colors.onGradient
            }
        )
    }
}

/** Green tick, ring with a dot, or an empty ring. */
@Composable
private fun StepMarker(status: StepStatus) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val marker = Modifier.size(sizes.processingStepMarker)
    when (status) {
        StepStatus.Done -> Box(
            modifier = marker.background(colors.success, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(UiR.drawable.ic_check),
                contentDescription = null,
                tint = colors.onGradient,
                modifier = Modifier.size(sizes.processingStepMarker / 2)
            )
        }

        StepStatus.Current -> Box(
            modifier = marker.border(sizes.borderSelected, colors.onGradient, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(sizes.chipDot).background(colors.onGradient, CircleShape))
        }

        StepStatus.Pending -> Box(
            modifier = marker.border(sizes.borderSelected, colors.onGradient.copy(alpha = Glass.TRACK_ALPHA), CircleShape)
        )
    }
}

/** Frosted card: "Tip: you can leave the app. We'll let you know when it's ready." */
@Composable
private fun TipCard() {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    val pro = PaperloomTheme.gradients.pro
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.onGradient.copy(alpha = Glass.FILL_ALPHA), shape)
            .border(PaperloomTheme.sizes.border, colors.onGradient.copy(alpha = Glass.BORDER_ALPHA), shape)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(PaperloomTheme.sizes.processingTipIcon)
                .background(Brush.linearGradient(listOf(pro.start, pro.end)), RoundedCornerShape(PaperloomTheme.radii.md)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_processing_tip),
                contentDescription = null,
                tint = colors.onGradient,
                modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
            )
        }
        Text(
            text = stringResource(R.string.processing_tip),
            style = PaperloomTheme.typography.bodySmall,
            color = colors.onGradient
        )
    }
}

/** Canvas `ErrorState` (tool variant): ✕ and the catalogue message with its actions (P7.8). */
@Composable
private fun FailedLayout(message: UiMessage, shakeTrigger: Int, onEvent: (ProcessingEvent) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperloomTheme.colors.background)
            .systemBarsPadding()
    ) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(R.string.processing_cd_close_error),
            onClick = { onEvent(ProcessingEvent.Close) },
            modifier = Modifier.padding(PaperloomTheme.spacing.xs)
        )
        ErrorView(
            message = message,
            onAction = { onEvent(ProcessingEvent.ErrorAction(it)) },
            modifier = Modifier.align(Alignment.Center),
            shakeTrigger = shakeTrigger
        )
    }
}

/** Ring percentage scale. */
private const val PERCENT = 100

/** Alphas of white-on-mesh elements (same approach as the continue-reading hero, P4K.3). */
private object Glass {
    const val SOFT_TEXT_ALPHA = 0.8f
    const val MUTED_TEXT_ALPHA = 0.6f
    const val TRACK_ALPHA = 0.35f
    const val FILL_ALPHA = 0.1f
    const val BORDER_ALPHA = 0.18f
}
