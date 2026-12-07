/**
 * Serializable PDF image conversion settings and raster sizing limits.
 */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.Serializable

/**
 * Supported page image formats.
 *
 * @property extension filename suffix without its dot.
 * @property mimeType MIME type for saved images.
 */
@Serializable
enum class PdfImageFormat(val extension: String, val mimeType: String) {
    Jpg("jpg", "image/jpeg"),
    Png("png", "image/png"),
    Webp("webp", "image/webp");

    companion object {
        /** Looks up an archive entry's [extension]. */
        fun fromExtension(extension: String): PdfImageFormat? = entries.firstOrNull { it.extension == extension }
    }
}

/**
 * Resolution presets for raster conversion.
 *
 * @property dpi number of pixels per physical inch of PDF page.
 */
@Serializable
enum class PdfImageResolution(val dpi: Int) {
    Screen(72),
    Standard(150),
    Print(300);

    /** Multiplier from PDF points to pixels at this resolution. */
    val pixelsPerPoint: Float get() = dpi / POINTS_PER_INCH
}

/** Result's preferred export action for the generated page images. */
@Serializable
enum class ImageExportTarget { Gallery, Folder, Zip }

/** Maximum area accepted for one raster, enough for Letter and A4 at 300 DPI. */
const val MAX_PDF_IMAGE_PIXELS = 16_000_000L

private const val POINTS_PER_INCH = 72f
