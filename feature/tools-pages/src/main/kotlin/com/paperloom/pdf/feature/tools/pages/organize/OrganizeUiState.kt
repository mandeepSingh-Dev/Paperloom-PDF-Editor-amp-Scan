/**
 * State, events and effects of the Page organizer (`feature:tools-pages`, P8.2, canvas `Organize`).
 *
 * The state holds the op list (undo history) and the redo list; [OrganizeUiState.pages] is what
 * those ops give (`OrganizeEngine.replay`). While a page is dragged, [OrganizeUiState.drag] moves
 * it in [OrganizeUiState.displayPages] only; one `PageOp.Move` is recorded when the finger lifts,
 * so one drag = one undo step. Everything the composables show is derived here.
 */
package com.paperloom.pdf.feature.tools.pages.organize

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pages.PageOp
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile
import com.paperloom.pdf.feature.tools.pages.extract.QuickSelection

/**
 * A page being dragged.
 *
 * @property key the page's key.
 * @property from its position in [OrganizeUiState.pages] when the drag started.
 * @property to where it is now (position in [OrganizeUiState.displayPages]).
 */
data class OrganizeDrag(val key: Long, val from: Int, val to: Int)

/**
 * Everything the organizer shows.
 *
 * @property tool the Page organizer tool (group gradient).
 * @property ref the picked file. Never logged.
 * @property file name, size and page count once read; null while loading or after a failure.
 * @property loadError why the file can't be used, or null.
 * @property ops the user's actions so far, oldest first (undo drops the last one).
 * @property redo undone actions, the next one to redo last.
 * @property pages the result of [ops].
 * @property selected keys of the selected pages.
 * @property drag the page being dragged, or null.
 * @property showMore the "More" sheet is open.
 * @property showDiscard the "Discard changes?" dialog is open.
 * @property isStarting the file is being checked before Processing.
 * @property insertion open Insert pages sheet and its pending picker, or null.
 */
data class OrganizeUiState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: PagesToolFile? = null,
    val loadError: UiMessage? = null,
    val ops: List<PageOp> = emptyList(),
    val redo: List<PageOp> = emptyList(),
    val pages: List<OrganizePage> = emptyList(),
    val selected: Set<Long> = emptySet(),
    val drag: OrganizeDrag? = null,
    val showMore: Boolean = false,
    val showDiscard: Boolean = false,
    val isStarting: Boolean = false,
    val insertion: InsertPagesDraft? = null
) {
    /** Name and page count are still being read. */
    val isLoading: Boolean get() = file == null && loadError == null

    /** Pages of the original file (0 until loaded). */
    val pageCount: Int get() = file?.pageCount ?: 0

    /** [pages] with the dragged page at its current drop place. */
    val displayPages: List<OrganizePage>
        get() {
            val current = drag ?: return pages
            if (current.from == current.to) return pages
            return pages.toMutableList().apply { add(current.to, removeAt(current.from)) }
        }

    /** Positions (in [pages]) of the selected pages, ascending. */
    val selectedPositions: List<Int>
        get() = pages.indices.filter { pages[it].key in selected }

    /** True when a toolbar action has something to act on. */
    val hasSelection: Boolean get() = selected.isNotEmpty()

    /** Undo is possible. */
    val canUndo: Boolean get() = ops.isNotEmpty() && drag == null && !isStarting

    /** Redo is possible. */
    val canRedo: Boolean get() = redo.isNotEmpty() && drag == null && !isStarting

    /** Saving would change the file (an undo back to the start, or "reverse twice", is no change). */
    val hasChanges: Boolean
        get() = file != null && ops.isNotEmpty() && !OrganizeEngine.planOf(pageCount, pages).isUnchanged

    /** Save may be pressed. */
    val canSave: Boolean get() = hasChanges && drag == null && !isStarting

    /** "Report.pdf · 24 pages" under the title, with the current page count. */
    val subtitle: UiText?
        get() = file?.let {
            UiText.Resource(
                R.string.pages_tool_summary_two,
                listOf(it.name, UiText.Plural(R.plurals.pages_tool_pages, pages.size, listOf(pages.size)))
            )
        }

    /** The chip whose selection matches exactly (highlighted), or null. */
    val activeQuickSelection: QuickSelection?
        get() = QuickSelection.entries.firstOrNull { quick ->
            file != null && quick != QuickSelection.Clear && keysFor(quick) == selected
        }

    /**
     * Keys a quick chip selects. Odd / even count positions in the current order (what the
     * numbers under the tiles show), not original page numbers.
     */
    fun keysFor(quick: QuickSelection): Set<Long> = when (quick) {
        QuickSelection.All -> pages.mapTo(HashSet()) { it.key }
        QuickSelection.Odd -> pages.filterIndexed { i, _ -> i % 2 == 0 }.mapTo(HashSet()) { it.key }
        QuickSelection.Even -> pages.filterIndexed { i, _ -> i % 2 == 1 }.mapTo(HashSet()) { it.key }
        QuickSelection.Clear -> emptySet()
    }

    /** Hides the file (ADR-007). */
    override fun toString(): String =
        "OrganizeUiState(pages=${pages.size}/$pageCount, ops=${ops.size}, selected=${selected.size}, " +
            "error=${loadError?.code})"
}

