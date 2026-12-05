/**
 * Moving and resizing annotations (`core:model`, P11.2).
 *
 * Pure geometry on [Annotation] values, used by the `core:domain` editor for "move" and "resize"
 * (P11.4 select / move / resize) and by the drawing layer to preview a drag before it is
 * committed. Everything happens in page space (points on the displayed page), so a move by the
 * same finger distance means the same thing at any zoom once the UI has divided by
 * `PageViewport.pxPerPoint`. P11.4 added [withColor] (recolour a selection) and [withId] (copy).
 */
package com.paperloom.pdf.core.model.annotation

import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect

/**
 * This annotation moved by ([dx], [dy]) page points. Size, style and id stay the same.
 *
 * @param dx points to the right (negative = left).
 * @param dy points down (negative = up).
 * @return the moved copy.
 */
fun Annotation.translated(dx: Float, dy: Float): Annotation {
    val move = { p: PagePoint -> PagePoint(p.x + dx, p.y + dy) }
    val moveRect = { r: PageRect -> PageRect(r.left + dx, r.top + dy, r.right + dx, r.bottom + dy) }
    return when (this) {
        is Annotation.Ink -> copy(strokes = strokes.map { it.map(move) })
        is Annotation.Shape -> copy(start = move(start), end = move(end))
        is Annotation.TextMarkup -> copy(lines = lines.map(moveRect))
        is Annotation.FreeText -> copy(rect = moveRect(rect))
        is Annotation.StickyNote -> copy(position = move(position))
        is Annotation.Stamp -> copy(rect = moveRect(rect))
        is Annotation.Image -> copy(rect = moveRect(rect))
    }
}

/**
 * This annotation stretched so its [Annotation.bounds] become [target] (a resize handle drag).
 *
 * Every point is mapped linearly from the old bounds to the new ones, so a drawing keeps its
 * shape relative to its box. For ink and shapes the result's bounds can exceed [target] by up to
 * half the line width, because the width itself isn't scaled. Line widths and font sizes are not
 * scaled (a thicker pen is a style change, not a resize). A sticky note has a fixed-size icon, so
 * it only moves to the new top-left. Text markup sits on text lines and can't be resized; it is returned unchanged.
 *
 * @param target the new bounds in page points; a zero-width or zero-height target is allowed (the
 *   UI keeps a minimum size).
 * @return the resized copy.
 */
fun Annotation.fittedTo(target: PageRect): Annotation {
    val from = bounds
    // A degenerate source (a straight horizontal line has zero height) can't be scaled in that
    // direction; scale 1 keeps it as it is instead of dividing by zero.
    val sx = if (from.width > 0f) target.width / from.width else 1f
    val sy = if (from.height > 0f) target.height / from.height else 1f
    val map = { p: PagePoint -> PagePoint(target.left + (p.x - from.left) * sx, target.top + (p.y - from.top) * sy) }
    val mapRect = { r: PageRect -> PageRect.spanning(map(PagePoint(r.left, r.top)), map(PagePoint(r.right, r.bottom))) }
    return when (this) {
        is Annotation.Ink -> copy(strokes = strokes.map { it.map(map) })
        is Annotation.Shape -> copy(start = map(start), end = map(end))
        is Annotation.TextMarkup -> this
        is Annotation.FreeText -> copy(rect = mapRect(rect))
        is Annotation.StickyNote -> copy(position = PagePoint(target.left, target.top))
        is Annotation.Stamp -> copy(rect = mapRect(rect))
        is Annotation.Image -> copy(rect = mapRect(rect))
    }
}

/**
 * This annotation in another colour (P11.4: the colour row recolours a selection). Everything
 * else, the id included, stays the same; a picture keeps its pixels (its colour is unused).
 *
 * @param colorArgb the new colour as `0xAARRGGBB`.
 * @return the recoloured copy.
 */
fun Annotation.withColor(colorArgb: Int): Annotation = when (this) {
    is Annotation.Ink -> copy(colorArgb = colorArgb)
    is Annotation.Shape -> copy(colorArgb = colorArgb)
    is Annotation.TextMarkup -> copy(colorArgb = colorArgb)
    is Annotation.FreeText -> copy(colorArgb = colorArgb)
    is Annotation.StickyNote -> copy(colorArgb = colorArgb)
    is Annotation.Stamp -> copy(colorArgb = colorArgb)
    is Annotation.Image -> copy(colorArgb = colorArgb)
}

/**
 * This annotation under a new id (P11.4: Copy duplicates a selection). Only the editor should
 * call it, with an id freshly taken from the document, so ids stay unique.
 *
 * @param id the copy's id.
 * @return the copy.
 */
fun Annotation.withId(id: AnnotationId): Annotation = when (this) {
    is Annotation.Ink -> copy(id = id)
    is Annotation.Shape -> copy(id = id)
    is Annotation.TextMarkup -> copy(id = id)
    is Annotation.FreeText -> copy(id = id)
    is Annotation.StickyNote -> copy(id = id)
    is Annotation.Stamp -> copy(id = id)
    is Annotation.Image -> copy(id = id)
}
