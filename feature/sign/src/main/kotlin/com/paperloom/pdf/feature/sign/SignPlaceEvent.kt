/**
 * Placement and save events of Fill & Sign (`feature:sign`, P12.2 signature placement, canvas
 * `SignPlacement`, `SaveOptions`).
 *
 * Two families, so neither reducer's `when` grows too large: [SignPlaceEvent] (drop, select, drag,
 * pinch, corner resize, remove, apply to all pages; reduced by `SignPlacementFlow`) and
 * [SignSaveEvent] (Done, the save options sheet, the discard dialog; reduced by `SignSaveFlow`).
 * Drag and pinch events arrive once per frame with the change since the last frame, in page points.
 */
package com.paperloom.pdf.feature.sign

/** A corner of a placed signature's box (the round resize handles). */
enum class PlaceCorner(val isLeft: Boolean, val isTop: Boolean) {
    /** Top-left. */
    TopLeft(isLeft = true, isTop = true),

    /** Top-right (the remove button sits just outside it). */
    TopRight(isLeft = false, isTop = true),

    /** Bottom-left. */
    BottomLeft(isLeft = true, isTop = false),

    /** Bottom-right. */
    BottomRight(isLeft = false, isTop = false)
}

/** Placing and editing signatures on the pages. */
sealed interface SignPlaceEvent : SignEvent {
    /** The sheet's "Place signature": drops the selected saved signature on the page in view. */
    data object Place : SignPlaceEvent

    /** Page [index] is now the one most in view. */
    data class PageVisible(val index: Int) : SignPlaceEvent

    /** A placed signature was touched: it becomes the selection. */
    data class Selected(val id: Long) : SignPlaceEvent

    /** A tap on the page away from every signature: clears the selection. */
    data object PageTapped : SignPlaceEvent

    /** One finger dragged signature [id] by [dxPt], [dyPt] page points. */
    data class Moved(val id: Long, val dxPt: Float, val dyPt: Float) : SignPlaceEvent

    /** Two fingers pinched signature [id] by [factor] (about its centre, ratio locked). */
    data class Scaled(val id: Long, val factor: Float) : SignPlaceEvent

    /** Corner [corner] of signature [id] was dragged by [dxPt], [dyPt]; the opposite corner stays. */
    data class CornerDragged(val id: Long, val corner: PlaceCorner, val dxPt: Float, val dyPt: Float) :
        SignPlaceEvent

    /** The red ✕ of signature [id]. */
    data class Removed(val id: Long) : SignPlaceEvent

    /** "Apply to all pages": turns it on or off for the selected signature. */
    data object AllPagesToggled : SignPlaceEvent
}

/** Done, the save options sheet and the discard dialog. */
sealed interface SignSaveEvent : SignEvent {
    /** The dock's Done: opens the save options sheet. */
    data object DoneTapped : SignSaveEvent

    /** The sheet was swiped away or back pressed. */
    data object SheetDismissed : SignSaveEvent

    /** An option card was chosen. */
    data class ModeSelected(val mode: SignSaveMode) : SignSaveEvent

    /** The copy's name was edited. */
    data class NameChanged(val name: String) : SignSaveEvent

    /** The "Flatten signatures" switch. */
    data class FlattenChanged(val flatten: Boolean) : SignSaveEvent

    /** The sheet's Save button. */
    data object SaveConfirmed : SignSaveEvent

    /** Android 9's storage permission answer for a copy to Downloads. */
    data class StoragePermissionResult(val granted: Boolean) : SignSaveEvent

    /** "Discard signatures?" → Discard: leave without saving. */
    data object DiscardConfirmed : SignSaveEvent

    /** "Discard signatures?" → Keep editing (or dismissed). */
    data object DiscardDismissed : SignSaveEvent
}
