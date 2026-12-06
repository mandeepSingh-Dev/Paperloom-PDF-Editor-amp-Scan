/**
 * Scrollable outline tree and bookmark rows (feature:viewer, P15.5).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.paperloom.pdf.core.model.pdf.PdfOutlineEntry
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.R as UiR

/** Displays [entries] with expand/collapse and page navigation handled by [onEvent]. */
@Composable
internal fun OutlineRows(
    state: ViewerUiState,
    entries: List<PdfOutlineEntry>,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val collapsed = state.contents.collapsed
    val visible = remember(entries, collapsed) { visibleRows(entries, collapsed) }
    LazyColumn(modifier = modifier.contentsCard(), contentPadding = PaddingValues(PaperloomTheme.spacing.xxs)) {
        items(visible, key = { it }) { index ->
            val entry = entries[index]
            val hasChildren = (entries.getOrNull(index + 1)?.depth ?: 0) > entry.depth
            OutlineRow(
                entry,
                expanded = (index !in collapsed).takeIf { hasChildren },
                currentPage = state.currentPage,
                onJump = { onEvent(ContentsEvent.Jump(it)) },
                onToggle = { onEvent(ContentsEvent.ToggleBranch(index)) }
            )
        }
    }
}

/** Displays the personal [pages] and relays open and remove actions to [onEvent]. */
@Composable
internal fun BookmarkRows(
    state: ViewerUiState,
    pages: List<Int>,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier.contentsCard(), contentPadding = PaddingValues(PaperloomTheme.spacing.xxs)) {
        items(pages, key = { it }) { index ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ContentsLine(
                    title = stringResource(R.string.viewer_bookmark_page, index + 1),
                    current = index == state.currentPage,
                    onTap = { onEvent(ContentsEvent.Jump(index)) },
                    modifier = Modifier.weight(1f)
                )
                AppIconButton(
                    icon = painterResource(UiR.drawable.ic_close),
                    contentDescription = stringResource(R.string.viewer_bookmark_remove_page, index + 1),
                    onClick = { onEvent(ContentsEvent.Remove(index)) }
                )
            }
        }
    }
}

@Composable
private fun OutlineRow(
    entry: PdfOutlineEntry,
    expanded: Boolean?,
    currentPage: Int,
    onJump: (Int) -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    val page = entry.pageIndex
    val title = entry.title.ifBlank { stringResource(R.string.viewer_contents_untitled) }
    Row(
        modifier = modifier.padding(start = spacing.sm * entry.depth.coerceAtMost(TreeLook.MAX_INDENT_LEVELS)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (expanded == null) {
            Spacer(Modifier.width(spacing.minTouchTarget))
        } else {
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_chevron_right),
                contentDescription = stringResource(
                    if (expanded) R.string.viewer_contents_collapse else R.string.viewer_contents_expand,
                    title
                ),
                onClick = onToggle,
                modifier = Modifier.rotate(if (expanded) TreeLook.EXPANDED_DEGREES else 0f)
            )
        }
        val onTap: (() -> Unit)? = when {
            page != null -> { { onJump(page) } }
            expanded != null -> onToggle
            else -> null
        }
        ContentsLine(title, page == currentPage, onTap, Modifier.weight(1f), page)
    }
}

@Composable
private fun ContentsLine(
    title: String,
    current: Boolean,
    onTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
    page: Int? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm)
    val interaction = remember { MutableInteractionSource() }
    val action = if (onTap != null) {
        Modifier.pressScale(interaction).debouncedClickable(
            role = Role.Button,
            interactionSource = interaction,
            onClick = onTap
        )
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .clip(shape)
            .then(if (current) Modifier.background(colors.surfaceVariant) else Modifier)
            .then(action)
            .padding(horizontal = spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = if (current) colors.primaryStrong else colors.content,
            style = PaperloomTheme.typography.bodyMedium,
            overflow = TextOverflow.Ellipsis,
            maxLines = TreeLook.TITLE_LINES
        )
        page?.let {
            Text(
                text = stringResource(R.string.viewer_contents_page_number, it + 1),
                color = colors.contentMuted,
                style = PaperloomTheme.typography.bodySmall,
                modifier = Modifier.padding(start = spacing.xs)
            )
        }
    }
}

@Composable
private fun Modifier.contentsCard(): Modifier {
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val colors = PaperloomTheme.colors
    return fillMaxWidth().clip(shape).background(colors.surface)
        .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
}

private fun visibleRows(entries: List<PdfOutlineEntry>, collapsed: Set<Int>): List<Int> = buildList {
    var hiddenBelow: Int? = null
    entries.forEachIndexed { index, entry ->
        if (hiddenBelow?.let { entry.depth > it } != true) {
            add(index)
            hiddenBelow = entry.depth.takeIf { index in collapsed }
        }
    }
}

private object TreeLook {
    const val MAX_INDENT_LEVELS = 4
    const val TITLE_LINES = 2
    const val EXPANDED_DEGREES = 90f
}
