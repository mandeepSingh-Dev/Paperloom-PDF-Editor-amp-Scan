/**
 * Page space ↔ screen space for one page at the current zoom and scroll (`core:model`, P11.1
 * CoordinateMapper).
 *
 * The annotation layer (P11.3) builds one of these per visible page every frame from the viewer's
 * layout, zoom and scroll, then hands it to [CoordinateMapper]. Unlike [PageGeometry] it changes
 * all the time (pinch, fling), so it is a tiny value object that is cheap to rebuild. Pure Kotlin.
 *
 * Model: the displayed page is drawn as an upright rectangle whose top-left corner is at
 * ([originX], [originY]) on screen and which is [pxPerPoint] pixels per PDF point in both
 * directions (pages are never stretched). Everything else (zoom level, scroll offset, the list's
 * centre-anchored scale) folds into those three numbers; [forZoomedList] does that folding for the
 * viewer's page list.
 */
package com.paperloom.pdf.core.model.geometry

/**
 * Where one displayed page is on screen and how big.
 *
 * @property originX screen x of the displayed page's top-left corner, in pixels (may be negative
 *   when the page is panned partly off screen).
 * @property originY screen y of that corner, in pixels.
 * @property pxPerPoint screen pixels per page point; positive. Combines density, fit-to-width and
 *   zoom.
 */
data class PageViewport(val originX: Float, val originY: Float, val pxPerPoint: Float) {

    init {
        require(pxPerPoint > 0f) { "pxPerPoint must be positive" }
    }

    /**
     * Where a page point is drawn.
     *
     * @param point a point on the displayed page, in points.
     * @return its screen position in pixels.
     */
    fun toScreen(point: PagePoint): ScreenPoint =
        ScreenPoint(originX + point.x * pxPerPoint, originY + point.y * pxPerPoint)

    /**
     * The page point under a screen position (the inverse of [toScreen]).
     *
     * @param point a screen position in pixels, e.g. a touch.
     * @return the point on the displayed page, in points; may lie off the page.
     */
    fun toPage(point: ScreenPoint): PagePoint =
        PagePoint((point.x - originX) / pxPerPoint, (point.y - originY) / pxPerPoint)

    /**
     * A screen length in page points, e.g. a stroke width or the finger's hit radius.
     *
     * @param px a length in pixels.
     * @return the length in points.
     */
    fun toPoints(px: Float): Float = px / pxPerPoint

    /**
     * A page length in screen pixels, e.g. to draw a 2 pt pen stroke at the current zoom.
     *
     * @param points a length in points.
     * @return the length in pixels.
     */
    fun toPixels(points: Float): Float = points * pxPerPoint

    /** Companion: building a viewport from the viewer's layout. */
    companion object {
        /**
         * The viewport of a page in the viewer's zoomable page list (`ViewerZoomState`, P6.1).
         *
         * The viewer scales its whole list around the list's centre and shifts it sideways, so a
         * point at list position `(lx, ly)` (unscaled layout pixels, scroll already applied) is on
         * screen at `x = W/2 + (lx − W/2)·zoom + offsetX` and `y = H/2 + (ly − H/2)·zoom`. Applying
         * that to the page's top-left corner gives the origin; the page's unscaled width in pixels
         * divided by its displayed width in points, times zoom, gives the scale.
         *
         * @param pageLeft the page's left edge in the list's unscaled layout, in pixels.
         * @param pageTop the page's top edge in the list's unscaled layout after scrolling, in pixels.
         * @param pageWidthPx the page's unscaled laid-out width in pixels; positive.
         * @param displayedWidthPt the page's displayed width in points ([PageGeometry.displayedWidth]).
         * @param listWidth the list's width in pixels.
         * @param listHeight the list's height in pixels.
         * @param zoom the list's scale (1 = fit width).
         * @param offsetX the list's sideways shift in screen pixels.
         * @return the page's viewport.
         */
        @Suppress("LongParameterList") // Mirrors the viewer's layout values one to one.
        fun forZoomedList(
            pageLeft: Float,
            pageTop: Float,
            pageWidthPx: Float,
            displayedWidthPt: Float,
            listWidth: Float,
            listHeight: Float,
            zoom: Float,
            offsetX: Float
        ): PageViewport {
            val centreX = listWidth / 2f
            val centreY = listHeight / 2f
            return PageViewport(
                originX = centreX + (pageLeft - centreX) * zoom + offsetX,
                originY = centreY + (pageTop - centreY) * zoom,
                pxPerPoint = pageWidthPx / displayedWidthPt * zoom
            )
        }
    }
}
