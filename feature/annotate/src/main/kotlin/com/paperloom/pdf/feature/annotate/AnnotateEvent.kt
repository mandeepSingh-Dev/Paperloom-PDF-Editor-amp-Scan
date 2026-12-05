/**
 * Events into and effects out of the Annotate screen (`feature:annotate`, P11.3).
 *
 * `AnnotateScreen` sends [AnnotateEvent]s to `AnnotateViewModel.onEvent`; the ViewModel answers
 * with a new `AnnotateUiState` and, for one-off things, [AnnotateEffect]s that the screen collects
 * with `CollectEffects` (leaving, snackbars, sharing an error report).
 *
 * A drawing gesture sends exactly one event, on finger up, with the whole path in page points
 * (P11.1 page space): that keeps each gesture one undo step (P11.2) and keeps per-frame work out
 * of the ViewModel. A gesture interrupted by a second finger (pinch) sends nothing.
 *
 * P11.4's selection and placement events are in `AnnotateObjectEvents.kt` (sealed subtypes of
 * [AnnotateEvent]); P11.6's save events are in `AnnotateSaveEvents.kt`.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.ui.error.UiAction

/** User actions on the Annotate screen. */
sealed interface AnnotateEvent {
    /** A toolbar tool was tapped. */
    data class ToolSelected(val tool: AnnotateTool) : AnnotateEvent

    /** A colour dot was tapped. */
    data class ColorSelected(val color: InkColor) : AnnotateEvent

    /** A shape chip was tapped (while Shapes is active). */
    data class ShapeSelected(val shape: ShapeChoice) : AnnotateEvent

    /** The thickness slider moved, in points (snapped to half points by the ViewModel). */
    data class WidthChanged(val widthPt: Float) : AnnotateEvent

    /**
     * A pen or highlighter stroke ended.
     *
     * @property pageIndex the page drawn on.
     * @property points the path in page points, at least one (a tap draws a dot).
     */
    data class StrokeFinished(val pageIndex: Int, val points: List<PagePoint>) : AnnotateEvent

    /**
     * A shape drag ended.
     *
     * @property pageIndex the page drawn on.
     * @property start where the finger went down, in page points.
     * @property end where it was lifted.
     */
    data class ShapeFinished(val pageIndex: Int, val start: PagePoint, val end: PagePoint) : AnnotateEvent

    /**
     * An eraser drag ended.
     *
     * @property pageIndex the page erased on.
     * @property path the finger's path in page points.
     * @property radiusPt the eraser's radius in page points at the zoom it was used at.
     */
    data class EraseFinished(val pageIndex: Int, val path: List<PagePoint>, val radiusPt: Float) : AnnotateEvent

    /** Undo the last gesture. */
    data object Undo : AnnotateEvent

    /** Redo the last undone gesture. */
    data object Redo : AnnotateEvent

    /** ✕ or system back: leave, asking first when there are drawings. */
    data object Close : AnnotateEvent

    /** "Discard" in the discard dialog (P11.6: also deletes the auto-saved draft). */
    data object ConfirmDiscard : AnnotateEvent

    /** "Keep editing" or tapping outside the discard dialog. */
    data object DismissDiscard : AnnotateEvent

    /** A button of the error view (Retry, Report, OK…). */
    data class ErrorAction(val action: UiAction) : AnnotateEvent
}

/** One-off things the screen does for the ViewModel. */
sealed interface AnnotateEffect {
    /** Leave the screen. */
    data object Close : AnnotateEffect

    /** Show [message] in a snackbar. */
    data class ShowMessage(val message: UiText) : AnnotateEffect

    /** Open the share sheet with an error report for [code] (the Report action, P6.6). */
    data class ShareReport(val code: ErrorCode) : AnnotateEffect

    /** Open the system photo picker for a picture to place (P11.4); the answer is `ImagePicked`. */
    data object PickImage : AnnotateEffect

    /**
     * Ask for Android 9's storage permission before saving a copy to Downloads (P11.6); the answer
     * is `AnnotateSaveEvent.StoragePermissionResult`.
     */
    data object RequestStoragePermission : AnnotateEffect
}
