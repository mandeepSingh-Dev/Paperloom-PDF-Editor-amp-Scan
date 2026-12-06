/**
 * Full-screen Contents and My bookmarks tabs from the Outline canvas (feature:viewer, P15.5).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.awaitCancellation

/**
 * Displays the selected Contents tab over the Viewer.
 * @param state document name, current page, and contents data from the Viewer.
 * @param onEvent handles switching tabs, jumping and removal.
 * @param modifier applied to the full-screen surface.
 */
@Composable
internal fun ViewerContents(state: ViewerUiState, onEvent: (ViewerEvent) -> Unit, modifier: Modifier = Modifier) {
    val contents = state.contents
    val tab = contents.tab ?: return
    val marks = contents.bookmarks?.filter { it in state.pages.indices }?.sorted()
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PaperloomTheme.colors.background)
            // Empty parts of the overlay must not pass gestures through to the PDF underneath.
            .pointerInput(Unit) { awaitCancellation() }
    ) {
        ViewerTopBar(
            title = stringResource(R.string.viewer_contents_title),
            subtitle = UiText.Raw(state.title),
            onBack = { onEvent(ContentsEvent.Close) },
            onTool = null
        )
        Column(
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            val bookmarkLabel = if (marks.isNullOrEmpty()) stringResource(R.string.viewer_contents_bookmarks)
            else stringResource(R.string.viewer_contents_bookmarks_count, marks.size)
            SegmentedControl(
                options = listOf(stringResource(R.string.viewer_contents_title), bookmarkLabel),
                selectedIndex = tab.ordinal,
                onSelect = { onEvent(ContentsEvent.SelectTab(ContentsTab.entries[it])) }
            )
            if (tab == ContentsTab.Contents) {
                OutlineTab(state, onEvent)
            } else {
                BookmarkTab(state, marks, onEvent)
            }
        }
    }
}

@Composable
private fun OutlineTab(
    state: ViewerUiState,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = state.contents.entries
    val error = state.contents.outlineError
    when {
        error != null -> ErrorView(
            error.copy(primaryAction = UiAction.Retry, secondaryAction = null),
            { onEvent(ContentsEvent.Retry) },
            modifier
        )
        entries == null -> SkeletonLoader(modifier)
        entries.isEmpty() -> EmptyView(
            title = stringResource(R.string.viewer_contents_empty),
            body = stringResource(R.string.viewer_contents_empty_body),
            modifier = modifier
        )

        else -> OutlineRows(state, entries, onEvent, modifier)
    }
}

@Composable
private fun BookmarkTab(
    state: ViewerUiState,
    pages: List<Int>?,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val error = state.contents.bookmarkError
    when {
        error != null -> ErrorView(
            error.copy(primaryAction = UiAction.Retry, secondaryAction = null),
            { onEvent(ContentsEvent.Retry) },
            modifier
        )
        pages == null -> SkeletonLoader(modifier)
        pages.isEmpty() -> EmptyView(
            title = stringResource(R.string.viewer_bookmarks_empty),
            body = stringResource(R.string.viewer_bookmarks_empty_body),
            modifier = modifier
        )

        else -> BookmarkRows(state, pages, onEvent, modifier)
    }
}
