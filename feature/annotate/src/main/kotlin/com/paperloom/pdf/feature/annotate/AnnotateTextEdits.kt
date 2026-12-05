/**
 * Text box and sticky note changes of the Annotate screen (`feature:annotate`, P11.4).
 *
 * Pure functions run when the text dialog's Done is tapped: a new text box (Text tool) or note
 * (Note tool) is added, selected and handed to the Hand tool; an edited one keeps its place. Each
 * is one undo step. Text is trimmed at both ends; inner line breaks stay. Text is user content and
 * never logged (ADR-007).
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.domain.annotation.AnnotationEditor
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationId
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect
import kotlin.math.max
import kotlin.math.min

/** This state after Done in the text dialog; blank text adds nothing (Done is greyed out then). */
internal fun AnnotateUiState.withTextConfirmed(): AnnotateUiState {
    val entry = textEntry ?: return this
    val text = entry.text.trim()
    val closed = copy(textEntry = null)
    val target = entry.target
    return when {
        text.isEmpty() -> closed
        target is TextTarget.Edit -> closed.copy(editor = editor.withEditedText(target.id, text))
        else -> closed.withNewText(target, text)
    }
}

/** This state with a new text box or note from the dialog, selected, and the Hand tool active. */
private fun AnnotateUiState.withNewText(target: TextTarget, text: String): AnnotateUiState {
    val edited = when (target) {
        is TextTarget.NewText -> editor.add(select = true) { id -> newTextBox(id, target.placement, text) }
        is TextTarget.NewNote -> editor.add(select = true) { id -> newNote(id, target.placement, text) }
        is TextTarget.Edit -> editor
    }
    return copy(editor = edited, tool = AnnotateTool.Hand)
}

/**
 * A new text box with its top-left at the tap: [ObjectLayout.TEXT_BOX_WIDTH_PT] wide (narrower on
 * a narrow page), as tall as the text needs, in the active colour and font size, kept on the page.
 */
private fun AnnotateUiState.newTextBox(id: AnnotationId, placement: ObjectPlacement, text: String): Annotation {
    val geometry = pages[placement.pageIndex].geometry
    val font = widthPt
    val width = min(ObjectLayout.TEXT_BOX_WIDTH_PT, geometry.displayedWidth)
    val height = textBoxHeight(text, font, width)
    val rect = PageRect(placement.point.x, placement.point.y, placement.point.x + width, placement.point.y + height)
    return Annotation.FreeText(id, placement.pageIndex, colorArgb, rect.keptOn(geometry), text, font)
}

/** A new sticky note whose icon is centred on the tap, kept on the page, in the active colour. */
private fun AnnotateUiState.newNote(id: AnnotationId, placement: ObjectPlacement, text: String): Annotation {
    val geometry = pages[placement.pageIndex].geometry
    val size = Annotation.StickyNote.ICON_PT
    val icon = centredRect(placement.point, size, size).keptOn(geometry)
    return Annotation.StickyNote(id, placement.pageIndex, colorArgb, PagePoint(icon.left, icon.top), text)
}

/**
 * This editor with the text of box or note [id] replaced, as one undo step. A text box grows
 * taller when the new text needs it (never shrinks: the user may have sized it on purpose).
 */
private fun AnnotationEditor.withEditedText(id: AnnotationId, text: String): AnnotationEditor {
    val edited = when (val before = document.find(id)) {
        is Annotation.FreeText -> {
            val needed = textBoxHeight(text, before.fontSizePt, before.rect.width)
            val rect = before.rect.copy(bottom = max(before.rect.bottom, before.rect.top + needed))
            before.copy(text = text, rect = rect)
        }
        is Annotation.StickyNote -> before.copy(text = text)
        else -> null
    }
    return edited?.let { update(it) } ?: this
}
