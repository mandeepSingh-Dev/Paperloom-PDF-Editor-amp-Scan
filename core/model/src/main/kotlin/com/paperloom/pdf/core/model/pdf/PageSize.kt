/**
 * Size of one PDF page in points (1/72 inch) (`core:model`, P4.2).
 *
 * Used by the page renderer to compute bitmap sizes and, later, by the viewer to lay out pages
 * before their bitmaps exist.
 */
package com.paperloom.pdf.core.model.pdf

/**
 * Page dimensions in PDF points, as displayed.
 *
 * @property widthPt width in points; positive.
 * @property heightPt height in points; positive.
 */
data class PageSize(val widthPt: Float, val heightPt: Float) {

    /** Width divided by height; > 1 for landscape pages. */
    val aspectRatio: Float get() = widthPt / heightPt
}
