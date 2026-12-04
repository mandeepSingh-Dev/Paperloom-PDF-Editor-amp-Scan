/**
 * Move, resize and erase for the annotation editor (`core:domain`, P11.2).
 *
 * Each function is **one** undo step, however long the gesture was: while a finger drags, the
 * drawing layer (P11.3 / P11.4) previews with `Annotation.translated` / `fittedTo` on its own copy,
 * and calls these once when the finger lifts. That keeps the undo stack to one entry per gesture
 * instead of one per frame. Split from `AnnotationEditor.kt` to keep each file small.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.fittedTo
import com.paperloom.pdf.core.model.annotation.translated
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect

/**
 * Moves every selected annotation by ([dx], [dy]) page points as one undo step.
 *
 * @param dx points to the right (negative = left).
 * @param dy points down (negative = up).
 * @return the edited editor (unchanged when nothing is selected or the move is zero).
 */
fun AnnotationEditor.moveSelected(dx: Float, dy: Float): AnnotationEditor {
    if (selection.isEmpty() || (dx == 0f && dy == 0f)) return this
    val updates = selected.map { AnnotationCommand.Update(it, it.translated(dx, dy)) }
    return execute(AnnotationCommand.Group(updates))
}

/**
 * Resizes the single selected annotation so its bounds become [target], as one undo step.
 * Resize handles show only for a single selection, so with several selected this does nothing.
 *
 * @param target the new bounds in page points.
 * @return the edited editor.
 */
fun AnnotationEditor.resizeSelected(target: PageRect): AnnotationEditor {
    val only = selected.singleOrNull() ?: return this
    return update(only.fittedTo(target))
}

/**
 * Eraser: deletes every ink drawing the eraser passed over, as one undo step. The eraser removes
 * whole drawings (like Samsung Notes' stroke eraser and Adobe's), never parts of a stroke, so the
 * saved PDF never holds half-cut ink.
 *
 * @param pageIndex zero-based page the eraser moved over.
 * @param path the eraser's points in page space, in order (one gesture).
 * @param radiusPt the eraser's radius in page points.
 * @param erasable which annotations the eraser may remove; ink only by default. The drawing layer
 *   (P11.3) also passes shapes, which are drawn with the same tools bar and expected to wipe too.
 * @return the edited editor (unchanged when nothing was hit).
 */
fun AnnotationEditor.erase(
    pageIndex: Int,
    path: List<PagePoint>,
    radiusPt: Float,
    erasable: (Annotation) -> Boolean = { it is Annotation.Ink }
): AnnotationEditor {
    val hitIds = path
        .flatMap { document.allHits(pageIndex, it, radiusPt, erasable) }
        .map { it.id }
        .toSet()
    if (hitIds.isEmpty()) return this
    // Highest index first, for the same reason as AnnotationEditor.deleteSelected.
    val removals = document.annotations
        .withIndex()
        .filter { it.value.id in hitIds }
        .map { AnnotationCommand.Remove(it.value, it.index) }
        .sortedByDescending { it.index }
    return execute(AnnotationCommand.Group(removals))
}
