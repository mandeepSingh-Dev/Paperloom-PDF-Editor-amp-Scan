/**
 * Where a watermark goes on a page (`core:model`, P12.4 Watermark, session 12D).
 *
 * The Watermark screen's live preview (`feature:tools-security`, Compose, pixels) and `core:pdf`
 * `WatermarkProcessor` (PdfBox, points) both place the mark with [WatermarkLayout], so what the preview shows is
 * what the saved file gets. Everything works in the page **as shown**: width × height after the page's own rotation,
 * origin at the top-left corner, y pointing down, angles in degrees clockwise (like `Modifier.rotate` and the canvas
 * `Watermark`'s CSS `rotate(-35deg)`). Sizes are fractions of the page's shorter side, so a mark looks the same on
 * A4, Letter or a phone-sized page. Pure Kotlin; no Android types.
 */
package com.paperloom.pdf.core.model.tool

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.serialization.Serializable

/**
 * One of nine spots on the page for a single (not tiled) watermark. Stored in queued jobs: **never rename**.
 *
 * @property column 0 = left, 1 = centre, 2 = right.
 * @property row 0 = top, 1 = middle, 2 = bottom.
 */
@Serializable
enum class WatermarkPosition(val column: Int, val row: Int) {
    /** Top-left corner. */
    TopLeft(0, 0),

    /** Top edge, centred. */
    TopCenter(1, 0),

    /** Top-right corner. */
    TopRight(2, 0),

    /** Left edge, middle. */
    CenterLeft(0, 1),

    /** The middle of the page (the default). */
    Center(1, 1),

    /** Right edge, middle. */
    CenterRight(2, 1),

    /** Bottom-left corner. */
    BottomLeft(0, 2),

    /** Bottom edge, centred. */
    BottomCenter(1, 2),

    /** Bottom-right corner. */
    BottomRight(2, 2)
}

/**
 * A width and height in the caller's unit (pixels in the preview, points in the PDF).
 *
 * @property width horizontal size.
 * @property height vertical size.
 */
data class WatermarkSize(val width: Float, val height: Float) {
    /** The shorter side; every watermark size is a fraction of it. */
    val shortSide: Float get() = min(width, height)
}

/**
 * The centre of one watermark copy on the shown page (origin top-left, y down).
 *
 * @property x distance from the left edge.
 * @property y distance from the top edge.
 */
data class WatermarkPoint(val x: Float, val y: Float)

/** Sizes, defaults and placement shared by the Watermark preview and the PDF writer. */
object WatermarkLayout {

    /** Text height as a share of the page's shorter side (canvas: 26 px text on a 200 px wide page). */
    const val TEXT_SIZE_FRACTION = 0.12f

    /** Longest a line of text may get, as a share of the shorter side; longer text is drawn smaller. */
    const val MAX_WIDTH_FRACTION = 0.8f

    /** Long side of a picture watermark as a share of the page's shorter side. */
    const val IMAGE_SIZE_FRACTION = 0.4f

    /** Gap between a corner or edge position and the page edge, as a share of the shorter side. */
    const val MARGIN_FRACTION = 0.06f

    /** Space between tiled copies, as a share of the shorter side (rows get twice this). */
    const val TILE_GAP_FRACTION = 0.12f

    /** Opacity the screen starts with (canvas: 32 %). */
    const val DEFAULT_OPACITY = 0.32f

    /** Lowest opacity the slider offers (lighter marks can't be seen on paper). */
    const val MIN_OPACITY = 0.1f

    /** Highest opacity: fully solid. */
    const val MAX_OPACITY = 1f

    /** Most characters a text watermark may have. */
    const val MAX_TEXT_LENGTH = 40

    /** Angle chip: flat. */
    const val ANGLE_FLAT = 0

    /** Angle chip: rising to the right (the canvas default, −35°). */
    const val ANGLE_RISING = -35

    /** Angle chip: falling to the right. */
    const val ANGLE_FALLING = 45

    /** Angle chip: reading top to bottom. */
    const val ANGLE_UPRIGHT = 90

    /** The canvas's four angle chips, in order. */
    val ANGLES: List<Int> = listOf(ANGLE_FLAT, ANGLE_RISING, ANGLE_FALLING, ANGLE_UPRIGHT)

    /** Rows of a tiled watermark are this many gaps apart (lines of text read better with more room). */
    private const val TILE_ROW_GAPS = 2f

    private const val HALF_TURN_DEGREES = 180.0

