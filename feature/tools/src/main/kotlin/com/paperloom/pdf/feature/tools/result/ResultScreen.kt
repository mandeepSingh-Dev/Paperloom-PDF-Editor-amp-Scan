/**
 * The Result screen (`feature:tools`, P7.6; canvas `Result`).
 *
 * [ResultScreen] is the NavHost entry (ViewModel, effects, snackbars, the Save as sheet of P7.7);
 * [ResultContent] is the stateless layout: a soft animated success glow, ✕, the green tick that
 * pops in, "Done!", the size line ("24.6 MB → 7.9 MB · 68% smaller") or "3 files ready", one
 * card per output ([ResultFileCard]), the "Continue with" chips and "Back to home". Rename and
 * Delete confirmations are kit dialogs. No logic here: every tap becomes a [ResultEvent].
 */
package com.paperloom.pdf.feature.tools.result

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.FileNameDialog
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.system.printPdf
import com.paperloom.pdf.core.ui.system.sharePdf
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.R
import com.paperloom.pdf.feature.tools.saveas.SaveAsSheet
import kotlinx.coroutines.launch
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Result destination.
 *
 * @param onClose explicit close action.
 * @param onNoOutputs leaves automatically when there are no accessible outputs.
 * @param onBackToHome "Back to home".
 * @param onOpen "Open": the viewer.
 * @param onContinueWith a "Continue with" chip: the next tool with these files.
 * @param viewModel injected by Hilt; reads the run from the route.
 * @param resultAd app-owned placement above the successful output actions.
 */
@Composable
fun ResultScreen(
    onClose: () -> Unit,
    onBackToHome: () -> Unit,
    onOpen: (PdfDocumentRef) -> Unit,
    onContinueWith: (ToolId, List<PdfDocumentRef>) -> Unit,
    viewModel: ResultViewModel = hiltViewModel(),
    resultAd: @Composable () -> Unit = {},
    onNoOutputs: () -> Unit = onClose
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val showMessage: (String) -> Unit = { message -> scope.launch { snackbarHostState.showSnackbar(message) } }
    val currentOnContinueWith by rememberUpdatedState(onContinueWith)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ResultEffect.Close -> onClose()
            ResultEffect.NoOutputs -> onNoOutputs()
            ResultEffect.BackToHome -> onBackToHome()
            is ResultEffect.Open -> onOpen(effect.ref)
            is ResultEffect.Share -> sharePdf(context, effect.uri, showMessage, effect.mimeType)
            is ResultEffect.Print -> printPdf(context, scope, effect.jobName, effect.write)
            is ResultEffect.ShowMessage -> showMessage(effect.message.asString(context))
            is ResultEffect.ContinueWith -> currentOnContinueWith(effect.tool, effect.files)
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        ResultContent(state = state, onEvent = viewModel::onEvent, resultAd = resultAd)
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
        )
    }
    state.saveAs?.let { request ->
        SaveAsSheet(
            request = request,
            onSaved = { saved ->
                viewModel.onEvent(ResultEvent.Saved(saved.source, SavedCopy(saved.saved, saved.location), saved.name))
            },
            onDismiss = { viewModel.onEvent(ResultEvent.SaveAsDismissed) }
        )
    }
}

/**
 * Stateless Result layout (without the Save as sheet, which has its own ViewModel).
 *
 * @param state what to show.
 * @param onEvent every tap.
 * @param modifier position; fills the screen.
 * @param resultAd optional placement shown once before ready file actions.
 */
@Composable
fun ResultContent(
    state: ResultUiState,
    onEvent: (ResultEvent) -> Unit,
    modifier: Modifier = Modifier,
    resultAd: @Composable () -> Unit = {}
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        SuccessGlow(modifier = Modifier.align(Alignment.TopCenter))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_close),
                contentDescription = stringResource(R.string.result_cd_close),
                onClick = { onEvent(ResultEvent.Close) },
                modifier = Modifier.padding(spacing.xs)
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                item(key = "hero") { SuccessHero(state = state) }
                itemsIndexed(state.files, key = { _, file -> file.ref.uri }) { index, file ->
                    Column {
                        if (index == 0 && file.name.isNotEmpty()) resultAd()
                        ResultFileCard(
                            file = file,
                            enabled = !state.isBusy,
                            onAction = { action -> onEvent(ResultEvent.OnFile(index, action)) }
                        )
                    }
                }
                if (state.continueWith.isNotEmpty()) {
                    item(key = "continue") {
                        ContinueWithSection(
                            tools = state.continueWith,
                            onTool = { onEvent(ResultEvent.ContinueWith(it)) },
                            modifier = Modifier.padding(top = spacing.sm)
                        )
                    }
                }
            }
            AppTextButton(
                text = stringResource(R.string.result_back_home),
                onClick = { onEvent(ResultEvent.BackToHome) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = spacing.xs),
                color = colors.primaryStrong
            )
        }
    }
    ResultDialogs(state = state, onEvent = onEvent)
}

/** Canvas: soft emerald / indigo / coral glows over the top 360 dp, fading into the background. */
@Composable
private fun SuccessGlow(modifier: Modifier = Modifier) {
    val background = PaperloomTheme.colors.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PaperloomTheme.sizes.resultGlowHeight)
    ) {
        AnimatedMeshGradient(
            modifier = Modifier.fillMaxSize(),
            colors = listOf(background) + PaperloomTheme.gradients.successGlow
        )
        // The mesh has a hard bottom edge; fade it out so the glow melts into the page.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(GLOW_FADE_START to background.copy(alpha = 0f), 1f to background)
                )
        )
    }
}

