/**
 * PDF space ↔ page space for one page (`core:model`, P11.1 CoordinateMapper).
 *
 * Built by `core:pdf` from a page's crop box and `/Rotate` (P11.5 and the viewer repository) and
 * used by [CoordinateMapper]. It knows nothing about zoom or scrolling — that is [PageViewport]'s
 * job — so it stays the same for a page all the time it is open.
 *
 * What the user sees of a page is its **crop box** (the platform PdfRenderer and Chrome both show
 * only that), turned clockwise by `/Rotate`. Writing an annotation where the finger was therefore
 * means undoing both: the rotation, then the crop box's offset inside the media box. Cropped pages
 * whose crop box doesn't start at 0,0 and rotated scans are where other apps put ink in the wrong
 * place; this class is the single place that math lives. Pure Kotlin.
 */
package com.paperloom.pdf.core.model.geometry

import com.paperloom.pdf.core.model.search.NormalizedRect

/**
 * The geometry of one page.
 *
 * @property cropBox the page's crop box in PDF space (falls back to the media box when the file
 *   has none; `PDPage.getCropBox()` already does that). Must have a positive width and height.
 * @property rotation the page's `/Rotate`.
 */
data class PageGeometry(val cropBox: PdfRect, val rotation: PageRotation) {

    init {
        require(cropBox.width > 0f && cropBox.height > 0f) { "Crop box must have a positive size" }
    }

    /** Width of the page as displayed, in points (the crop box height when sideways). */
    val displayedWidth: Float get() = if (rotation.isSideways) cropBox.height else cropBox.width

    /** Height of the page as displayed, in points. */
    val displayedHeight: Float get() = if (rotation.isSideways) cropBox.width else cropBox.height

    /**
     * Where a PDF-space point appears on the displayed page.
     *
     * Step 1 moves to crop-box coordinates `u, v` (origin at the crop box's bottom-left, y up).
     * Step 2 turns them clockwise by the rotation, with W, H the crop box's width and height:
     * - 0°: `(u, H − v)` — only the y axis flips from up to down.
     * - 90°: `(v, u)` — the stored top edge (v = H) lands on the displayed right edge (x = H).
     * - 180°: `(W − u, v)` — both axes reverse, and the y flip cancels one of them.
     * - 270°: `(H − v, W − u)` — the stored top edge lands on the displayed left edge.
     * Points outside the crop box map outside the displayed page (no clamping), so callers can
     * tell a miss from a hit with [contains].
     *
     * @param point a point in PDF space.
     * @return the same point in page space.
     */
    fun toPage(point: PdfPoint): PagePoint {
        val u = point.x - cropBox.left
        val v = point.y - cropBox.bottom
        val w = cropBox.width
        val h = cropBox.height
        return when (rotation) {
            PageRotation.None -> PagePoint(u, h - v)
            PageRotation.Clockwise90 -> PagePoint(v, u)
            PageRotation.Half180 -> PagePoint(w - u, v)
            PageRotation.Clockwise270 -> PagePoint(h - v, w - u)
        }
    }

    /**
     * The PDF-space point under a point of the displayed page; the exact inverse of [toPage].
     *
     * Solving each case of [toPage] for `u, v` gives:
     * - 0°: `u = x, v = H − y` · 90°: `u = y, v = x` · 180°: `u = W − x, v = y` ·
     *   270°: `u = W − y, v = H − x`; then the crop box's offset is added back.
     *
     * @param point a point in page space.
     * @return the same point in PDF space, ready for an annotation's `/Rect` or `/InkList`.
     */
    fun toPdf(point: PagePoint): PdfPoint {
        val w = cropBox.width
        val h = cropBox.height
        val (u, v) = when (rotation) {
            PageRotation.None -> point.x to h - point.y
            PageRotation.Clockwise90 -> point.y to point.x
            PageRotation.Half180 -> w - point.x to point.y
            PageRotation.Clockwise270 -> w - point.y to h - point.x
        }
        return PdfPoint(u + cropBox.left, v + cropBox.bottom)
    }

    /**
     * A page-space rectangle in PDF space. Quarter turns keep rectangles axis-aligned, so mapping
     * two opposite corners and re-sorting them is exact.
     *
     * @param rect a rectangle on the displayed page.
     * @return the rectangle as a PDF `/Rect` (left ≤ right, bottom ≤ top).
     */
    fun toPdf(rect: PageRect): PdfRect =
        PdfRect.spanning(toPdf(PagePoint(rect.left, rect.top)), toPdf(PagePoint(rect.right, rect.bottom)))

    /**
     * A PDF-space rectangle (for example an existing annotation's `/Rect`) on the displayed page.
     *
     * @param rect a rectangle in PDF space.
     * @return the rectangle in page space (left ≤ right, top ≤ bottom).
     */
    fun toPage(rect: PdfRect): PageRect =
        PageRect.spanning(toPage(PdfPoint(rect.left, rect.bottom)), toPage(PdfPoint(rect.right, rect.top)))

    /**
     * A page-space rectangle as fractions of the displayed page, the form search highlights use.
     *
     * @param rect a rectangle on the displayed page, in points.
     * @return the same rectangle with 0..1 edges (not clamped: off-page parts stay outside 0..1).
     */
    fun toNormalized(rect: PageRect): NormalizedRect = NormalizedRect(
        left = rect.left / displayedWidth,
        top = rect.top / displayedHeight,
        right = rect.right / displayedWidth,
        bottom = rect.bottom / displayedHeight
    )

    /**
     * A fraction-of-page rectangle (for example a search match, P6.5) in page-space points, so text
     * markup (P11.4) can snap to the same text lines search found.
     *
     * @param rect a rectangle with 0..1 edges.
     * @return the same rectangle in points on the displayed page.
     */
    fun fromNormalized(rect: NormalizedRect): PageRect = PageRect(
        left = rect.left * displayedWidth,
        top = rect.top * displayedHeight,
        right = rect.right * displayedWidth,
        bottom = rect.bottom * displayedHeight
    )

    /**
     * True when [point] is on the displayed page (edges included).
     *
     * @param point a point in page space.
     */
    fun contains(point: PagePoint): Boolean =
        point.x in 0f..displayedWidth && point.y in 0f..displayedHeight
}
