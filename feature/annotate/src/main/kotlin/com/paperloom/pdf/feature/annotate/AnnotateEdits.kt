/**
 * State changes of the Annotate screen (`feature:annotate`, P11.3), kept out of
 * `AnnotateViewModel` so the ViewModel only sequences: each function takes the current
 * `AnnotateUiState` and a finished gesture or setting and returns the next state.
 *
 * Every drawing change goes through P11.2's `AnnotationEditor.add` / `erase`, so it is exactly one
 * undo step. Pure functions: no I/O, safe to call anywhere.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.annotation.erase
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.InkKind
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.pdf.PageSize
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pairs each rendered page size with its geometry. Both come from the same file, so a different
 * page count means the two readers disagree about a damaged file: E20.
 */
internal fun combinePages(
    sizes: List<PageSize>,
    geometry: AppResult<List<PageGeometry>>
): AppResult<List<AnnotatePage>> = when (geometry) {
    is AppResult.Failure -> geometry
    is AppResult.Success ->
        if (geometry.value.size == sizes.size) {
            AppResult.Success(sizes.zip(geometry.value) { size, page -> AnnotatePage(size, page) })
        } else {
            AppResult.Failure(AppError.Corrupt())
        }
}

/**
 * This state after an eraser drag. Shapes wipe too: they come from the same toolbar as ink
 * (P11.2 erases ink only by default). Text, notes, stamps and pictures (P11.4) are not erased.
 */
internal fun AnnotateUiState.withErased(event: AnnotateEvent.EraseFinished): AnnotateUiState =
    copy(
        editor = editor.erase(event.pageIndex, event.path, event.radiusPt) { annotation ->
            annotation is Annotation.Ink || annotation is Annotation.Shape
        }
    )

/** This state with the active tool's thickness set to [widthPt], snapped to half points. */
internal fun AnnotateUiState.withWidth(widthPt: Float): AnnotateUiState {
    if (!tool.isStyled) return this
    val snapped = (widthPt * HALF_POINTS).roundToInt() / HALF_POINTS
    return copy(widthsPt = widthsPt + (tool to snapped.coerceIn(tool.minWidthPt, tool.maxWidthPt)))
}

/** This state with a finished pen or highlighter stroke added as one undo step. */
internal fun AnnotateUiState.withStroke(event: AnnotateEvent.StrokeFinished): AnnotateUiState {
    val kind = when (tool) {
        AnnotateTool.Pen -> InkKind.Pen
        AnnotateTool.Highlighter -> InkKind.Highlighter
        else -> null
    }
    if (kind == null || event.points.isEmpty() || event.pageIndex !in pages.indices) return this
    val color = colorArgb
    val width = widthPt
    val alpha = opacity
    return copy(
        editor = editor.add { id ->
            Annotation.Ink(id, event.pageIndex, color, kind, listOf(event.points), width, alpha)
        }
    )
}

/** This state with a finished shape added as one undo step; a drag shorter than a point is ignored. */
internal fun AnnotateUiState.withShape(event: AnnotateEvent.ShapeFinished): AnnotateUiState {
    val length = hypot(event.end.x - event.start.x, event.end.y - event.start.y)
    if (tool != AnnotateTool.Shapes || length < MIN_SHAPE_PT || event.pageIndex !in pages.indices) return this
    val color = colorArgb
    val width = widthPt
    val kind = shape.kind
    return copy(
        editor = editor.add { id -> Annotation.Shape(id, event.pageIndex, color, kind, event.start, event.end, width) }
    )
}

/** Slider steps per point (half-point steps). */
private const val HALF_POINTS = 2f

/** A shape drag shorter than this (in points) was a tap, not a shape. */
private const val MIN_SHAPE_PT = 2f
