/**
 * Imports PDF viewer selection bounds into the annotation editor (feature:annotate, P15.2).
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.MarkupKind
import com.paperloom.pdf.core.model.search.NormalizedRect

/**
 * Appends the optional Viewer highlight from [route] as a normal undoable edit.
 * @return state with the highlight, or this state if the route has no valid selection or it was restored.
 */
internal fun AnnotateUiState.withViewerHighlight(route: AnnotateRoute): AnnotateUiState {
    val page = pages.getOrNull(route.highlightPage) ?: return this
    val boxes = route.highlightBounds.orEmpty().split(';').mapNotNull(::highlightRect)
    val lines = boxes.map(page.geometry::fromNormalized)
    val duplicate = editor.document.annotations.filterIsInstance<Annotation.TextMarkup>().any { markup ->
        markup.pageIndex == route.highlightPage && markup.kind == MarkupKind.Highlight && markup.lines == lines
    }
    return if (lines.isEmpty() || duplicate) this else {
        copy(
            color = InkColor.Amber,
            markup = MarkupChoice.Highlight,
            tool = AnnotateTool.Highlighter,
            panels = panels.copy(customArgb = null)
        )
            .withMarkup(route.highlightPage, lines)
    }
}

private fun highlightRect(value: String): NormalizedRect? {
    val edges = value.split(',').mapNotNull(String::toFloatOrNull)
    if (edges.size != RECT_EDGES || edges.any { it !in 0f..1f }) return null
    val (left, top, right, bottom) = edges
    return if (left < right && top < bottom) NormalizedRect(left, top, right, bottom) else null
}

private const val RECT_EDGES = 4
