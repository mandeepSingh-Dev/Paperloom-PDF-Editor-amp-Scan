/**
 * Search mode controls of the viewer (`feature:viewer`, P6.5, canvas `ViewerSearch`).
 *
 * - [ViewerSearchBar]: replaces the top bar while searching: back (closes search), the kit
 *   `SearchField` (focused on open), the "2 of 6" counter and the ↑ / ↓ buttons.
 * - [ViewerSearchSheet]: a non-modal sheet at the bottom (the pages stay scrollable above it):
 *   handle (shows or hides the list), "6 results in 3 pages", the "Aa" and "Whole word" chips, and
 *   the results list with a "P. 4" badge and a "…before **match** after…" snippet per row. A
 *   failed search shows its catalogue message with "Try again"; a scanned PDF shows the E26
 *   message with "Run OCR".
 *
 * Highlights on the pages are drawn by `SearchHighlights.kt`. Both are stateless and render
 * [SearchUiState]; every action goes out as a [ViewerEvent.Search]. Previews:
 * `ViewerSearchPreviews.kt`.
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.paperloom.pdf.core.model.search.SearchMatch
import com.paperloom.pdf.core.ui.R as UiR
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.SearchField
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Search mode over the pages: the bar at the top and the sheet at the bottom, fading and sliding
 * in when search opens. Doesn't take touches itself, so the pages between stay scrollable.
 *
 * @param search the open search, or null when search mode is closed.
 * @param onEvent receives every search action.
 * @param modifier fills the viewer.
 */
@Composable
internal fun ViewerSearchOverlay(
    search: SearchUiState?,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = PaperloomTheme.motion
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = search != null,
            enter = fadeIn(motion.enter()) + slideInVertically(motion.enter()) { -it },
            exit = fadeOut(motion.exit()) + slideOutVertically(motion.exit()) { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            search?.let { ViewerSearchBar(search = it, onEvent = onEvent) }
        }
        AnimatedVisibility(
            visible = search != null,
            enter = fadeIn(motion.enter()) + slideInVertically(motion.enter()) { it },
            exit = fadeOut(motion.exit()) + slideOutVertically(motion.exit()) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            search?.let { ViewerSearchSheet(search = it, onEvent = onEvent) }
        }
    }
}

/**
 * Search bar shown in place of the top bar.
 *
 * @param search what is typed and found.
 * @param onEvent receives the typing, ↑ / ↓ and close.
 * @param modifier position; the bar pads itself below the status bar.
 */
@Composable
internal fun ViewerSearchBar(search: SearchUiState, onEvent: (ViewerEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val focus = remember { FocusRequester() }
    // The keyboard comes up as soon as search opens, as on the canvas.
    LaunchedEffect(focus) { focus.requestFocus() }
    val hasMatches = search.matches.isNotEmpty()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background.copy(alpha = SearchLook.BAR_ALPHA))
            .statusBarsPadding()
            .heightIn(min = PaperloomTheme.sizes.viewerTopBar)
            .padding(horizontal = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.viewer_cd_search_close),
            onClick = { onEvent(ViewerEvent.Search.Close) }
        )
        SearchField(
            query = search.query.text,
            onQueryChange = { onEvent(ViewerEvent.Search.QueryChanged(it)) },
            placeholder = stringResource(R.string.viewer_search_hint),
            onSearch = { onEvent(ViewerEvent.Search.Next) },
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
        )
        counterText(search)?.let { counter ->
            Text(
                text = counter,
                style = PaperloomTheme.typography.labelLarge,
                color = colors.contentMuted,
                maxLines = 1,
                modifier = Modifier.padding(start = spacing.xs)
            )
        }
        AppIconButton(
            icon = painterResource(R.drawable.ic_viewer_chevron_up),
            contentDescription = stringResource(R.string.viewer_cd_search_previous),
            onClick = { onEvent(ViewerEvent.Search.Previous) },
            enabled = hasMatches
        )
        AppIconButton(
            icon = painterResource(R.drawable.ic_viewer_chevron_down),
            contentDescription = stringResource(R.string.viewer_cd_search_next),
            onClick = { onEvent(ViewerEvent.Search.Next) },
            enabled = hasMatches
        )
    }
}

