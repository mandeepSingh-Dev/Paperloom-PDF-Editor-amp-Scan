/**
 * File, document text and tool results for global search (feature:files, P15.9).
 */
package com.paperloom.pdf.feature.files.search

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.ActionListRow
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.FileRow
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.iconRes
import com.paperloom.pdf.feature.files.R

/**
 * Lists visible results from [state] with filenames first.
 * @param onEvent handles the optional text scan.
 * @param onOpenPdf opens a document or an exact text result page.
 * @param onOpenTool opens a built tool.
 * @param modifier applied to the result list.
 */
@Composable
internal fun SearchResults(
    state: GlobalSearchState,
    onEvent: (GlobalSearchEvent) -> Unit,
    onOpenPdf: (PdfDocumentRef, Int?) -> Unit,
    onOpenTool: (ToolId) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        if (state.query.isBlank()) {
            item { EmptyView(stringResource(R.string.global_search_prompt)) }
        } else {
            if (state.tab == SearchTab.All || state.tab == SearchTab.Files) fileResults(state, onEvent, onOpenPdf)
            if (state.tab == SearchTab.All || state.tab == SearchTab.Text) textResults(state, onEvent, onOpenPdf)
            if (state.tab == SearchTab.All || state.tab == SearchTab.Tools) toolResults(state, onOpenTool)
        }
    }
}

private fun LazyListScope.fileResults(
    state: GlobalSearchState,
    onEvent: (GlobalSearchEvent) -> Unit,
    onOpenPdf: (PdfDocumentRef, Int?) -> Unit
) {
    item { ResultHeading(R.string.global_search_files) }
    val error = state.fileError
    when {
        state.loadingFiles -> item { SkeletonLoader() }
        error != null -> item {
            ErrorView(error.copy(primaryAction = UiAction.Retry, secondaryAction = null),
                { onEvent(GlobalSearchEvent.Reload) })
        }
        state.files.isEmpty() -> item { ResultHeading(R.string.global_search_no_files) }
        else -> items(state.files, key = { "file:${it.entry.ref.uri}" }) { item ->
            val colors = PaperloomTheme.colors
            FileRow(
                name = item.entry.displayName,
                details = item.details.asString(),
                onClick = { onOpenPdf(item.entry.ref, null) },
                thumbnail = PdfThumbnailRequest(item.entry.ref),
                modifier = Modifier.clip(RoundedCornerShape(PaperloomTheme.radii.lg)).background(colors.surface),
                annotatedName = markName(item.entry.displayName, state.query, colors.primary.copy(alpha = FillAlpha))
            )
        }
    }
}

private fun LazyListScope.textResults(
    state: GlobalSearchState,
    onEvent: (GlobalSearchEvent) -> Unit,
    onOpenPdf: (PdfDocumentRef, Int?) -> Unit
) {
    item { ResultHeading(R.string.global_search_inside) }
    item { SearchTextStatus(state, onEvent) }
    items(state.text) { item ->
        TextMatchRow(item, { onOpenPdf(item.entry.ref, item.match.pageIndex) })
    }
}

private fun LazyListScope.toolResults(state: GlobalSearchState, onOpenTool: (ToolId) -> Unit) {
    if (state.tools.isNotEmpty() || state.tab == SearchTab.Tools) {
        item { ResultHeading(R.string.global_search_tools) }
        if (state.tools.isEmpty()) item { ResultHeading(R.string.global_search_no_tools) }
    }
    items(state.tools, key = { it.id }) { item ->
        ActionListRow(
            label = item.label,
            icon = painterResource(item.id.iconRes),
            onClick = { onOpenTool(item.id) },
            modifier = Modifier.clip(RoundedCornerShape(PaperloomTheme.radii.lg))
                .background(PaperloomTheme.colors.surfaceVariant),
            pro = ToolRegistry[item.id].isPro
        )
    }
}

@Composable
private fun TextMatchRow(item: SearchText, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    val match = item.match
    val snippet = buildAnnotatedString {
        if (match.before.isNotEmpty()) append("…${match.before} ")
        withStyle(SpanStyle(color = colors.onProContainer, background = colors.proContainer)) { append(match.match) }
        if (match.after.isNotEmpty()) append(" ${match.after}…")
    }
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(PaperloomTheme.radii.lg))
            .background(colors.surface)
            .pressScale(interaction)
            .debouncedClickable(role = Role.Button, interactionSource = interaction, onClick = onClick)
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.xxs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(item.entry.displayName, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = colors.content, style = PaperloomTheme.typography.labelLarge)
            Text(stringResource(R.string.global_search_page, match.pageIndex + 1), color = colors.primaryStrong,
                style = PaperloomTheme.typography.labelSmall)
        }
        Text(snippet, color = colors.content, style = PaperloomTheme.typography.bodyMedium)
    }
}

@Composable
private fun ResultHeading(label: Int, modifier: Modifier = Modifier) {
    Text(stringResource(label), modifier, color = PaperloomTheme.colors.contentMuted,
        style = PaperloomTheme.typography.labelLarge)
}

private fun markName(name: String, query: String, fill: Color): AnnotatedString {
    val phrase = query.trim()
    val term = phrase.takeIf { name.contains(it, ignoreCase = true) } ?: phrase.substringBefore(' ')
    val start = name.indexOf(term, ignoreCase = true)
    return if (start < 0 || term.isEmpty()) AnnotatedString(name) else buildAnnotatedString {
        append(name)
        addStyle(SpanStyle(background = fill), start, start + term.length)
    }
}

private const val FillAlpha = 0.2f
