/**
 * The file and picture reads behind Annotate's P11.4 objects (`feature:annotate`).
 *
 * Owned by `AnnotateViewModel` (one per screen, on its scope). Calls the `core:domain`
 * `AnnotationContentRepository` (IO inside the repository) and answers with an [ObjectOutcome]: a
 * state change for the ViewModel to apply, or a message for a snackbar. Keeps the ViewModel to
 * sequencing only.
 *
 * Character boxes are read once per page and kept (as page points, through the page's
 * `PageGeometry`): the first text-markup drag on a page starts the read
 * (`AnnotatePlaceEvent.TextLayoutNeeded`), and the drag's end waits for the same read instead of
 * starting a second one. A failed read is forgotten so the next drag tries again. The password is
 * kept in memory for the life of the screen only and never logged (ADR-007, ADR-010).
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.map
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.annotation.AnnotationContentRepository
import com.paperloom.pdf.core.domain.annotation.snapToTextLines
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PageRect
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

/** What a finished read asks the ViewModel to do. */
internal sealed interface ObjectOutcome {
    /** Apply [change] to the current state (it may have moved on while the read ran). */
    class Apply(val change: AnnotateUiState.() -> AnnotateUiState) : ObjectOutcome

    /** Show [text] in a snackbar. */
    data class Message(val text: UiText) : ObjectOutcome
}

/**
 * Reads page text boxes and picture sizes for one open document.
 *
 * @param content the repository (PdfBox / BitmapFactory in `core:pdf`).
 * @param document the open PDF.
 * @param scope the ViewModel's scope; reads are shared between callers through it. Main thread
 *   only (the kept reads are a plain map).
 */
internal class AnnotateContentLoader(
    private val content: AnnotationContentRepository,
    private val document: PdfDocumentRef,
    private val scope: CoroutineScope
) {
    /** The password that opened the document, set once it is known. Never logged. */
    var password: String? = null

    private val reads = HashMap<Int, Deferred<AppResult<List<NormalizedRect>>>>()

    /**
     * Loads page [pageIndex]'s character boxes for the live preview.
     *
     * @return the change that keeps them, or null when the read failed (the drag's end reports it).
     */
    suspend fun textLayout(pageIndex: Int, geometry: PageGeometry): ObjectOutcome? =
        when (val boxes = glyphs(pageIndex, geometry)) {
            is AppResult.Success -> ObjectOutcome.Apply { withTextLayout(pageIndex, boxes.value) }
            is AppResult.Failure -> null
        }

    /**
     * Snaps a finished markup drag to the text lines under it.
     *
     * @return the change adding the markup; E26 "No text found" for a page without text; a hint
     *   when the drag didn't start on text; or the read's error (E01, E02, E20, E21, E22, E03, E40).
     */
    suspend fun markup(event: AnnotatePlaceEvent.MarkupFinished, geometry: PageGeometry): ObjectOutcome =
        when (val boxes = glyphs(event.pageIndex, geometry)) {
            is AppResult.Failure -> ObjectOutcome.Message(boxes.error.toUiMessage().body)
            is AppResult.Success -> {
                val lines = snapToTextLines(boxes.value, event.start, event.end, event.reachPt)
                when {
                    boxes.value.isEmpty() -> ObjectOutcome.Message(AppError.NoText().toUiMessage().body)
                    lines.isEmpty() -> ObjectOutcome.Message(UiText.Resource(R.string.annotate_markup_miss))
                    else -> ObjectOutcome.Apply {
                        withTextLayout(event.pageIndex, boxes.value).withMarkup(event.pageIndex, lines)
                    }
                }
            }
        }

    /**
     * Reads a chosen picture's size and places it.
     *
     * @param uri the picture's content URI. Never logged.
     * @return the change adding the picture, or its error (E01, E02, E04, E40).
     */
    suspend fun image(placement: ObjectPlacement, uri: String): ObjectOutcome =
        when (val size = content.pictureSize(uri)) {
            is AppResult.Failure -> ObjectOutcome.Message(size.error.toUiMessage().body)
            is AppResult.Success -> ObjectOutcome.Apply { withImage(placement, uri, size.value) }
        }

    /** Page [pageIndex]'s boxes in page points, read once and shared by every caller. */
    private suspend fun glyphs(pageIndex: Int, geometry: PageGeometry): AppResult<List<PageRect>> {
        val read = reads.getOrPut(pageIndex) { scope.async { content.glyphBoxes(document, password, pageIndex) } }
        val result = read.await()
        if (result is AppResult.Failure) reads.remove(pageIndex)
        return result.map { boxes -> boxes.map(geometry::fromNormalized) }
    }
}