/** "2 of 6" (or "2 of 1000+" at the limit), "0 of 0" for no results, null while nothing is typed. */
@Composable
private fun counterText(search: SearchUiState): String? {
    val count = search.matches.size
    return when {
        !search.hasQuery || (count == 0 && search.isSearching) -> null
        search.limitReached -> stringResource(R.string.viewer_search_counter_more, search.currentIndex + 1, count)
        else -> stringResource(R.string.viewer_search_counter, search.currentIndex + 1, count)
    }
}

/**
 * The bottom sheet with the summary, chips and results.
 *
 * @param search what is typed and found.
 * @param onEvent receives chip taps, result taps, the handle, Try again and Run OCR.
 * @param modifier position; the sheet pads itself above the navigation bar.
 */
@Composable
internal fun ViewerSearchSheet(search: SearchUiState, onEvent: (ViewerEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val radius = PaperloomTheme.radii.hero
    val shape = RoundedCornerShape(topStart = radius, topEnd = radius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(PaperloomTheme.elevation.modal, shape)
            .background(colors.surface, shape)
            .navigationBarsPadding()
            .padding(start = spacing.md, end = spacing.md, bottom = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        SheetHandle(onClick = { onEvent(ViewerEvent.Search.ResultsToggled) })
        Text(
            text = summaryText(search),
            style = PaperloomTheme.typography.titleSmall,
            color = colors.content
        )
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
            ToggleChip(
                label = stringResource(R.string.viewer_search_match_case),
                selected = search.query.matchCase,
                description = stringResource(R.string.viewer_cd_search_match_case),
                onClick = { onEvent(ViewerEvent.Search.MatchCaseToggled) }
            )
            ToggleChip(
                label = stringResource(R.string.viewer_search_whole_word),
                selected = search.query.wholeWord,
                description = stringResource(R.string.viewer_search_whole_word),
                onClick = { onEvent(ViewerEvent.Search.WholeWordToggled) }
            )
        }
        SheetBody(search = search, onEvent = onEvent)
    }
}

/** What fills the sheet under the chips: a message, or the results list when expanded. */
@Composable
private fun SheetBody(search: SearchUiState, onEvent: (ViewerEvent) -> Unit) {
    val colors = PaperloomTheme.colors
    val message = search.error
    when {
        message != null -> {
            val action = if (search.noText) ViewerEvent.Search.RunOcr else ViewerEvent.Search.Retry
            val label = if (search.noText) R.string.viewer_search_run_ocr else R.string.viewer_search_retry
            Text(
                text = message.body.asString(),
                style = PaperloomTheme.typography.bodyMedium,
                color = colors.contentMuted
            )
            AppTextButton(text = stringResource(label), onClick = { onEvent(action) })
        }

        search.resultsVisible && search.matches.isNotEmpty() -> LazyColumn(
            modifier = Modifier.heightIn(max = PaperloomTheme.sizes.searchResultsMaxHeight),
            verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
        ) {
            itemsIndexed(search.matches) { index, match ->
                ResultRow(
                    match = match,
                    current = index == search.currentIndex,
                    onClick = { onEvent(ViewerEvent.Search.ResultTapped(index)) }
                )
            }
        }
    }
}

/** The sheet's grab handle; a tap shows or hides the results list. */
@Composable
private fun SheetHandle(onClick: () -> Unit) {
    val sizes = PaperloomTheme.sizes
    val description = stringResource(R.string.viewer_cd_search_results)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(sizes.sheetHandleWidth, sizes.sheetHandleHeight)
                .background(PaperloomTheme.colors.outline, PaperloomTheme.radii.pill)
        )
    }
}

