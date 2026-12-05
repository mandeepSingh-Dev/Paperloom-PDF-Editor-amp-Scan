/**
 * State types of Annotate's text markup and objects (`feature:annotate`, P11.4).
 *
 * Part of `AnnotateUiState`: which markup the Highlight tool makes ([MarkupChoice]), what the Note
 * tool places ([PlaceChoice]), where a tap asked for a picture ([ObjectPlacement]) and the text
 * dialog that is open ([TextEntry]). Page-point layout values of the objects live in
 * [ObjectLayout] so placing (`AnnotatePlacement.kt`) and drawing (`ObjectDrawing.kt`) agree, and
 * so the P11.5 writer can match them. Pure values; text is user content and never logged.
 */
package com.paperloom.pdf.feature.annotate

import androidx.annotation.StringRes
import com.paperloom.pdf.core.model.annotation.AnnotationId
import com.paperloom.pdf.core.model.annotation.MarkupKind
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.geometry.PagePoint

/**
 * What the Highlight tool makes, shown as chips while it is active.
 *
 * @property label chip text.
 * @property kind the text markup kind, or null for freehand marker ink (the P11.3 highlighter).
 */
enum class MarkupChoice(@param:StringRes val label: Int, val kind: MarkupKind?) {
    /** Freehand see-through ink, as in P11.3 (the default, so nothing changes for P11.3 users). */
    Marker(R.string.annotate_markup_marker, null),

    /** Highlight snapped to text lines. */
    Highlight(R.string.annotate_markup_highlight, MarkupKind.Highlight),

    /** Underline snapped to text lines. */
    Underline(R.string.annotate_markup_underline, MarkupKind.Underline),

    /** Strikethrough snapped to text lines. */
    StrikeOut(R.string.annotate_markup_strike, MarkupKind.StrikeOut)
}

/**
 * What a tap with the Note tool places, shown as chips while it is active.
 *
 * @property label chip text (also the stamp's printed label for stamps).
 * @property stamp the stamp kind, or null for a note or a picture.
 */
enum class PlaceChoice(@param:StringRes val label: Int, val stamp: StampKind? = null) {
    /** A sticky note with a comment. */
    Note(R.string.annotate_place_note),

    /** "APPROVED" stamp. */
    Approved(R.string.annotate_stamp_approved, StampKind.Approved),

    /** "REJECTED" stamp. */
    Rejected(R.string.annotate_stamp_rejected, StampKind.Rejected),

    /** "DRAFT" stamp. */
    Draft(R.string.annotate_stamp_draft, StampKind.Draft),

    /** "CONFIDENTIAL" stamp. */
    Confidential(R.string.annotate_stamp_confidential, StampKind.Confidential),

    /** A picture from the photo picker. */
    Image(R.string.annotate_place_image)
}

/**
 * A spot on a page where something will be placed.
 *
 * @property pageIndex zero-based page.
 * @property point the tap, in page points.
 */
data class ObjectPlacement(val pageIndex: Int, val point: PagePoint)

/** What the text dialog will change when confirmed. */
sealed interface TextTarget {
    /** A new text box at [placement] (top-left corner). */
    data class NewText(val placement: ObjectPlacement) : TextTarget

    /** A new sticky note centred on [placement]. */
    data class NewNote(val placement: ObjectPlacement) : TextTarget

    /** The text box or note [id], already on the page. */
    data class Edit(val id: AnnotationId) : TextTarget
}

/**
 * The open text dialog.
 *
 * @property target what Done changes.
 * @property text what is typed so far. User content: never logged.
 * @property isNote true for a sticky note (new or edited), which changes the dialog's title and
 *   hint; false for a text box.
 */
data class TextEntry(val target: TextTarget, val text: String, val isNote: Boolean) {

    /** Done is offered once something other than spaces is typed. */
    val canConfirm: Boolean get() = text.isNotBlank()

    /** Hides the text (ADR-007). */
    override fun toString(): String = "TextEntry($target, length=${text.length})"
}

/**
 * Page-point sizes of placed objects. They are page content (they end up in the PDF, P11.5), so
 * they are points on the page, not dp tokens, and look the same at every zoom.
 */
internal object ObjectLayout {
    /** A new text box is this wide (narrower when the page is). */
    const val TEXT_BOX_WIDTH_PT = 180f

    /** Space between a text box's edge and its text. */
    const val TEXT_PADDING_PT = 4f

    /** Line height as a multiple of the font size (also used by the writer). */
    const val TEXT_LINE_HEIGHT = 1.25f

    /** Average character width as a multiple of the font size, to size a new box before drawing. */
    const val TEXT_AVERAGE_CHAR_WIDTH = 0.55f

    /** A new stamp's size. */
    const val STAMP_WIDTH_PT = 150f

    /** A new stamp's height. */
    const val STAMP_HEIGHT_PT = 44f

    /** A new picture's long side… */
    const val IMAGE_LONG_SIDE_PT = 200f

    /** …but never more than this share of the page's side. */
    const val IMAGE_MAX_PAGE_SHARE = 0.8f

    /** Copy moves the duplicate this far right and down so it doesn't hide the original. */
    const val COPY_OFFSET_PT = 12f

    /** A resize never makes an object smaller than this on either side. */
    const val MIN_SIZE_PT = 8f
}
