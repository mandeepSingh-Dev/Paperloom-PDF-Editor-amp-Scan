/**
 * Page-space geometry of Annotate's objects (`feature:annotate`, P11.4).
 *
 * Where a new stamp, picture or text box goes, how a corner drag resizes a selection and how far a
 * move may go, all in page points (P11.1 page space: the displayed page, y down). Used by the
 * placement reducers and by the selection gestures in `SelectionInput.kt`, so the preview and the
 * committed edit agree. Pure functions.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.PictureSize
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * A corner of a selection box, where a resize handle sits.
 *
 * @property isLeft on the left edge.
 * @property isTop on the top edge.
 */
internal enum class Corner(val isLeft: Boolean, val isTop: Boolean) {
    /** Top-left. */
    TopLeft(isLeft = true, isTop = true),

    /** Top-right. */
    TopRight(isLeft = false, isTop = true),

    /** Bottom-left. */
    BottomLeft(isLeft = true, isTop = false),

    /** Bottom-right. */
    BottomRight(isLeft = false, isTop = false)
}

/** The position of [corner] on this rectangle. */
internal fun PageRect.pointAt(corner: Corner): PagePoint =
    PagePoint(if (corner.isLeft) left else right, if (corner.isTop) top else bottom)

/**
 * This rectangle resized by dragging [corner] to [finger]; the opposite corner stays put.
 *
 * Each side is at least [ObjectLayout.MIN_SIZE_PT]. With [keepAspect] (pictures) the shape stays
 * the same: the smaller of the two scale factors wins, so the box never outgrows the finger. The
 * corner never flips past the fixed one: dragging across just makes the box small.
 *
 * @param finger where the finger is, already on the page.
 * @return the new bounds.
 */
internal fun PageRect.resizedFrom(corner: Corner, finger: PagePoint, keepAspect: Boolean): PageRect {
    val fixed = pointAt(Corner.entries.first { it.isLeft != corner.isLeft && it.isTop != corner.isTop })
    var width = max(abs(finger.x - fixed.x), ObjectLayout.MIN_SIZE_PT)
    var height = max(abs(finger.y - fixed.y), ObjectLayout.MIN_SIZE_PT)
    if (keepAspect && this.width > 0f && this.height > 0f) {
        val ratio = this.width / this.height
        if (width / height > ratio) width = height * ratio else height = width / ratio
    }
    val newLeft = if (corner.isLeft) fixed.x - width else fixed.x
    val newTop = if (corner.isTop) fixed.y - height else fixed.y
    return PageRect(newLeft, newTop, newLeft + width, newTop + height)
}

/**
 * The move ([dx], [dy]) limited so [bounds] stays on the page. A box already wider (or taller)
 * than the page can't move that way at all.
 *
 * @return the allowed move as (dx, dy) in page points.
 */
internal fun clampedMove(bounds: PageRect, dx: Float, dy: Float, geometry: PageGeometry): Pair<Float, Float> {
    val minX = -bounds.left
    val maxX = geometry.displayedWidth - bounds.right
    val minY = -bounds.top
    val maxY = geometry.displayedHeight - bounds.bottom
    val x = if (minX <= maxX) dx.coerceIn(minX, maxX) else 0f
    val y = if (minY <= maxY) dy.coerceIn(minY, maxY) else 0f
    return x to y
}

/** The smallest rectangle around every annotation's bounds, or null for none. */
internal fun List<Annotation>.unionBounds(): PageRect? = map { it.bounds }.reduceOrNull { a, b ->
    PageRect(min(a.left, b.left), min(a.top, b.top), max(a.right, b.right), max(a.bottom, b.bottom))
}

/**
 * Height a text box needs for [text] at [fontPt] in a box [widthPt] wide, estimated from an
 * average character width (the box is sized before it is drawn; the user can resize it).
 */
internal fun textBoxHeight(text: String, fontPt: Float, widthPt: Float): Float {
    val inner = (widthPt - 2f * ObjectLayout.TEXT_PADDING_PT).coerceAtLeast(fontPt)
    val charsPerLine = max(1, (inner / (fontPt * ObjectLayout.TEXT_AVERAGE_CHAR_WIDTH)).toInt())
    val lines = text.split('\n').sumOf { max(1, ceil(it.length / charsPerLine.toFloat()).toInt()) }
    return lines * fontPt * ObjectLayout.TEXT_LINE_HEIGHT + 2f * ObjectLayout.TEXT_PADDING_PT
}

/** Where a picture of [size] goes when tapped at [point]: its own shape, centred, on the page. */
internal fun pictureRect(size: PictureSize, point: PagePoint, geometry: PageGeometry): PageRect {
    val pageShort = min(geometry.displayedWidth, geometry.displayedHeight)
    val longSide = min(ObjectLayout.IMAGE_LONG_SIDE_PT, pageShort * ObjectLayout.IMAGE_MAX_PAGE_SHARE)
    val ratio = size.aspectRatio
    val width = if (ratio >= 1f) longSide else longSide * ratio
    val height = if (ratio >= 1f) longSide / ratio else longSide
    return centredRect(point, width, height).keptOn(geometry)
}

/** A [width] × [height] rectangle centred on [point]. */
internal fun centredRect(point: PagePoint, width: Float, height: Float): PageRect =
    PageRect(point.x - width / 2f, point.y - height / 2f, point.x + width / 2f, point.y + height / 2f)

/**
 * This rectangle shifted (not resized) so it lies on the page; one bigger than the page sits at
 * its top-left corner.
 */
internal fun PageRect.keptOn(geometry: PageGeometry): PageRect {
    val dx = when {
        width >= geometry.displayedWidth || left < 0f -> -left
        right > geometry.displayedWidth -> geometry.displayedWidth - right
        else -> 0f
    }
    val dy = when {
        height >= geometry.displayedHeight || top < 0f -> -top
        bottom > geometry.displayedHeight -> geometry.displayedHeight - bottom
        else -> 0f
    }
    return PageRect(left + dx, top + dy, right + dx, bottom + dy)
}
