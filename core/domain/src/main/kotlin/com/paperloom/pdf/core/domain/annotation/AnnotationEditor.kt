/**
 * The in-memory annotation editor (`core:domain`, P11.2): document + undo/redo + selection.
 *
 * One immutable value holding everything the Annotate screen edits. The Annotate ViewModel (P11.3)
 * keeps the current [AnnotationEditor] in its `UiState` and replaces it on every event — e.g.
 * `state.copy(editor = state.editor.add { id -> Annotation.Ink(id, …) })` — so the screen is a pure
 * function of state and process-death restore is a matter of saving [document]. All changes go
 * through [execute], which applies an [AnnotationCommand] and records it, so every change can be
 * undone. Selection editing lives in `AnnotationSelection.kt`, move / resize / erase in
 * `AnnotationEdits.kt` (split for size). Pure Kotlin, no I/O, no errors to report: operations
 * that don't apply (undo with nothing to undo, deleting with nothing selected) return the editor
 * unchanged.
 */
package com.paperloom.pdf.core.domain.annotation

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationDocument
import com.paperloom.pdf.core.model.annotation.AnnotationId

/**
 * Everything being edited.
 *
 * @property document the annotations.
 * @property history undo / redo stacks and the saved marker.
 * @property selection ids of the selected annotations (move / resize / delete act on these);
 *   always ids that are in [document].
 */
data class AnnotationEditor(
    val document: AnnotationDocument = AnnotationDocument(),
    val history: AnnotationHistory = AnnotationHistory(),
    val selection: Set<AnnotationId> = emptySet()
) {

    /** Undo is possible (enables the toolbar's undo button). */
    val canUndo: Boolean get() = history.canUndo

    /** Redo is possible. */
    val canRedo: Boolean get() = history.canRedo

    /** There are changes since the last save (Back asks to save or discard, P11.6). */
    val hasUnsavedChanges: Boolean get() = history.isDirty

    /** The selected annotations, in drawing order. */
    val selected: List<Annotation> get() = document.annotations.filter { it.id in selection }

    /**
     * Applies [command] and records it for undo. The selection keeps only ids still in the
     * document (a removed annotation can't stay selected).
     *
     * @param command the change.
     * @return the edited editor.
     */
    fun execute(command: AnnotationCommand): AnnotationEditor {
        val changed = command.apply(document)
        return copy(document = changed, history = history.recorded(command), selection = selection.keptIn(changed))
    }

    /**
     * Adds a new annotation on top of its page. The id comes from the document so it is never
     * reused, and the new annotation becomes the only selection when [select] is true (text boxes,
     * stamps and pictures are selected after placing; pen strokes are not).
     *
     * @param select select the new annotation.
     * @param create builds the annotation from its new id.
     * @return the edited editor.
     */
    fun add(select: Boolean = false, create: (AnnotationId) -> Annotation): AnnotationEditor {
        val (id, withId) = document.takeId()
        val annotation = create(id)
        val added = copy(document = withId).execute(AnnotationCommand.Add(annotation, withId.annotations.size))
        return if (select) added.copy(selection = setOf(id)) else added
    }

    /**
     * Replaces an annotation with an edited copy (colour, text, width) as one undo step. Does
     * nothing when the annotation is gone or unchanged.
     *
     * @param after the edited copy; its id says which annotation it replaces.
     * @return the edited editor.
     */
    fun update(after: Annotation): AnnotationEditor {
        val before = document.find(after.id)
        if (before == null || before == after) return this
        return execute(AnnotationCommand.Update(before, after))
    }

    /**
     * Deletes every selected annotation as one undo step.
     *
     * Removals are listed from the highest drawing-order index down: [AnnotationCommand.Group]
     * reverts last to first, so undo re-inserts from the lowest index up and each annotation lands
     * back at exactly its old depth.
     *
     * @return the edited editor with nothing selected.
     */
    fun deleteSelected(): AnnotationEditor {
        val removals = selected
            .map { AnnotationCommand.Remove(it, document.indexOf(it.id)) }
            .sortedByDescending { it.index }
        if (removals.isEmpty()) return this
        return execute(AnnotationCommand.Group(removals)).copy(selection = emptySet())
    }

    /**
     * Takes back the last change.
     *
     * @return the editor before that change (unchanged when there is nothing to undo).
     */
    fun undo(): AnnotationEditor {
        val (entry, newHistory) = history.undone() ?: return this
        val changed = entry.command.revert(document)
        return copy(document = changed, history = newHistory, selection = selection.keptIn(changed))
    }

    /**
     * Makes the last undone change again.
     *
     * @return the editor after that change (unchanged when there is nothing to redo).
     */
    fun redo(): AnnotationEditor {
        val (entry, newHistory) = history.redone() ?: return this
        val changed = entry.command.apply(document)
        return copy(document = changed, history = newHistory, selection = selection.keptIn(changed))
    }

    /**
     * Marks the current document as saved (call after the writer succeeded).
     *
     * @return the editor with [hasUnsavedChanges] false.
     */
    fun markSaved(): AnnotationEditor = copy(history = history.saved())

    /** Counts only (ADR-007). */
    override fun toString(): String =
        "AnnotationEditor($document, undo=${history.undo.size}, redo=${history.redo.size}, selected=${selection.size})"

    /** Companion: building an editor from a restored draft. */
    companion object {
        /**
         * An editor for a document restored from the auto-saved draft (P11.6). The history is
         * empty (it isn't saved), and the restored annotations count as unsaved: they are not in
         * the PDF yet.
         *
         * @param document the restored annotations.
         * @return the editor.
         */
        fun restored(document: AnnotationDocument): AnnotationEditor =
            AnnotationEditor(document = document, history = AnnotationHistory(savedEntryId = UNSAVED_MARKER))

        /** A saved-entry id no real entry has (entry ids start at 1), so the editor starts dirty. */
        private const val UNSAVED_MARKER = -1L
    }
}

/** These ids minus any that are no longer in [document]. */
private fun Set<AnnotationId>.keptIn(document: AnnotationDocument): Set<AnnotationId> =
    if (isEmpty()) this else filterTo(mutableSetOf()) { document.find(it) != null }
