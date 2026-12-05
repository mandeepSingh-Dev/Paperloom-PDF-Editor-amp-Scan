/**
 * Recolour and copy for the annotation editor (`core:domain`, P11.4 select / move / resize /
 * delete).
 *
 * The Annotate screen's selection bar and colour row call these. Like `AnnotationEdits.kt`, each
 * function is **one** undo step however many annotations are selected. Split from
 * `AnnotationEditor.kt` to keep each file small. Pure Kotlin, no I/O.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.model.annotation.translated
import com.paperloom.pdf.core.model.annotation.withColor
import com.paperloom.pdf.core.model.annotation.withId

/**
 * Gives every selected annotation the colour [colorArgb], as one undo step.
 *
 * @param colorArgb the new colour as `0xAARRGGBB`.
 * @return the edited editor (unchanged when nothing is selected or all already have that colour).
 */
fun AnnotationEditor.recolorSelected(colorArgb: Int): AnnotationEditor {
    val updates = selected
        .filter { it.colorArgb != colorArgb }
        .map { AnnotationCommand.Update(it, it.withColor(colorArgb)) }
    return if (updates.isEmpty()) this else execute(AnnotationCommand.Group(updates))
}

/**
 * Copies every selected annotation, moved by ([dx], [dy]) page points so the copy doesn't hide
 * the original, as one undo step. The copies go on top, in the originals' order, and become the
 * selection (so the next drag moves the copy).
 *
 * @param dx points to the right.
 * @param dy points down.
 * @return the edited editor (unchanged when nothing is selected).
 */
fun AnnotationEditor.duplicateSelected(dx: Float, dy: Float): AnnotationEditor {
    val originals = selected
    if (originals.isEmpty()) return this
    var withIds = document
    val adds = originals.mapIndexed { offset, original ->
        val (id, next) = withIds.takeId()
        withIds = next
        // Each Add lands after the previous ones: the list has grown by `offset` copies by then.
        AnnotationCommand.Add(original.withId(id).translated(dx, dy), document.annotations.size + offset)
    }
    val copied = copy(document = withIds).execute(AnnotationCommand.Group(adds))
    return copied.copy(selection = adds.map { it.annotation.id }.toSet())
}
