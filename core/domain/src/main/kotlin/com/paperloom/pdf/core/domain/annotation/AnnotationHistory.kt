/**
 * Undo / redo stacks of the annotation editor (`core:domain`, P11.2).
 *
 * Holds applied [AnnotationCommand]s (undo stack) and undone ones (redo stack), plus a marker for
 * "what was last saved" so the editor knows when there are unsaved changes (the Discard dialog and
 * auto-save of P11.6 read that). Immutable: each operation returns a new history. Used only by
 * [AnnotationEditor].
 */
package com.paperloom.pdf.core.domain.annotation

/**
 * One command on a stack, tagged with a number that is never reused.
 *
 * @property id unique within one editing session; 0 is reserved for "nothing applied yet".
 * @property command the change.
 */
data class HistoryEntry(val id: Long, val command: AnnotationCommand)

/**
 * The undo and redo stacks.
 *
 * @property undo applied commands, oldest first; the last one is undone next.
 * @property redo undone commands, the last one is redone next.
 * @property nextEntryId the id the next recorded command gets.
 * @property savedEntryId id of the top undo entry when the document was last saved (0 = the
 *   unedited original).
 */
data class AnnotationHistory(
    val undo: List<HistoryEntry> = emptyList(),
    val redo: List<HistoryEntry> = emptyList(),
    val nextEntryId: Long = 1L,
    val savedEntryId: Long = 0L
) {

    /** There is something to undo. */
    val canUndo: Boolean get() = undo.isNotEmpty()

    /** There is something to redo. */
    val canRedo: Boolean get() = redo.isNotEmpty()

    /**
     * True when the document differs from the last save. Comparing entry ids (not stack sizes)
     * stays right after "undo, then a new edit": the stack is as long as before, but the top entry
     * is a different one.
     */
    val isDirty: Boolean get() = topId != savedEntryId

    private val topId: Long get() = undo.lastOrNull()?.id ?: 0L

    /**
     * Records a command that was just applied. Clears the redo stack (a new edit ends the redo
     * branch, as in every editor) and drops the oldest entries past [MAX_UNDO_STEPS] so a long
     * session can't use unbounded memory.
     *
     * @param command the applied command.
     * @return the new history.
     */
    fun recorded(command: AnnotationCommand): AnnotationHistory = copy(
        undo = (undo + HistoryEntry(nextEntryId, command)).takeLast(MAX_UNDO_STEPS),
        redo = emptyList(),
        nextEntryId = nextEntryId + 1
    )

    /**
     * Moves the top undo entry to the redo stack. The caller reverts its command.
     *
     * @return the entry to revert and the new history, or null when there is nothing to undo.
     */
    fun undone(): Pair<HistoryEntry, AnnotationHistory>? {
        val entry = undo.lastOrNull() ?: return null
        return entry to copy(undo = undo.dropLast(1), redo = redo + entry)
    }

    /**
     * Moves the top redo entry back to the undo stack. The caller applies its command again.
     *
     * @return the entry to apply and the new history, or null when there is nothing to redo.
     */
    fun redone(): Pair<HistoryEntry, AnnotationHistory>? {
        val entry = redo.lastOrNull() ?: return null
        return entry to copy(undo = undo + entry, redo = redo.dropLast(1))
    }

    /**
     * Marks the current state as saved (after the writer of P11.5 succeeded).
     *
     * @return the new history; [isDirty] is false until the next edit, undo or redo.
     */
    fun saved(): AnnotationHistory = copy(savedEntryId = topId)

    /** Companion: limits. */
    companion object {
        /** Undo steps kept; older ones are dropped (the edits stay, only their undo is lost). */
        const val MAX_UNDO_STEPS = 100
    }
}
