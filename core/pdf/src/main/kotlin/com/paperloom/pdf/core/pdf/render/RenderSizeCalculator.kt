/**
 * Bitmap size math for page rendering (`core:pdf`, P4.2). Pure Kotlin, JVM-tested.
 */
package com.paperloom.pdf.core.pdf.render

import com.paperloom.pdf.core.model.pdf.PageSize
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sqrt

/** Bitmap dimensions in pixels. */
internal data class PixelSize(val width: Int, val height: Int) {

    /** Total pixels, as Long so large sizes can't overflow. */
    val pixels: Long get() = width.toLong() * height
}

/** Computes the bitmap size for a page render request. */
internal object RenderSizeCalculator {

    /**
     * 16.7 M pixels (4096 × 4096) = 64 MB as ARGB_8888. Larger bitmaps risk OOM on mid-range
     * phones and exceed what `RecordingCanvas` will draw (~100 MB, "trying to draw too large
     * bitmap" crash), so bigger requests are scaled down to this budget.
     */
    const val MAX_PIXELS = 4096L * 4096

    /**
     * The largest size with [page]'s aspect ratio that fits inside [maxWidthPx] × [maxHeightPx]
     * and within [maxPixels]. Each side is at least 1 px.
     *
     * @throws IllegalArgumentException if a bound or the page size is not positive (a caller bug).
     */
    fun fit(page: PageSize, maxWidthPx: Int, maxHeightPx: Int, maxPixels: Long = MAX_PIXELS): PixelSize {
        require(maxWidthPx > 0 && maxHeightPx > 0) { "Bounds must be positive" }
        require(page.widthPt > 0f && page.heightPt > 0f) { "Page size must be positive" }
        // Scale so the limiting side fills its bound; floor so we never exceed the bound by
        // a rounding pixel.
        val scale = minOf(maxWidthPx / page.widthPt.toDouble(), maxHeightPx / page.heightPt.toDouble())
        var width = max(1.0, floor(page.widthPt * scale))
        var height = max(1.0, floor(page.heightPt * scale))
        if (width * height > maxPixels) {
            // Shrink both sides by the same factor so the area lands on the budget.
            val shrink = sqrt(maxPixels / (width * height))
            width = max(1.0, floor(width * shrink))
            height = max(1.0, floor(height * shrink))
        }
        return PixelSize(width.toInt(), height.toInt())
    }

    /** [fit] with only a width bound: thumbnails take whatever height the page needs. */
    fun fitWidth(page: PageSize, widthPx: Int, maxPixels: Long = MAX_PIXELS): PixelSize =
        fit(page, widthPx, Int.MAX_VALUE, maxPixels)
}