/** Tick badge, "Done!" and the size line or file count. */
@Composable
private fun SuccessHero(state: ResultUiState, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = spacing.lg, bottom = spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        SuccessBadge()
        Text(
            text = stringResource(R.string.result_title),
            style = PaperloomTheme.textStyles.toolTitle,
            color = PaperloomTheme.colors.content,
            modifier = Modifier.semantics { heading() }
        )
        val change = state.sizeChange
        when {
            change != null -> SizeChangeLine(change)
            state.isMultiFile -> Text(
                text = pluralStringResource(R.plurals.result_files_ready, state.files.size, state.files.size),
                style = PaperloomTheme.typography.titleMedium,
                color = PaperloomTheme.colors.contentMuted
            )
        }
    }
}

/**
 * The green tick in its halo. Pops in with the theme spring once; with "Remove animations" it
 * simply appears (motion tokens are reduced then).
 */
@Composable
private fun SuccessBadge(modifier: Modifier = Modifier) {
    val sizes = PaperloomTheme.sizes
    val motion = PaperloomTheme.motion
    val success = PaperloomTheme.gradients.success
    val scale = remember { Animatable(if (motion.reduced) 1f else BADGE_START_SCALE) }
    LaunchedEffect(Unit) { if (!motion.reduced) scale.animateTo(1f, motion.spring()) }
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .size(sizes.resultSuccessBadge + sizes.resultSuccessHalo * 2)
            .background(success.start.copy(alpha = HALO_ALPHA), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(sizes.resultSuccessBadge)
                .background(Brush.linearGradient(listOf(success.start, success.end)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_result_check),
                contentDescription = null,
                tint = PaperloomTheme.colors.onSuccessGradient,
                modifier = Modifier.size(sizes.resultSuccessIcon)
            )
        }
    }
}

/** "24.6 MB → 7.9 MB [68% smaller]"; TalkBack reads "24.6 MB, now 7.9 MB, 68% smaller". */
@Composable
private fun SizeChangeLine(change: SizeChange, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val before = UiText.FileSize(change.beforeBytes).asString()
    val after = UiText.FileSize(change.afterBytes).asString()
    val smaller = change.percentSmaller?.let { stringResource(R.string.result_smaller, it) }
    val description = listOfNotNull(stringResource(R.string.result_cd_size_change, before, after), smaller)
        .joinToString(separator = ", ")
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        Text(
            text = before,
            style = PaperloomTheme.typography.titleLarge.copy(textDecoration = TextDecoration.LineThrough),
            color = colors.contentMuted
        )
        Icon(
            painter = painterResource(R.drawable.ic_result_arrow),
            contentDescription = null,
            tint = colors.contentMuted,
            modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
        )
        Text(text = after, style = PaperloomTheme.typography.headlineSmall, color = colors.content)
        if (smaller != null) SmallerPill(text = smaller)
    }
}

/** The emerald "68% smaller" pill. */
@Composable
private fun SmallerPill(text: String, modifier: Modifier = Modifier) {
    val success = PaperloomTheme.gradients.success
    Text(
        text = text,
        style = PaperloomTheme.typography.labelMedium,
        color = PaperloomTheme.colors.onSuccessGradient,
        modifier = modifier
            .background(Brush.horizontalGradient(listOf(success.start, success.end)), PaperloomTheme.radii.pill)
            .padding(horizontal = PaperloomTheme.spacing.sm, vertical = PaperloomTheme.spacing.xxs)
    )
}

/** The rename dialog and the delete confirmation, when open. */
@Composable
private fun ResultDialogs(state: ResultUiState, onEvent: (ResultEvent) -> Unit) {
    state.renameDialog?.let { dialog ->
        FileNameDialog(
            title = stringResource(R.string.result_rename_title),
            value = dialog.name,
            onValueChange = { onEvent(ResultEvent.RenameChanged(it)) },
            confirmText = stringResource(R.string.result_rename_confirm),
            onConfirm = { onEvent(ResultEvent.RenameConfirmed) },
            onDismissRequest = { onEvent(ResultEvent.RenameDismissed) },
            error = dialog.error,
            shakeTrigger = dialog.shakeTrigger,
            enabled = !dialog.isRenaming
        )
    }
    state.fileToDelete?.let { file ->
        AppDialog(
            title = stringResource(R.string.result_delete_title, file.name),
            body = stringResource(
                if ((file.saved?.location).deletesSavedCopy()) {
                    R.string.result_delete_body_saved
                } else {
                    R.string.result_delete_body
                }
            ),
            confirmText = stringResource(R.string.result_delete_confirm),
            dismissText = stringResource(UiR.string.action_cancel),
            onConfirm = { onEvent(ResultEvent.DeleteConfirmed) },
            onDismissRequest = { onEvent(ResultEvent.DeleteDismissed) },
            destructive = true
        )
    }
}

/** Scale the badge starts from before it springs to full size. */
private const val BADGE_START_SCALE = 0.6f

/** Opacity of the pale ring around the badge (canvas: 12 %). */
private const val HALO_ALPHA = 0.12f

/** Where the glow starts fading into the background (fraction of its height). */
private const val GLOW_FADE_START = 0.55f
