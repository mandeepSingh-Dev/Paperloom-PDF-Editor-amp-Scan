/**
 * Selection state changes of the Annotate screen (`feature:annotate`, P11.4 select, move, resize,
 * delete).
 *
 * Pure functions from the current `AnnotateUiState` to the next one, called by
 * `AnnotateViewModel` (like `AnnotateEdits.kt` for P11.3). Selecting is not an undo step (P11.2);
 * move, resize, delete, copy and recolour go through the `core:domain` editor functions, each one
 * undo step however many annotations are selected.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.domain.annotation.clearSelection
import com.paperloom.pdf.core.domain.annotation.duplicateSelected
import com.paperloom.pdf.core.domain.annotation.hitTest
import com.paperloom.pdf.core.domain.annotation.moveSelected
import com.paperloom.pdf.core.domain.annotation.recolorSelected
import com.paperloom.pdf.core.domain.annotation.resizeSelected
import com.paperloom.pdf.core.domain.annotation.selectAt
import com.paperloom.pdf.core.domain.annotation.toggleAt
import com.paperloom.pdf.core.model.annotation.Annotation

/** This state after a selection event. */
internal fun AnnotateUiState.withSelectEvent(event: AnnotateSelectEvent): AnnotateUiState = when (event) {
    is AnnotateSelectEvent.PageLongPressed ->
        if (tool == AnnotateTool.Hand) {
            copy(editor = editor.toggleAt(event.pageIndex, event.point, event.slopPt))
        } else {
            this
        }
    is AnnotateSelectEvent.MoveFinished -> copy(editor = editor.moveSelected(event.dx, event.dy))
    is AnnotateSelectEvent.ResizeFinished -> copy(editor = editor.resizeSelected(event.target))
    AnnotateSelectEvent.DeleteSelected -> copy(editor = editor.deleteSelected())
    AnnotateSelectEvent.CopySelected ->
        copy(editor = editor.duplicateSelected(ObjectLayout.COPY_OFFSET_PT, ObjectLayout.COPY_OFFSET_PT))
    AnnotateSelectEvent.EditSelected -> selected.singleOrNull()?.let { withEditOf(it) } ?: this
    AnnotateSelectEvent.ClearSelection -> copy(editor = editor.clearSelection())
}

/**
 * This state after a tap with the Hand tool: a tap on the one selected text box or note opens it
 * for editing; any other tap selects the top-most annotation under the finger, or nothing.
 */
internal fun AnnotateUiState.withHandTap(event: AnnotatePlaceEvent.PageTapped): AnnotateUiState {
    val hit = editor.document.hitTest(event.pageIndex, event.point, event.slopPt)
    val editable = hit is Annotation.FreeText || hit is Annotation.StickyNote
    return if (hit != null && editable && editor.selection == setOf(hit.id)) {
        withEditOf(hit)
    } else {
        copy(editor = editor.selectAt(event.pageIndex, event.point, event.slopPt))
    }
}

/**
 * This state with [tool] active. Leaving the Hand tool drops the selection (only Hand moves and
 * resizes, so a selection elsewhere would only confuse).
 */
internal fun AnnotateUiState.withTool(tool: AnnotateTool): AnnotateUiState =
    copy(tool = tool, editor = if (tool == AnnotateTool.Hand) editor else editor.clearSelection())

/**
 * This state with [color] chosen. With the Hand tool and a selection, the selection takes the
 * colour too, as one undo step (the canvas' "Style").
 */
internal fun AnnotateUiState.withColorChoice(color: InkColor): AnnotateUiState {
    val chosen = copy(color = color, panels = panels.copy(customArgb = null))
    return if (tool == AnnotateTool.Hand && editor.selection.isNotEmpty()) {
        chosen.copy(editor = editor.recolorSelected(chosen.colorArgb))
    } else {
        chosen
    }
}

/** This state with the text dialog open on [annotation] (a text box or note; others are ignored). */
private fun AnnotateUiState.withEditOf(annotation: Annotation): AnnotateUiState = when (annotation) {
    is Annotation.FreeText -> copy(textEntry = TextEntry(TextTarget.Edit(annotation.id), annotation.text, false))
    is Annotation.StickyNote -> copy(textEntry = TextEntry(TextTarget.Edit(annotation.id), annotation.text, true))
    else -> this
}