/**
 * An on/off chip ("Aa", "Whole word"). The kit `ChipRow` is single-choice, and these two are
 * independent, so this small toggle lives here; same look (ink when on, hairline when off).
 */
@Composable
private fun ToggleChip(label: String, selected: Boolean, description: String, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val shape = PaperloomTheme.radii.pill
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
            .pressScale(interaction)
            .debouncedClickable(interactionSource = interaction, role = Role.Switch, onClick = onClick)
            .semantics {
                contentDescription = description
                this.selected = selected
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = PaperloomTheme.typography.labelLarge,
            color = if (selected) colors.onInverseSurface else colors.content,
            modifier = Modifier
                .background(if (selected) colors.inverseSurface else colors.surfaceVariant, shape)
                .padding(horizontal = PaperloomTheme.spacing.md, vertical = PaperloomTheme.spacing.xs)
        )
    }
}

/** One result: "P. 4" badge and the snippet with the match in bold; the current one in orange. */
@Composable
private fun ResultRow(match: SearchMatch, current: Boolean, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val interaction = remember { MutableInteractionSource() }
    val snippet = snippet(match)
    val description = stringResource(R.string.viewer_cd_search_result, match.pageIndex + 1, snippet.text)
    val rowColor = if (current) {
        colors.searchHighlightCurrent.copy(alpha = SearchLook.CURRENT_ROW_ALPHA)
    } else {
        colors.background
    }
    val badgeColor = if (current) colors.searchHighlightOutline else colors.primary.copy(alpha = SearchLook.BADGE_ALPHA)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interaction)
            .background(rowColor, shape)
            .debouncedClickable(interactionSource = interaction, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.viewer_search_page_badge, match.pageIndex + 1),
            style = PaperloomTheme.typography.labelSmall,
            color = if (current) colors.onGradient else colors.primary,
            maxLines = 1,
            modifier = Modifier
                .background(badgeColor, PaperloomTheme.radii.pill)
                .padding(horizontal = spacing.xs, vertical = spacing.xxs)
        )
        Text(
            text = snippet,
            style = PaperloomTheme.typography.bodyMedium,
            color = colors.contentMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/** "…before **match** after…", with ellipses only where the page text goes on. */
@Composable
private fun snippet(match: SearchMatch): AnnotatedString {
    val ink = PaperloomTheme.colors.content
    // AnnotatedString.Builder.append(String) returns Unit, so the parts are appended one by one.
    return buildAnnotatedString {
        if (match.before.isNotEmpty()) append(SearchLook.ELLIPSIS + match.before)
        withStyle(SpanStyle(color = ink, fontWeight = FontWeight.Bold)) { append(match.match) }
        if (match.after.isNotEmpty()) append(match.after + SearchLook.ELLIPSIS)
    }
}

/** "6 results in 3 pages", "Searching…" or "No results". */
@Composable
private fun summaryText(search: SearchUiState): String {
    val count = search.matches.size
    return when {
        count == 0 && search.isSearching -> stringResource(R.string.viewer_search_searching)
        count == 0 -> stringResource(R.string.viewer_search_none)
        else -> stringResource(
            R.string.viewer_search_summary,
            pluralStringResource(R.plurals.viewer_search_results, count, count),
            pluralStringResource(R.plurals.viewer_search_pages, search.pagesWithMatches, search.pagesWithMatches)
        )
    }
}

/** Look values of search mode (in an object: Detekt wants PascalCase top-level constants). */
private object SearchLook {
    /** The search bar is as translucent as the normal top bar. */
    const val BAR_ALPHA = 0.9f

    /** Soft orange behind the current result row. */
    const val CURRENT_ROW_ALPHA = 0.25f

    /** Soft indigo behind the page badge of the other rows. */
    const val BADGE_ALPHA = 0.12f

    const val ELLIPSIS = "…"
}