    /**
     * The text size for a page.
     *
     * @param page the shown page.
     * @param widthPerUnit the text's width at size 1 (font units ÷ 1000 in PdfBox, measured width ÷ size in Compose).
     * @return the text size in the page's unit: [TEXT_SIZE_FRACTION] of the shorter side, smaller when the text would
     *   otherwise be wider than [MAX_WIDTH_FRACTION] of it.
     */
    fun textSize(page: WatermarkSize, widthPerUnit: Float): Float {
        val byPage = page.shortSide * TEXT_SIZE_FRACTION
        return if (widthPerUnit > 0f) min(byPage, page.shortSide * MAX_WIDTH_FRACTION / widthPerUnit) else byPage
    }

    /**
     * The size of a picture watermark on a page.
     *
     * @param page the shown page.
     * @param aspectRatio the picture's width ÷ height (anything not above 0 is treated as square).
     * @return the picture's size, its long side [IMAGE_SIZE_FRACTION] of the page's shorter side.
     */
    fun imageSize(page: WatermarkSize, aspectRatio: Float): WatermarkSize {
        val side = page.shortSide * IMAGE_SIZE_FRACTION
        val ratio = if (aspectRatio > 0f) aspectRatio else 1f
        return if (ratio >= 1f) WatermarkSize(side, side / ratio) else WatermarkSize(side * ratio, side)
    }

    /**
     * Where each copy of the watermark goes.
     *
     * @param page the shown page.
     * @param mark the watermark's unrotated size ([textSize] wide text box or [imageSize]).
     * @param position the spot for a single copy (ignored when [tile] is true).
     * @param angle degrees clockwise.
     * @param tile true to repeat it across the whole page.
     * @return the centres of every copy; each copy is drawn there, turned by [angle].
     */
    fun centres(
        page: WatermarkSize,
        mark: WatermarkSize,
        position: WatermarkPosition,
        angle: Int,
        tile: Boolean
    ): List<WatermarkPoint> =
        if (tile) tileCentres(page, mark, angle) else listOf(anchor(page, mark, position, angle))

    /**
     * The centre of a single copy at [position]: corners and edges keep the **turned** mark [MARGIN_FRACTION] inside
     * the page; a mark too big for that is centred on that axis.
     */
    private fun anchor(
        page: WatermarkSize,
        mark: WatermarkSize,
        position: WatermarkPosition,
        angle: Int
    ): WatermarkPoint {
        val bounds = turnedBounds(mark, angle)
        val margin = page.shortSide * MARGIN_FRACTION
        return WatermarkPoint(
            axis(page.width, bounds.width, margin, position.column),
            axis(page.height, bounds.height, margin, position.row)
        )
    }

    /** Centre on one axis: slot 1 is the middle; slots 0 and 2 go as far out as the mark's extent allows. */
    private fun axis(length: Float, extent: Float, margin: Float, slot: Int): Float {
        val reach = ((length - extent) / 2f - margin).coerceAtLeast(0f)
        return length / 2f + (slot - 1) * reach
    }

    /** Bounding box of [mark] turned by [angle] degrees. */
    private fun turnedBounds(mark: WatermarkSize, angle: Int): WatermarkSize {
        val radians = angle * PI / HALF_TURN_DEGREES
        val c = abs(cos(radians)).toFloat()
        val s = abs(sin(radians)).toFloat()
        return WatermarkSize(mark.width * c + mark.height * s, mark.width * s + mark.height * c)
    }

    /**
     * A grid of copies turned with the text, so rows run along the writing direction. Built around the page centre in
     * the turned frame (odd rows shifted half a step, like bricks), then turned clockwise by [angle] onto the page;
     * copies whose centre falls further than one mark outside the page are dropped. On a y-down page, turning a
     * point clockwise is x' = x·cos − y·sin, y' = x·sin + y·cos.
     */
    private fun tileCentres(page: WatermarkSize, mark: WatermarkSize, angle: Int): List<WatermarkPoint> {
        val gap = page.shortSide * TILE_GAP_FRACTION
        val stepX = mark.width + gap
        val stepY = mark.height + gap * TILE_ROW_GAPS
        val extra = max(mark.width, mark.height)
        val radius = hypot(page.width, page.height) / 2f + extra
        val columns = ceil(radius / stepX).toInt()
        val rows = ceil(radius / stepY).toInt()
        val radians = angle * PI / HALF_TURN_DEGREES
        val c = cos(radians).toFloat()
        val s = sin(radians).toFloat()
        val cx = page.width / 2f
        val cy = page.height / 2f
        val points = ArrayList<WatermarkPoint>()
        for (row in -rows..rows) {
            val shift = if (row % 2 == 0) 0f else stepX / 2f
            for (column in -columns..columns) {
                val dx = column * stepX + shift
                val dy = row * stepY
                val x = cx + dx * c - dy * s
                val y = cy + dx * s + dy * c
                if (abs(x - cx) <= cx + extra && abs(y - cy) <= cy + extra) points += WatermarkPoint(x, y)
            }
        }
        return points
    }
}
