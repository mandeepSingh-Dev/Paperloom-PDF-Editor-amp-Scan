/**
 * Pictures in a create tool's list and the edits made to them (`feature:tools-create`, Phase 10).
 *
 * Shared by Images to PDF (P10.1) and Scan review (P10.3): a [PictureItem] gives each picture a
 * stable key (grid keys, drag, the editor) on top of its `ImagePage` (URI + rotation + crop +
 * filter). [PictureEdit] is the crop / rotate editor's in-progress state, owned by each screen's
 * ViewModel so the editor dialog stays stateless. Pure functions; no Android types.
 */
package com.paperloom.pdf.feature.tools.create.common

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ImagePage

/**
 * One picture in the list.
 *
 * @property key stable id for the grid and the editor (never reused within a screen).
 * @property page the picture and its edits. User data (URI): never logged.
 */
@Immutable
data class PictureItem(val key: Long, val page: ImagePage) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "PictureItem($key, $page)"
}

/**
 * The picture being edited in the crop / rotate dialog.
 *
 * @property key which picture.
 * @property page its edits so far (applied to the list only on Done).
 */
@Immutable
data class PictureEdit(val key: Long, val page: ImagePage) {
    /** The frame to draw: the stored crop or the whole picture. */
    val frame: CropRect get() = page.crop ?: CropRect.Full

    /** A quarter turn clockwise (the crop turns with the picture). */
    fun rotatedRight(): PictureEdit = copy(page = page.rotatedClockwise())

    /** A quarter turn counter-clockwise: three clockwise turns, so the crop maths stays in one place. */
    fun rotatedLeft(): PictureEdit = copy(page = page.rotatedClockwise().rotatedClockwise().rotatedClockwise())

    /** The frame moved to [crop]; a frame covering everything is stored as "no crop". */
    fun cropped(crop: CropRect): PictureEdit = copy(page = page.copy(crop = crop.normalized()))

    /** Crop cleared (whole picture). */
    fun cropReset(): PictureEdit = copy(page = page.copy(crop = null))

    /** Hides the URI (ADR-007). */
    override fun toString(): String = "PictureEdit($key, $page)"
}

/** This list with the item at [from] moved to [to]; unchanged when either index is out of range. */
internal fun List<PictureItem>.moved(from: Int, to: Int): List<PictureItem> {
    if (from !in indices || to !in indices || from == to) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

/** This list with [key]'s page replaced by [page]. */
internal fun List<PictureItem>.withPage(key: Long, page: ImagePage): List<PictureItem> =
    map { if (it.key == key) it.copy(page = page) else it }

/** The pages in list order (what the options carry). */
internal val List<PictureItem>.pages: List<ImagePage> get() = map { it.page }
