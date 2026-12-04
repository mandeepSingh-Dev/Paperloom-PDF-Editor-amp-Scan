/**
 * One picture that becomes one PDF page, and the page settings of the create tools (`core:model`,
 * Phase 10: Images to PDF P10.1, Scan P10.3, Blank PDF P10.2).
 *
 * The Images to PDF and Scan review screens build a list of [ImagePage]s (the picture's URI plus
 * the user's rotation, crop and filter); it travels inside `ToolOptions.ImagesToPdf` /
 * `ToolOptions.Scan` to `core:pdf`'s image processor, which applies exactly the same edits. The
 * screens preview the same edits with `core:ui` `PhotoView`, so [ScanFilter.colorMatrix] is the one
 * place both sides read the filter numbers from.
 *
 * Pure Kotlin. Serial names are short on purpose (a 50-photo list must stay far under WorkManager's
 * 10 KB `Data` limit) and are stored in queued jobs: **never rename them** or the enum constants.
 */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One picture and the edits made to it.
 *
 * @property uri the picture (`content://` from the Photo Picker, or the scanner's `file://` JPEG).
 *   User data: never logged.
 * @property rotation extra clockwise turn on top of the photo's own (EXIF) orientation: 0, 90, 180
 *   or 270.
 * @property crop the part to keep, in fractions of the picture **as shown** (after the EXIF
 *   orientation and [rotation]); null keeps all of it.
 * @property filter the colour treatment (Scan review); [ScanFilter.Original] for Images to PDF.
 */
@Serializable
data class ImagePage(
    @SerialName("u") val uri: String,
    @SerialName("r") val rotation: Int = 0,
    @SerialName("c") val crop: CropRect? = null,
    @SerialName("f") val filter: ScanFilter = ScanFilter.Original
) {
    /** This page turned a quarter clockwise (Rotate). The crop turns with the picture. */
    fun rotatedClockwise(): ImagePage =
        copy(rotation = (rotation + QUARTER) % FULL_TURN, crop = crop?.rotatedClockwise())

    /** Hides the URI (ADR-007). */
    override fun toString(): String = "ImagePage(rotation=$rotation, cropped=${crop != null}, filter=$filter)"

    /** Limits shared by the screens and the processor. */
    companion object {
        /**
         * Most pictures in one run. 50 Photo Picker URIs (~90 characters each) plus their edits stay
         * under ~8 KB of WorkManager `Data`; BUILD_PLAN's "40 photos" fits with room.
         */
        const val MAX_PAGES = 50

        private const val QUARTER = 90
        private const val FULL_TURN = 360
    }
}

/**
 * A crop as fractions (0–1) of the shown picture: left, top, right, bottom edges.
 *
 * @property left left edge, 0 = the picture's left side.
 * @property top top edge, 0 = the picture's top.
 * @property right right edge, 1 = the picture's right side; always > [left].
 * @property bottom bottom edge, 1 = the picture's bottom; always > [top].
 */
@Serializable
data class CropRect(
    @SerialName("l") val left: Float,
    @SerialName("t") val top: Float,
    @SerialName("r") val right: Float,
    @SerialName("b") val bottom: Float
) {
    /** Kept width as a fraction of the picture. */
    val width: Float get() = right - left

    /** Kept height as a fraction of the picture. */
    val height: Float get() = bottom - top

    /** True when (almost) the whole picture is kept; the screens then store no crop at all. */
    val isFull: Boolean
        get() = left <= EPSILON && top <= EPSILON && right >= 1f - EPSILON && bottom >= 1f - EPSILON

    /**
     * The same area after the picture turns a quarter clockwise: a point (x, y) moves to (1 − y, x),
     * so the old bottom edge becomes the new left edge.
     */
    fun rotatedClockwise(): CropRect = CropRect(left = 1f - bottom, top = left, right = 1f - top, bottom = right)

    /** This crop clamped into 0–1 with at least [MIN_SIZE] of each side, or null when it keeps everything. */
    fun normalized(): CropRect? {
        val l = left.coerceIn(0f, 1f - MIN_SIZE)
        val t = top.coerceIn(0f, 1f - MIN_SIZE)
        val r = right.coerceIn(l + MIN_SIZE, 1f)
        val b = bottom.coerceIn(t + MIN_SIZE, 1f)
        return CropRect(l, t, r, b).takeUnless { it.isFull }
    }

    /** Sizes. */
    companion object {
        /** Smallest crop side, as a fraction (the crop frame can't shrink below a tenth). */
        const val MIN_SIZE = 0.1f

        /** The whole picture. */
        val Full = CropRect(0f, 0f, 1f, 1f)

        private const val EPSILON = 0.002f
    }
}

/** Page size of a created PDF. Names are stored in jobs: never rename. */
@Serializable
enum class PdfPageSize {
    /** Each page takes its picture's shape ("Fit image"). */
    FitImage,

    /** ISO A4, 595 × 842 pt; turns landscape for landscape pictures. */
    A4,

    /** US Letter, 612 × 792 pt; turns landscape for landscape pictures. */
    Letter
}

/** White border around each picture on A4 / Letter pages. Names are stored in jobs: never rename. */
@Serializable
enum class PageMargin {
    /** Edge to edge. */
    None,

    /** About 6 mm. */
    Small,

    /** About 13 mm. */
    Large
}

/** How much a picture is shrunk before it goes into the PDF. Names are stored in jobs: never rename. */
@Serializable
enum class ImageQuality {
    /** Near-original sharpness (long side up to 4096 px, JPEG 92). */
    Original,

    /** Print-sharp A4 at 300 dpi (long side up to 2480 px, JPEG 80). The default. */
    Balanced,

    /** Smallest file (long side up to 1600 px, JPEG 60). */
    Small
}

/**
 * Colour treatment of a scanned page (canvas `Scan`: Original, Auto, B/W, Gray, Magic). Names are
 * stored in jobs: never rename.
 */
@Serializable
enum class ScanFilter {
    /** As captured. */
    Original,

    /** A little more contrast and brightness: paper looks whiter, ink darker. */
    Auto,

    /** High-contrast grey (looks black-and-white, keeps a few grey levels for soft edges). */
    BlackWhite,

    /** Plain greyscale. */
    Gray,

    /** Strong contrast + brightness with slightly richer colours: faded receipts, pencil. */
    Magic;

    /**
     * The 4 × 5 colour matrix (row-major, offsets in 0–255) for this filter, the format both
     * `android.graphics.ColorMatrix` and Compose's `ColorMatrix` take; null for [Original].
     * One definition so the Scan review preview and the saved PDF always match.
     */
    fun colorMatrix(): FloatArray? = when (this) {
        Original -> null
        Auto -> contrast(AUTO_CONTRAST, AUTO_BRIGHTNESS, saturation = 1f)
        BlackWhite -> contrast(BW_CONTRAST, BW_BRIGHTNESS, saturation = 0f)
        Gray -> contrast(1f, 0f, saturation = 0f)
        Magic -> contrast(MAGIC_CONTRAST, MAGIC_BRIGHTNESS, MAGIC_SATURATION)
    }

    private companion object {
        const val AUTO_CONTRAST = 1.15f
        const val AUTO_BRIGHTNESS = 12f
        const val BW_CONTRAST = 2.2f
        const val BW_BRIGHTNESS = 30f
        const val MAGIC_CONTRAST = 1.35f
        const val MAGIC_BRIGHTNESS = 22f
        const val MAGIC_SATURATION = 1.2f

        // Rec. 601 luma weights (the usual "perceived brightness" mix).
        const val LUMA_R = 0.299f
        const val LUMA_G = 0.587f
        const val LUMA_B = 0.114f
        const val MID = 128f

        /**
         * Saturation, then contrast around mid-grey, then brightness:
         * out = c · (S · in) + (128 · (1 − c) + b). S is the standard saturation matrix (s = 0 →
         * grey, 1 → unchanged); the contrast pivot at 128 keeps mid-grey where it is.
         */
        fun contrast(c: Float, b: Float, saturation: Float): FloatArray {
            val s = saturation
            val inv = 1f - s
            val r = inv * LUMA_R
            val g = inv * LUMA_G
            val bl = inv * LUMA_B
            val offset = MID * (1f - c) + b
            return floatArrayOf(
                c * (r + s), c * g, c * bl, 0f, offset,
                c * r, c * (g + s), c * bl, 0f, offset,
                c * r, c * g, c * (bl + s), 0f, offset,
                0f, 0f, 0f, 1f, 0f
            )
        }
    }
}
