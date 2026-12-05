/**
 * The document part of Fill & Sign's state (`feature:sign`, P12.2 signature placement, canvas
 * `SignPlacement`).
 *
 * Held in `SignUiState.doc` when the route names a document (null in the P12.1 signatures-only
 * mode). Placed signatures are kept in **page space** (`core:model` `PageRect`: the displayed page
 * in points, top-left origin), like Annotate's annotations, so they stay in place at any size and
 * the P11.5 writer maps them to PDF space at save. Every `toString` hides URIs (ADR-007).
 */
package com.paperloom.pdf.feature.sign

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PageRect
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.ui.error.UiMessage

/**
 * One page of the document.
 *
 * @property size the rendered page size (from `ViewerRepository.open`), for the image's shape.
 * @property geometry crop box and `/Rotate` (from `PageGeometryRepository`), for page space.
 */
data class SignPage(val size: PageSize, val geometry: PageGeometry)

/**
 * A signature placed on the document.
 *
 * @property id unique within this screen (1, 2, …).
 * @property pageIndex the page it was dropped on.
 * @property rect where it sits, in page space; its shape always matches the PNG's (locked ratio).
 * @property imageUri the saved signature's transparent PNG (`file://`, app-private). Never logged.
 * @property allPages true to stamp it at the same place on every page ("Apply to all pages", meant
 *   for initials); it then shows on every page and moves on all of them together.
 */
data class PlacedSignature(
    val id: Long,
    val pageIndex: Int,
    val rect: PageRect,
    val imageUri: String,
    val allPages: Boolean = false
) {
    /** True when this signature shows on page [index]. */
    fun isOn(index: Int): Boolean = allPages || pageIndex == index

    /** Hides the URI (ADR-007). */
    override fun toString(): String = "PlacedSignature($id, page=$pageIndex, allPages=$allPages)"
}

/** Where the save sheet writes. */
enum class SignSaveMode {
    /** Replace the original file. */
    Overwrite,

    /** Save a new file in `Download/Paperloom`. */
    Copy
}

/**
 * The save options sheet (canvas `SaveOptions`).
 *
 * @property mode overwrite or copy.
 * @property name the copy's file name (filled in with "<name>_signed" once read).
 * @property nameError why the name can't be used, or null.
 * @property shakeTrigger bumped to shake the name field after a bad name.
 * @property flatten draw the signatures into the pages (the default: they can't be moved or removed
 *   in other apps), or write them as stamp annotations.
 */
data class SignSaveSheet(
    val mode: SignSaveMode = SignSaveMode.Overwrite,
    val name: String = "",
    val nameError: UiText? = null,
    val shakeTrigger: Int = 0,
    val flatten: Boolean = true
)

/**
 * The open document and its placed signatures.
 *
 * @property document the PDF being signed. Never logged.
 * @property pages its pages once open; empty while loading or after an error.
 * @property isLoading true until the pages are open (or failed).
 * @property error why the document couldn't be opened, or null.
 * @property placed the placed signatures, in the order they were dropped (drawn bottom first).
 * @property selectedId the placed signature with the dashed box and handles, or null.
 * @property visiblePage the page most in view; a new signature is dropped there.
 * @property saveSheet the open save options sheet, or null.
 * @property isWriting true while the signed PDF is written.
 * @property showDiscard true while "Discard signatures?" is open.
 */
data class SignDocumentState(
    val document: PdfDocumentRef,
    val pages: List<SignPage> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiMessage? = null,
    val placed: List<PlacedSignature> = emptyList(),
    val selectedId: Long? = null,
    val visiblePage: Int = 0,
    val saveSheet: SignSaveSheet? = null,
    val isWriting: Boolean = false,
    val showDiscard: Boolean = false
) {
    /** The selected placed signature, or null. */
    val selected: PlacedSignature? get() = placed.firstOrNull { it.id == selectedId }

    /** True when leaving would lose placed signatures. */
    val hasUnsaved: Boolean get() = placed.isNotEmpty()

    /** The page image request for page [index] at [widthPx] pixels (kit `PdfPageImage`). */
    fun pageImage(index: Int, widthPx: Int): PdfPageRequest = PdfPageRequest(document, index, widthPx)

    /** Counts only (ADR-007). */
    override fun toString(): String =
        "SignDocumentState(pages=${pages.size}, loading=$isLoading, error=${error?.code}, placed=${placed.size})"
}
