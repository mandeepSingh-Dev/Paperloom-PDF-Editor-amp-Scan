/**
 * Undoable changes to an [AnnotationDocument] (`core:domain`, P11.2 command-based undo/redo).
 *
 * Every edit the annotation editor makes is one of these commands. A command knows how to make
 * its change ([AnnotationCommand.apply]) and how to take it back ([AnnotationCommand.revert]), and
 * holds full copies of the annotations involved, so undo never has to recompute anything.
 * [AnnotationEditor] pushes applied commands onto its history; undo reverts the top one, redo
 * applies it again. Pure functions on immutable values: safe on any thread, trivially testable.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationDocument

/** One undoable change. */
sealed interface AnnotationCommand {

    /**
     * Makes the change.
     *
     * @param document the document before the change.
     * @return the document after it.
     */
    fun apply(document: AnnotationDocument): AnnotationDocument

    /**
     * Takes the change back. `revert(apply(d)) == d` for the document the command was made for.
     *
     * @param document the document after the change.
     * @return the document before it.
     */
    fun revert(document: AnnotationDocument): AnnotationDocument

    /**
     * Adds [annotation] at [index] in the drawing order (the top by default).
     *
     * @property annotation the new annotation, with its id already taken from the document.
     * @property index its place in the drawing order.
     */
    data class Add(val annotation: Annotation, val index: Int) : AnnotationCommand {
        override fun apply(document: AnnotationDocument) = document.inserted(annotation, index)

        override fun revert(document: AnnotationDocument) = document.removed(annotation.id)
    }

    /**
     * Deletes [annotation], remembering where it was so undo puts it back at the same depth.
     *
     * @property annotation the annotation as it was when deleted.
     * @property index its place in the drawing order when deleted.
     */
    data class Remove(val annotation: Annotation, val index: Int) : AnnotationCommand {
        override fun apply(document: AnnotationDocument) = document.removed(annotation.id)

        override fun revert(document: AnnotationDocument) = document.inserted(annotation, index)
    }

    /**
     * Replaces one version of an annotation with another (move, resize, recolour, edit text).
     *
     * @property before the version before the edit.
     * @property after the version after it; must have the same id as [before].
     */
    data class Update(val before: Annotation, val after: Annotation) : AnnotationCommand {
        init {
            require(before.id == after.id) { "Update must keep the annotation id" }
        }

        override fun apply(document: AnnotationDocument) = document.replaced(after)

        override fun revert(document: AnnotationDocument) = document.replaced(before)
    }

    /**
     * Several commands that undo and redo as one step (deleting or moving a multi-selection, an
     * eraser stroke that removed three drawings).
     *
     * @property commands applied first to last; reverted last to first, so removals put
     *   annotations back at the right depth.
     */
    data class Group(val commands: List<AnnotationCommand>) : AnnotationCommand {
        override fun apply(document: AnnotationDocument) = commands.fold(document) { doc, c -> c.apply(doc) }

        override fun revert(document: AnnotationDocument) =
            commands.asReversed().fold(document) { doc, c -> c.revert(doc) }
    }
}
