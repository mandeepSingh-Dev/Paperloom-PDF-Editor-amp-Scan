/**
 * The Merge screen (`feature:tools-pages`, P8.1, canvas `Merge`).
 *
 * [MergeScreen] is the NavHost entry (ViewModel + effects); [MergeContent] is the stateless
 * layout on kit `ToolScaffold` (non-scrolling, because the file list is its own lazy list):
 * "Merge PDFs" with the Merge & Split glow, "Add files" in the header, the reorderable file cards
 * ([MergeFileCard]: drag handle, thumbnail with its number, name, pages, range chip, ✕), the
 * options card with the three switches, the summary line ("3 files · 36 pages · about 7.1 MB")
 * and the sticky "Merge 3 files" button. Tapping a card opens the page picker sheet.
 */
package com.paperloom.pdf.feature.tools.pages.merge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.category
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.pages.R

/** Content type of the file cards; drag only swaps rows of this type. */
private const val FILE_ROW = "file"

/**
 * Merge destination.
 *
 * @param onBack leaves the tool.
 * @param onAddFiles "Add files": `:app` opens the picker with the current files.
 * @param onStart the button: `:app` starts Processing with the files in merge order and options.
 * @param viewModel injected by Hilt; reads the files from the route.
 */
@Composable
fun MergeScreen(
    onBack: () -> Unit,
    onAddFiles: (ToolId, List<PdfDocumentRef>) -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: MergeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MergeEffect.Start -> onStart(ToolId.Merge, effect.files, effect.options)
            is MergeEffect.AddFiles -> onAddFiles(ToolId.Merge, effect.files)
        }
    }
    MergeContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless Merge layout.
 *
 * @param state what to show.
 * @param onEvent every tap, drag and switch.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 */
@Composable
fun MergeContent(
    state: MergeUiState,
    onEvent: (MergeEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    ToolScaffold(
        title = stringResource(R.string.merge_title),
        onBack = onBack,
        cta = ToolCta(
            text = state.ctaText.asString(),
            enabled = state.canStart,
            loading = state.isStarting,
            disabledReason = state.disabledReason?.asString()
        ),
        onCta = { onEvent(MergeEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        subtitle = stringResource(R.string.merge_subtitle),
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger,
        scrollable = false,
        headerActions = {
            AddFilesButton(enabled = state.canAddFiles, onClick = { onEvent(MergeEvent.AddFiles) })
        }
    ) {
        if (state.isLoading) {
            SkeletonLoader(rowCount = state.items.size.coerceAtLeast(2))
        } else {
            MergeList(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
            state.summary?.let { summary ->
                Text(
                    text = summary.asString(),
                    modifier = Modifier.fillMaxWidth(),
                    style = PaperloomTheme.typography.bodySmall,
                    color = PaperloomTheme.colors.contentMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
    state.editor?.let { editor -> PageRangeSheet(editor = editor, onEvent = onEvent) }
}

/** The reorderable file cards followed by the options card, in one lazy list. */
@Composable
private fun MergeList(state: MergeUiState, onEvent: (MergeEvent) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val reorder = rememberListReorderState(listState) { from, to -> onEvent(MergeEvent.Move(from, to)) }
    val liftedScale = if (PaperloomTheme.motion.reduced) 1f else PaperloomMotion.LIFTED_SCALE
    val spacing = PaperloomTheme.spacing
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        itemsIndexed(
            items = state.items,
            key = { _, item -> item.key },
            contentType = { _, _ -> FILE_ROW }
        ) { index, item ->
            val dragging = reorder.draggingKey == item.key
            // The lifted row follows the finger; the others slide into place.
            val placement = if (dragging) Modifier else Modifier.animateItem()
            MergeFileCard(
                item = item,
                position = index + 1,
                count = state.items.size,
                lifted = dragging,
                gradient = state.tool.group.gradient,
                tint = PaperloomTheme.gradients.tintFor(state.tool.group.category),
                handleModifier = Modifier.reorderHandle(reorder, item.key),
                onEvent = onEvent,
                modifier = placement.reorderItem(reorder, item.key, liftedScale)
            )
        }
        item(key = OPTIONS_KEY) { MergeOptionsCard(state = state, onEvent = onEvent) }
    }
}

/** List key of the options card (never a URI, so it can't clash with a file). */
private const val OPTIONS_KEY = "merge-options"
