/**
 * Points and rectangles in the three coordinate spaces of the annotation engine (`core:model`,
 * P11.1 CoordinateMapper).
 *
 * - **PDF space** ([PdfPoint], [PdfRect]): PDF user space in points (1/72 inch) as stored in the
 *   file — origin at the bottom-left of the media box, y grows **up**, the page's `/Rotate` NOT
 *   applied. Annotations (`/Rect`, ink `/InkList`, `/QuadPoints`) are written in this space (P11.5).
 * - **Page space** ([PagePoint], [PageRect]): the page as the user sees it, in points — only the
 *   crop box, already turned by `/Rotate`, origin at the displayed top-left, y grows **down**.
 *   Annotation shapes are kept in this space while editing (P11.2), so they survive zoom and
 *   scrolling unchanged. `search/NormalizedRect` is the same space divided by the page size.
 * - **Screen space** ([ScreenPoint]): pixels on the phone, origin at the top-left of the view that
 *   draws the pages, y grows down. What fingers touch and what Canvas draws.
 *
 * [PageGeometry] converts PDF ↔ page space, [PageViewport] page ↔ screen space, and
 * [CoordinateMapper] chains the two. Separate types per space let the compiler catch a PDF point
 * passed where a screen point is expected. Pure Kotlin, no Android types. The PDF and page types
 * are `@Serializable` so the annotation draft (P11.6) can be saved as JSON.
 */
package com.paperloom.pdf.core.model.geometry

import kotlin.math.max
import kotlin.math.min
import kotlinx.serialization.Serializable

/**
 * A point in PDF user space.
 *
 * @property x points from the media box's left edge.
 * @property y points from the media box's bottom edge (up is positive).
 */
@Serializable
data class PdfPoint(val x: Float, val y: Float)

/**
 * An axis-aligned rectangle in PDF user space, like a PDF `/Rect` array.
 *
 * @property left smallest x.
 * @property bottom smallest y.
 * @property right largest x.
 * @property top largest y.
 */
@Serializable
data class PdfRect(val left: Float, val bottom: Float, val right: Float, val top: Float) {

    /** Width in points (never negative for a rectangle built with [spanning]). */
    val width: Float get() = right - left

    /** Height in points. */
    val height: Float get() = top - bottom

    /** Companion: building from corners. */
    companion object {
        /**
         * The smallest rectangle holding both corners, in any order.
         *
         * @param a one corner.
         * @param b the opposite corner.
         * @return a rectangle with left ≤ right and bottom ≤ top.
         */
        fun spanning(a: PdfPoint, b: PdfPoint): PdfRect =
            PdfRect(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y))
    }
}

/**
 * A point on the displayed page (crop box, rotated), in points from its top-left corner.
 *
 * @property x points from the displayed left edge.
 * @property y points from the displayed top edge (down is positive).
 */
@Serializable
data class PagePoint(val x: Float, val y: Float)

/**
 * An axis-aligned rectangle on the displayed page, in points.
 *
 * @property left left edge.
 * @property top top edge (smaller y).
 * @property right right edge.
 * @property bottom bottom edge (larger y).
 */
@Serializable
data class PageRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {

    /** Width in points. */
    val width: Float get() = right - left

    /** Height in points. */
    val height: Float get() = bottom - top

    /** Companion: building from corners. */
    companion object {
        /**
         * The smallest rectangle holding both corners, in any order.
         *
         * @param a one corner.
         * @param b the opposite corner.
         * @return a rectangle with left ≤ right and top ≤ bottom.
         */
        fun spanning(a: PagePoint, b: PagePoint): PageRect =
            PageRect(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y))
    }
}

/**
 * A point on the screen, in pixels from the top-left of the view that draws the pages.
 *
 * @property x pixels from the left.
 * @property y pixels from the top.
 */
data class ScreenPoint(val x: Float, val y: Float)
