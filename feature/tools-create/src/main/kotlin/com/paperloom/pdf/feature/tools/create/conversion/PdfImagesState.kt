/**
 * Image conversion settings and the display-only size estimate.
 */
package com.paperloom.pdf.feature.tools.create.conversion

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImageExportTarget
import com.paperloom.pdf.core.model.tool.MAX_PDF_IMAGE_PIXELS
import com.paperloom.pdf.core.model.tool.PdfImageFormat
import com.paperloom.pdf.core.model.tool.PdfImageResolution
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiMessage
import kotlin.math.roundToInt

/**
 * Configure state of the Canvas PDF to images tool.
 *
 * @property ref picked PDF.
 * @property file source card display data.
 * @property pages page geometry used to estimate raster sizes.
 * @property error catalogue load failure.
 * @property options selected conversion settings.
 */
@Immutable
internal data class PdfImagesState(
    val ref: PdfDocumentRef,
    val file: FileEntry? = null,
    val pages: List<PageGeometry> = emptyList(),
    val error: UiMessage? = null,
    val options: ToolOptions.PdfToImages = ToolOptions.PdfToImages(
        PdfImageFormat.Jpg, PdfImageResolution.Standard, DEFAULT_QUALITY, ImageExportTarget.Gallery
    )
) {
    /** Approximate dimensions of the first page at [resolution]. */
    fun firstPixels(resolution: PdfImageResolution): Pair<Int, Int>? = pages.firstOrNull()?.let { page ->
        val scale = resolution.pixelsPerPoint
        (page.displayedWidth * scale).roundToInt() to (page.displayedHeight * scale).roundToInt()
    }

    /** True if a page appears to exceed the per-page bitmap budget at the requested resolution. */
    val needsLowerResolution: Boolean
        get() = pages.any { it.pixelArea(options.resolution) > MAX_PDF_IMAGE_PIXELS }

    /** Heuristic based on rendered area, encoding and lossy quality. PDF content still controls actual size. */
    val approximateBytes: Long
        get() {
            val ratio = when (options.format) {
                PdfImageFormat.Jpg -> JPEG_BYTES_PER_PIXEL
                PdfImageFormat.Png -> PNG_BYTES_PER_PIXEL
                PdfImageFormat.Webp -> WEBP_BYTES_PER_PIXEL
            }
            val quality = if (options.format == PdfImageFormat.Png) 1.0 else options.quality / QUALITY_DIVISOR
            return (pages.sumOf { it.pixelArea(options.resolution) } * ratio * quality).toLong()
        }

    /** Hides the file reference. */
    override fun toString(): String = "PdfImagesState(${pages.size} pages, $options)"
}

/** Pixel area at [resolution]; used to estimate output and guard the start action before rendering. */
private fun PageGeometry.pixelArea(resolution: PdfImageResolution): Double {
    val scale = resolution.pixelsPerPoint.toDouble()
    return displayedWidth * displayedHeight * scale * scale
}

private const val DEFAULT_QUALITY = 85
private const val QUALITY_DIVISOR = 85.0
private const val JPEG_BYTES_PER_PIXEL = 0.19
private const val PNG_BYTES_PER_PIXEL = 0.45
private const val WEBP_BYTES_PER_PIXEL = 0.14
