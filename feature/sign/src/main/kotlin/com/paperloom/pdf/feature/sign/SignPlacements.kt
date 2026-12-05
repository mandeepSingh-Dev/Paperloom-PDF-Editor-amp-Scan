/**
 * Pure placement maths of Fill & Sign (`feature:sign`, P12.2 signature placement).
 *
 * Every edit is a function from one `SignDocumentState` to the next, in page space (points, top-left
 * origin), so it needs no Android types and the ViewModel only applies it. Rules:
 * - **Locked ratio:** a signature's box always keeps its PNG's width / height; pinching scales it
 *   about its centre, a corner handle scales it about the opposite corner.
 * - **Stays on the page:** every result is shrunk to fit and shifted inside its page; it can't be
 *   made smaller than [MIN_WIDTH_PT] wide.
 * - **Apply to all pages:** one placement with `allPages` set; [toAnnotations] expands it to one
 *   picture per page at save, fitted into each page (pages may differ in size).
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationId
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PageRect
import kotlin.math.min

/**
 * Drops a saved signature on the page most in view: centred across, low on the page (where
 * signature lines usually are), [DROP_WIDTH_SHARE] of the page wide, and selected.
 *
 * @param imageUri the signature's PNG.
 * @param ratio the PNG's width / height.
 * @return the new state, or this one when no page is open.
 */
internal fun SignDocumentState.withDropped(imageUri: String, ratio: Float): SignDocumentState {
    val index = visiblePage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    val page = pages.getOrNull(index)?.geometry ?: return this
    val safeRatio = if (ratio > 0f && ratio.isFinite()) ratio else DEFAULT_RATIO
    val width = clampWidth(page.displayedWidth * DROP_WIDTH_SHARE, safeRatio, page)
    val height = width / safeRatio
    val left = (page.displayedWidth - width) / 2f
    val top = (page.displayedHeight - height) * DROP_TOP_SHARE
    val id = (placed.maxOfOrNull { it.id } ?: 0L) + 1L
    val signature = PlacedSignature(id, index, PageRect(left, top, left + width, top + height), imageUri)
    return copy(placed = placed + signature, selectedId = id)
}

/** Signature [id] moved by [dx], [dy] points (one-finger drag), kept on its page. */
internal fun SignDocumentState.withMoved(id: Long, dx: Float, dy: Float): SignDocumentState =
    edit(id) { rect, _ -> PageRect(rect.left + dx, rect.top + dy, rect.right + dx, rect.bottom + dy) }

/** Signature [id] scaled by [factor] about its centre (pinch), ratio locked. */
internal fun SignDocumentState.withScaled(id: Long, factor: Float): SignDocumentState = edit(id) { rect, page ->
    val ratio = rect.width / rect.height
    val width = clampWidth(rect.width * factor, ratio, page)
    val height = width / ratio
    val centerX = (rect.left + rect.right) / 2f
    val centerY = (rect.top + rect.bottom) / 2f
    PageRect(centerX - width / 2f, centerY - height / 2f, centerX + width / 2f, centerY + height / 2f)
}

/** Signature [event]'s corner dragged: it grows or shrinks about the opposite corner, ratio locked. */
internal fun SignDocumentState.withCornerDragged(event: SignPlaceEvent.CornerDragged): SignDocumentState =
    edit(event.id) { rect, page ->
        val ratio = rect.width / rect.height
        val corner = event.corner
        val signX = if (corner.isLeft) -1f else 1f
        val signY = if (corner.isTop) -1f else 1f
        // The width the finger asks for sideways and, through the ratio, up / down; their mean keeps
        // a diagonal drag smooth whichever way the finger leans.
        val wanted = ((rect.width + signX * event.dxPt) + (rect.height + signY * event.dyPt) * ratio) / 2f
        val width = clampWidth(wanted, ratio, page)
        val height = width / ratio
        val left = if (corner.isLeft) rect.right - width else rect.left
        val top = if (corner.isTop) rect.bottom - height else rect.top
        PageRect(left, top, left + width, top + height)
    }

/** Signature [id] removed (the selection clears if it was selected). */
internal fun SignDocumentState.withRemoved(id: Long): SignDocumentState =
    copy(placed = placed.filterNot { it.id == id }, selectedId = selectedId.takeUnless { it == id })

/** "Apply to all pages" flipped for the selected signature; nothing when none is selected. */
internal fun SignDocumentState.withAllPagesToggled(): SignDocumentState {
    val target = selected ?: return this
    return copy(placed = placed.map { if (it.id == target.id) it.copy(allPages = !it.allPages) else it })
}

/**
 * The placed signatures as transparent pictures for the P11.5 writer: one per page they show on,
 * fitted into that page.
 *
 * @return the pictures in placement order (later ones drawn on top).
 */
internal fun SignDocumentState.toAnnotations(): List<Annotation.Image> {
    var nextId = 1L
    val ink = Color.Black.toArgb()
    return placed.flatMap { signature ->
        val indices = if (signature.allPages) pages.indices.toList() else listOf(signature.pageIndex)
        indices.mapNotNull { index ->
            pages.getOrNull(index)?.let { page ->
                val rect = signature.rect.keptInside(page.geometry)
                Annotation.Image(AnnotationId(nextId++), index, ink, rect, signature.imageUri, transparent = true)
            }
        }
    }
}

/** Applies [change] to signature [id]'s box and keeps the result on its page. */
private fun SignDocumentState.edit(id: Long, change: (PageRect, PageGeometry) -> PageRect): SignDocumentState {
    val target = placed.firstOrNull { it.id == id }
    val page = target?.let { pages.getOrNull(it.pageIndex)?.geometry }
    if (target == null || page == null) return this
    val rect = change(target.rect, page).keptInside(page)
    return copy(placed = placed.map { if (it.id == id) it.copy(rect = rect) else it })
}

/**
 * [width] limited to what fits on [page] at [ratio] (never taller or wider than the page) and to
 * at least [MIN_WIDTH_PT] (or the page's limit, if that is smaller).
 */
private fun clampWidth(width: Float, ratio: Float, page: PageGeometry): Float {
    val max = min(page.displayedWidth, page.displayedHeight * ratio)
    return width.coerceIn(min(MIN_WIDTH_PT, max), max)
}

/** This box shrunk (ratio kept) to fit [page] and shifted inside it. */
private fun PageRect.keptInside(page: PageGeometry): PageRect {
    val pageWidth = page.displayedWidth
    val pageHeight = page.displayedHeight
    val scale = minOf(1f, pageWidth / width, pageHeight / height)
    val newWidth = width * scale
    val newHeight = height * scale
    // coerceAtLeast: float rounding can leave a hair below zero.
    val newLeft = left.coerceIn(0f, (pageWidth - newWidth).coerceAtLeast(0f))
    val newTop = top.coerceIn(0f, (pageHeight - newHeight).coerceAtLeast(0f))
    return PageRect(newLeft, newTop, newLeft + newWidth, newTop + newHeight)
}

/** Smallest width of a placed signature, in points (about 8 mm: still legible as initials). */
private const val MIN_WIDTH_PT = 24f

/** A dropped signature is this share of the page's width… */
private const val DROP_WIDTH_SHARE = 0.4f

/** …placed this far down the free space (0 = top, 1 = bottom). */
private const val DROP_TOP_SHARE = 0.75f

/** Width / height used if a PNG's size can't be read sensibly (a typical signature). */
private const val DEFAULT_RATIO = 3f
