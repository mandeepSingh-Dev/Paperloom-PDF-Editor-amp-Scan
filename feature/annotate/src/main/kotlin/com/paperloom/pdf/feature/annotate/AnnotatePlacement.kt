/**
 * Placing objects and text markup on the Annotate screen (`feature:annotate`, P11.4).
 *
 * Pure functions from the current `AnnotateUiState` to the next one, called by
 * `AnnotateViewModel`. A tap with Text opens the text dialog (`AnnotateTextEdits.kt` adds the box
 * on Done); a tap with Note adds a stamp at once, opens the note dialog, or asks the ViewModel to
 * open the photo picker ([AnnotateUiState.imagePlacement]). Each new object is one undo step, is
 * selected, and switches to the Hand tool so it can be moved or resized right away. Text markup is
 * added from lines `TextMarkupSnapper` found (one undo step, not selected, tool kept: marking up
 * goes line after line).
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.PictureSize
import com.paperloom.pdf.core.model.geometry.PageRect

/** This state after a placement event; the three that read files are handled by the ViewModel. */
internal fun AnnotateUiState.withPlaceEvent(
    event: AnnotatePlaceEvent,
    stampLabel: String? = null
): AnnotateUiState = when (event) {
    is AnnotatePlaceEvent.PageTapped -> withTap(event, stampLabel)
    is AnnotatePlaceEvent.MarkupSelected -> copy(markup = event.choice)
    is AnnotatePlaceEvent.PlaceSelected -> copy(place = event.choice, panels = panels.copy(stamp = null))
    is AnnotatePlaceEvent.TextEntryChanged -> textEntry?.let { copy(textEntry = it.copy(text = event.text)) } ?: this
    AnnotatePlaceEvent.TextEntryConfirmed -> withTextConfirmed()
    AnnotatePlaceEvent.TextEntryDismissed -> copy(textEntry = null)
    // File and picture reads: AnnotateViewModel with AnnotateContentLoader.
    is AnnotatePlaceEvent.TextLayoutNeeded,
    is AnnotatePlaceEvent.MarkupFinished,
    is AnnotatePlaceEvent.ImagePicked -> this
}

/**
 * This state with a picture placed: the picture's own shape, its long side
 * [ObjectLayout.IMAGE_LONG_SIDE_PT] (smaller on small pages), centred on the tap and kept on the
 * page.
 *
 * @param uri the picture's content URI. Never logged.
 * @param size the picture's size, for its shape.
 */
internal fun AnnotateUiState.withImage(placement: ObjectPlacement, uri: String, size: PictureSize): AnnotateUiState {
    val page = pages.getOrNull(placement.pageIndex) ?: return this
    val rect = pictureRect(size, placement.point, page.geometry)
    val color = colorArgb
    return copy(
        editor = editor.add(select = true) { id -> Annotation.Image(id, placement.pageIndex, color, rect, uri) },
        tool = AnnotateTool.Hand
    )
}

/**
 * This state with text markup over [lines] of page [pageIndex], as one undo step.
 *
 * @param lines one rectangle per text line, from `snapToTextLines`; nothing is added when empty.
 */
internal fun AnnotateUiState.withMarkup(pageIndex: Int, lines: List<PageRect>): AnnotateUiState {
    val kind = markup.kind
    if (kind == null || lines.isEmpty() || pageIndex !in pages.indices) return this
    val color = colorArgb
    return copy(editor = editor.add { id -> Annotation.TextMarkup(id, pageIndex, color, kind, lines) })
}

/** This state with page [pageIndex]'s character boxes (page points) kept for snapping. */
internal fun AnnotateUiState.withTextLayout(pageIndex: Int, boxes: List<PageRect>): AnnotateUiState =
    copy(textLayouts = textLayouts + (pageIndex to boxes))

/** A tap on a page: what it does depends on the tool and, for Note, the chosen chip. */
private fun AnnotateUiState.withTap(event: AnnotatePlaceEvent.PageTapped, stampLabel: String?): AnnotateUiState {
    val placement = ObjectPlacement(event.pageIndex, event.point)
    return when {
        event.pageIndex !in pages.indices -> this
        tool == AnnotateTool.Hand -> withHandTap(event)
        tool == AnnotateTool.Text -> copy(textEntry = TextEntry(TextTarget.NewText(placement), "", isNote = false))
        tool != AnnotateTool.Note -> this
        panels.stamp != null -> withStamp(placement, stampLabel)
        place == PlaceChoice.Note -> copy(textEntry = TextEntry(TextTarget.NewNote(placement), "", isNote = true))
        place == PlaceChoice.Image -> copy(imagePlacement = placement)
        else -> withStamp(placement, stampLabel)
    }
}

/** This state with the chosen stamp centred on [placement], kept on the page. */
private fun AnnotateUiState.withStamp(placement: ObjectPlacement, stampLabel: String?): AnnotateUiState {
    val kind = panels.stamp?.kind ?: place.stamp ?: return this
    val geometry = pages[placement.pageIndex].geometry
    val rect = centredRect(placement.point, ObjectLayout.STAMP_WIDTH_PT, ObjectLayout.STAMP_HEIGHT_PT)
        .keptOn(geometry)
    val color = colorArgb
    return copy(
        editor = editor.add(select = true) { id ->
            Annotation.Stamp(id, placement.pageIndex, color, kind, rect, stampLabel)
        },
        tool = AnnotateTool.Hand
    )
}
