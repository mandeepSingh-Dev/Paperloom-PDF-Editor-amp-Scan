/**
 * Screen ↔ PDF coordinates for one page (`core:model`, P11.1).
 *
 * The one entry point the annotation engine uses to turn a touch into PDF points and back:
 * - P11.3 drawing layer: a finger at a [ScreenPoint] → [screenToPage] while drawing (shapes are
 *   stored in page space, so they keep their place through zoom and scroll) and [pageToScreen] to
 *   draw them.
 * - P11.5 annotation writer: page-space shapes → [pageToPdf] / [pageRectToPdf] for `/InkList`,
 *   `/QuadPoints` and `/Rect`.
 * - Loading existing annotations: [pdfRectToPage] / [pdfToPage].
 * - Hit tests: [screenToPage] then [PageGeometry.contains], with [touchSlopInPoints] for the
 *   finger's radius at the current zoom.
 *
 * It chains [PageGeometry] (crop box + `/Rotate`, fixed per page) and [PageViewport] (zoom +
 * scroll, changes every frame); build a new mapper whenever the viewport changes — it is two
 * references, so that is free. Pure functions, no state, safe on any thread. Lives in `core:model`
 * (not `core:pdf` as BUILD_PLAN first said) so feature modules may use it (ADR-005).
 */
package com.paperloom.pdf.core.model.geometry

/**
 * Converts between screen pixels, displayed-page points and PDF points for one page.
 *
 * @property geometry the page's crop box and rotation.
 * @property viewport where the page is on screen right now.
 */
data class CoordinateMapper(val geometry: PageGeometry, val viewport: PageViewport) {

    /**
     * The PDF-space point under a screen position.
     *
     * @param point a screen position in pixels.
     * @return the point in PDF user space (may be outside the crop box when the touch missed the
     *   page; check with [isOnPage]).
     */
    fun screenToPdf(point: ScreenPoint): PdfPoint = geometry.toPdf(viewport.toPage(point))

    /**
     * Where a PDF-space point is on screen.
     *
     * @param point a point in PDF user space.
     * @return its screen position in pixels.
     */
    fun pdfToScreen(point: PdfPoint): ScreenPoint = viewport.toScreen(geometry.toPage(point))

    /**
     * The displayed-page point under a screen position (how the drawing layer stores strokes).
     *
     * @param point a screen position in pixels.
     * @return the point on the displayed page, in points.
     */
    fun screenToPage(point: ScreenPoint): PagePoint = viewport.toPage(point)

    /**
     * Where a displayed-page point is drawn.
     *
     * @param point a point on the displayed page, in points.
     * @return its screen position in pixels.
     */
    fun pageToScreen(point: PagePoint): ScreenPoint = viewport.toScreen(point)

    /**
     * A displayed-page point in PDF space (for the annotation writer).
     *
     * @param point a point on the displayed page.
     * @return the point in PDF user space.
     */
    fun pageToPdf(point: PagePoint): PdfPoint = geometry.toPdf(point)

    /**
     * A PDF-space point on the displayed page (for loading existing annotations).
     *
     * @param point a point in PDF user space.
     * @return the point on the displayed page.
     */
    fun pdfToPage(point: PdfPoint): PagePoint = geometry.toPage(point)

    /**
     * A displayed-page rectangle as a PDF `/Rect`.
     *
     * @param rect a rectangle on the displayed page.
     * @return the rectangle in PDF user space (left ≤ right, bottom ≤ top).
     */
    fun pageRectToPdf(rect: PageRect): PdfRect = geometry.toPdf(rect)

    /**
     * A PDF `/Rect` on the displayed page.
     *
     * @param rect a rectangle in PDF user space.
     * @return the rectangle on the displayed page (left ≤ right, top ≤ bottom).
     */
    fun pdfRectToPage(rect: PdfRect): PageRect = geometry.toPage(rect)

    /**
     * True when a screen position is on the page (not in the gap between pages or off its edge).
     *
     * @param point a screen position in pixels.
     */
    fun isOnPage(point: ScreenPoint): Boolean = geometry.contains(viewport.toPage(point))

    /**
     * A touch radius in page points at the current zoom, so hit tests feel the same zoomed in and
     * out (48 dp in pixels at 1× is many points; at 4× it is a quarter as many).
     *
     * @param slopPx the radius in screen pixels (for example the 48 dp touch target / 2, in px).
     * @return the radius in page points.
     */
    fun touchSlopInPoints(slopPx: Float): Float = viewport.toPoints(slopPx)
}