/** Toolbar and sheet actions on the selected pages (or, for [Reverse], on all pages). */
enum class OrganizeAction { RotateRight, RotateLeft, Rotate180, Duplicate, Extract, Delete, Reverse }

/** User actions on the organizer. */
sealed interface OrganizeEvent {
    /** A tap on the tile with [key]. */
    data class TogglePage(val key: Long) : OrganizeEvent

    /** One of the chips (All · Odd · Even · Clear). */
    data class Quick(val selection: QuickSelection) : OrganizeEvent

    /** A toolbar or "More" sheet action. */
    data class Act(val action: OrganizeAction) : OrganizeEvent

    /** Undo the last action. */
    data object Undo : OrganizeEvent

    /** Redo the last undone action. */
    data object Redo : OrganizeEvent

    /** A long press lifted the tile with [key]. */
    data class DragStart(val key: Long) : OrganizeEvent

    /** The lifted tile passed over another one: it moves from [from] to [to] (display positions). */
    data class DragMove(val from: Int, val to: Int) : OrganizeEvent

    /** The finger lifted (records one move) or the gesture was cancelled ([commit] false). */
    data class DragEnd(val commit: Boolean = true) : OrganizeEvent

    /** TalkBack "Move earlier / later": moves the tile with [key] by [delta] positions at once. */
    data class MoveBy(val key: Long, val delta: Int) : OrganizeEvent

    /** Opens or closes the "More" sheet. */
    data class ShowMore(val show: Boolean) : OrganizeEvent

    /** The back arrow or system back. */
    data object Back : OrganizeEvent

    /** "Discard" in the dialog. */
    data object ConfirmDiscard : OrganizeEvent

    /** "Keep editing" or outside tap on the dialog. */
    data object DismissDiscard : OrganizeEvent

    /** A button on the load error (Retry reads the file again; the others go back). */
    data class ErrorAction(val action: UiAction) : OrganizeEvent

    /** The Save pill. */
    data object Save : OrganizeEvent
}

/** One-off effects of the organizer. */
sealed interface OrganizeEffect {
    /** Opens the external picker or scanner for [source]. */
    data class PickInsertSource(val source: InsertSource) : OrganizeEffect

    /** Hand the job to Processing. */
    data class Start(
        val file: PdfDocumentRef,
        val options: ToolOptions,
        val additionalInputs: List<PdfDocumentRef> = emptyList()
    ) : OrganizeEffect {
        /** Hides the ref (ADR-007). */
        override fun toString(): String = "Start(${additionalInputs.size} extra inputs)"
    }

    /** Leave the screen (back to the picker). */
    data object Back : OrganizeEffect

    /** A short message in a snackbar ("Keep at least one page", a catalogue error title). */
    data class Message(val text: UiText) : OrganizeEffect
}
