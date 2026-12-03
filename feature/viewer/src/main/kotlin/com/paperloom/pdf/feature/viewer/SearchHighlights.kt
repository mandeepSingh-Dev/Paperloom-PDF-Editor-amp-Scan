/**
 * Search highlights over one page image (`feature:viewer`, P6.5, canvas `ViewerSearch`).
 *
 * Drawn by `ViewerPages.kt` on top of each `PdfPageImage` while search mode is open. Match
 * rectangles come as fractions of the displayed page (`NormalizedRect`), so they are simply
 * multiplied by the drawn page size: they line up at any bitmap width, and pinch zoom scales them
 * with the page (both sit inside the list's zoom layer).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.paperloom.pdf.core.model.search.SearchMatch
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Highlights of page [pageIndex]: yellow for every match, orange with a darker outline for the
 * current one. Draws nothing when the page has no matches.
 *
 * @param search the open search.
 * @param pageIndex zero-based page under this overlay.
 * @param modifier size and position; must match the page image exactly (`matchParentSize`).
 */
@Composable
internal fun SearchHighlights(search: SearchUiState, pageIndex: Int, modifier: Modifier = Modifier) {
    val indices = search.matchesByPage[pageIndex].orEmpty()
    if (indices.isEmpty()) return
    val colors = PaperloomTheme.colors
    val outlineWidth = PaperloomTheme.sizes.searchCurrentOutline
    Canvas(modifier = modifier) {
        val current = search.current?.takeIf { it.pageIndex == pageIndex }
        indices.forEach { index ->
            if (index != search.currentIndex) drawMatch(search.matches[index], colors.searchHighlight, Fill)
        }
        // The current match last, so its outline sits on top of any neighbour.
        current?.let { match ->
            drawMatch(match, colors.searchHighlightCurrent, Fill)
            drawMatch(match, colors.searchHighlightOutline, Stroke(width = outlineWidth.toPx()))
        }
    }
}

/** Fills or outlines each line rectangle of [match], scaled to this page's drawn size. */
private fun DrawScope.drawMatch(match: SearchMatch, color: Color, style: DrawStyle) {
    match.rects.forEach { rect ->
        drawRect(
            color = color,
            topLeft = Offset(rect.left * size.width, rect.top * size.height),
            size = Size((rect.right - rect.left) * size.width, (rect.bottom - rect.top) * size.height),
            style = style
        )
    }
}
