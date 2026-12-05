/**
 * Events of Annotate's text markup and objects (`feature:annotate`, P11.4).
 *
 * One more branch of the sealed [AnnotateEvent], [AnnotateObjectEvent] (Kotlin allows sealed
 * subtypes in other files of the same package), so `AnnotateViewModel.onEvent` stays small. It has
 * two kinds:
 * - [AnnotateSelectEvent]: pure selection edits (long press, move, resize, delete, copy, edit),
 *   reduced by `withSelectEvent` in `AnnotateSelection.kt`.
 * - [AnnotatePlaceEvent]: placing things and the text dialog; three of them read the file or a
 *   picture (`AnnotateContentLoader`), the rest are reduced by `withPlaceEvent`.
 *
 * As in P11.3, a drag sends one event on finger up, so each gesture is one undo step (P11.2).
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect

/** Every P11.4 event; `AnnotateViewModel` hands them all to one function. */
sealed interface AnnotateObjectEvent : AnnotateEvent

/** Selection edits (Hand tool and the selection bar). */
sealed interface AnnotateSelectEvent : AnnotateObjectEvent {
    /**
     * A long press with the Hand tool: adds the annotation under the finger to the selection or
     * takes it out.
     *
     * @property pageIndex the page pressed.
     * @property point the press in page points.
     * @property slopPt touch radius in page points at the current zoom.
     */
    data class PageLongPressed(val pageIndex: Int, val point: PagePoint, val slopPt: Float) : AnnotateSelectEvent

    /**
     * The selection was dragged.
     *
     * @property dx points moved right (already kept on the page by the layer).
     * @property dy points moved down.
     */
    data class MoveFinished(val dx: Float, val dy: Float) : AnnotateSelectEvent

    /**
     * A corner handle of the single selection was dragged.
     *
     * @property target the new bounds in page points.
     */
    data class ResizeFinished(val target: PageRect) : AnnotateSelectEvent

    /** "Delete" in the selection bar. */
    data object DeleteSelected : AnnotateSelectEvent

    /** "Copy" in the selection bar: duplicates the selection, slightly offset. */
    data object CopySelected : AnnotateSelectEvent

    /** "Edit" in the selection bar: opens the text dialog for the selected text box or note. */
    data object EditSelected : AnnotateSelectEvent

    /** "Done" in the selection bar: selects nothing. */
    data object ClearSelection : AnnotateSelectEvent
}

/** Placing objects, text markup and the text dialog. */
sealed interface AnnotatePlaceEvent : AnnotateObjectEvent {
    /**
     * A tap on a page. Hand: select (or edit a selected text box / note); Text: new text box;
     * Note: note, stamp or picture, per the chosen chip.
     *
     * @property pageIndex the page tapped.
     * @property point the tap in page points.
     * @property slopPt touch radius in page points at the current zoom.
     */
    data class PageTapped(val pageIndex: Int, val point: PagePoint, val slopPt: Float) : AnnotatePlaceEvent

    /** A markup chip was tapped (while Highlight is active). */
    data class MarkupSelected(val choice: MarkupChoice) : AnnotatePlaceEvent

    /** A place chip was tapped (while Note is active). */
    data class PlaceSelected(val choice: PlaceChoice) : AnnotatePlaceEvent

    /**
     * A text-markup drag started on a page whose character boxes aren't loaded yet; loading them
     * now lets the preview snap before the finger lifts.
     */
    data class TextLayoutNeeded(val pageIndex: Int) : AnnotatePlaceEvent

    /**
     * A text-markup drag ended.
     *
     * @property pageIndex the page dragged on.
     * @property start where the finger went down, in page points.
     * @property end where it was lifted.
     * @property reachPt how far from text the drag may start, in page points at the current zoom.
     */
    data class MarkupFinished(
        val pageIndex: Int,
        val start: PagePoint,
        val end: PagePoint,
        val reachPt: Float
    ) : AnnotatePlaceEvent

    /** The text in the open text dialog changed. User content: never logged. */
    data class TextEntryChanged(val text: String) : AnnotatePlaceEvent {
        /** Hides the text (ADR-007). */
        override fun toString(): String = "TextEntryChanged(length=${text.length})"
    }

    /** "Done" in the text dialog. */
    data object TextEntryConfirmed : AnnotatePlaceEvent

    /** "Cancel", back or tapping outside the text dialog. */
    data object TextEntryDismissed : AnnotatePlaceEvent

    /**
     * The photo picker closed.
     *
     * @property uri the chosen picture's content URI, or null when nothing was chosen. Never logged.
     */
    data class ImagePicked(val uri: String?) : AnnotatePlaceEvent {
        /** Hides the URI (ADR-007). */
        override fun toString(): String = "ImagePicked(chosen=${uri != null})"
    }
}
