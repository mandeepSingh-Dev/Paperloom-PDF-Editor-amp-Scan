/**
 * Selection model of the annotation editor (`core:domain`, P11.2).
 *
 * Selection is plain state on [AnnotationEditor] (a set of ids), not an undoable change: selecting
 * something and pressing Undo undoes the last *edit*, as in Google Docs and Adobe. These functions
 * return a new editor with a new selection; the document and history stay as they are. The
 * Annotate screen's Select tool (P11.4) calls [selectAt] on a tap and [toggleAt] on a long press
 * (add / remove from a multi-selection).
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.model.annotation.AnnotationId
import com.paperloom.pdf.core.model.geometry.PagePoint

/**
 * Selects only [id] (ignored when it isn't in the document).
 *
 * @param id the annotation to select.
 * @return the editor with that single selection.
 */
fun AnnotationEditor.select(id: AnnotationId): AnnotationEditor =
    if (document.find(id) == null) this else copy(selection = setOf(id))

/**
 * Adds [id] to the selection, or removes it when already selected.
 *
 * @param id the annotation to toggle.
 * @return the editor with the changed selection.
 */
fun AnnotationEditor.toggle(id: AnnotationId): AnnotationEditor = when {
    id in selection -> copy(selection = selection - id)
    document.find(id) == null -> this
    else -> copy(selection = selection + id)
}

/**
 * Selects nothing (tap on empty page, Done, switching tools).
 *
 * @return the editor with an empty selection.
 */
fun AnnotationEditor.clearSelection(): AnnotationEditor =
    if (selection.isEmpty()) this else copy(selection = emptySet())

/**
 * Tap with the Select tool: selects the top-most annotation under the finger, or clears the
 * selection when the tap hit nothing.
 *
 * @param pageIndex zero-based page that was tapped.
 * @param point the tap in page points.
 * @param slopPt touch radius in page points.
 * @return the editor with the new selection.
 */
fun AnnotationEditor.selectAt(pageIndex: Int, point: PagePoint, slopPt: Float): AnnotationEditor {
    val hit = document.hitTest(pageIndex, point, slopPt) ?: return clearSelection()
    return copy(selection = setOf(hit.id))
}

/**
 * Long press with the Select tool: adds the annotation under the finger to the selection or
 * removes it; a long press on nothing leaves the selection alone.
 *
 * @param pageIndex zero-based page.
 * @param point the press in page points.
 * @param slopPt touch radius in page points.
 * @return the editor with the changed selection.
 */
fun AnnotationEditor.toggleAt(pageIndex: Int, point: PagePoint, slopPt: Float): AnnotationEditor {
    val hit = document.hitTest(pageIndex, point, slopPt) ?: return this
    return toggle(hit.id)
}
