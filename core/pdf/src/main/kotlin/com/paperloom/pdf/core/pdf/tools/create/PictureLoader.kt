/**
 * Turns one picture plus its edits into a ready-to-embed bitmap (`core:pdf`, `tools/create/`,
 * Phase 10: Images to PDF P10.1 and Scan P10.3).
 *
 * Used by `ImagePdfProcessor`, one picture at a time, on the IO dispatcher (inside the tool job).
 * The steps, in the order the screens show the edits:
 * 1. Read the picture's size only (no pixels) and its EXIF orientation.
 * 2. Work out which source pixels the crop keeps: the crop is in fractions of the picture **as
 *    shown** (EXIF orientation + the user's quarter turns), so it is mapped back through the
 *    inverse of that transform into the stored (unrotated) pixels.
 * 3. Decode only that region (`BitmapRegionDecoder`), sub-sampled by a power of two so a 48 MP
 *    photo never lands in memory at full size — the "downscale huge photos before embedding" of
 *    BUILD_PLAN P10.1. Formats the region decoder can't read (e.g. GIF) fall back to a sampled full
 *    decode and an in-memory crop.
 * 4. Turn / mirror it upright and scale it to at most the quality's long side in one
 *    `Bitmap.createBitmap(…, matrix, filter = true)` pass.
 * 5. Apply the scan filter (`ScanFilter.colorMatrix`, the same numbers the preview uses) and flatten
 *    transparency onto white (JPEG has no alpha; transparent PNGs would otherwise turn black).
 *
 * Exceptions (missing file, revoked access, out of memory) propagate to the processor's
 * `pdfCatching`, which maps them to catalogue errors. Nothing here logs (ADR-007).
 */
package com.paperloom.pdf.core.pdf.tools.create

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.os.Build
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.ImageQuality
import com.paperloom.pdf.core.pdf.source.DocumentSourceResolver
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Loads pictures for the create tools. Blocking; call on the IO dispatcher. */
internal class PictureLoader @Inject constructor(private val sources: DocumentSourceResolver) {

    /**
     * Loads [page] upright, cropped, filtered and no longer than [maxLongSide] px on its long side.
     *
     * @return a new opaque bitmap the caller must recycle, or null when the picture can't be decoded
     *   (not an image, or a format Android can't read).
     * @throws java.io.FileNotFoundException the picture is gone (E01).
     * @throws SecurityException access to it was lost (E02).
     * @throws OutOfMemoryError even the sampled picture didn't fit (E40).
     */
    fun load(page: ImagePage, maxLongSide: Int): Bitmap? {
        val ref = PdfDocumentRef(page.uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(ref).use { BitmapFactory.decodeStream(it, null, bounds) }
        val srcWidth = bounds.outWidth
        val srcHeight = bounds.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) return null

        val orient = orientationMatrix(readExifOrientation(ref), page.rotation)
        val region = sourceRegion(orient, srcWidth, srcHeight, page.crop ?: CropRect.Full)
        val regionLong = max(region.width(), region.height())
        val sample = sampleSize(regionLong, maxLongSide)

        val fullSample = sampleSize(max(srcWidth, srcHeight), maxLongSide)
        val decoded = decodeRegion(ref, region, sample, fullSample) ?: return null
        val upright = transform(decoded, orient, maxLongSide)
        return finish(upright, page.filter.colorMatrix())
    }

    private fun open(ref: PdfDocumentRef): InputStream = sources.openInputStream(ref)

    /** EXIF orientation, or "normal" for pictures without EXIF (PNG, screenshots) or unreadable tags. */
    private fun readExifOrientation(ref: PdfDocumentRef): Int = try {
        open(ref).use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    } catch (_: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    }

    /**
     * Stored pixels → shown picture: the EXIF orientation (rotations and mirrors, the same table
     * image viewers use), then the user's clockwise quarter turns. No translation: callers either
     * map rectangles and take their bounds, or let `createBitmap` place the result at 0, 0.
     */
    private fun orientationMatrix(exif: Int, userRotation: Int): Matrix = Matrix().apply {
        when (exif) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)

            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(HALF_TURN)

            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                setRotate(HALF_TURN)
                postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_TRANSPOSE -> {
                setRotate(QUARTER_TURN)
                postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(QUARTER_TURN)

            ExifInterface.ORIENTATION_TRANSVERSE -> {
                setRotate(-QUARTER_TURN)
                postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-QUARTER_TURN)

            else -> reset()
        }
        if (userRotation % FULL_TURN != 0) postRotate(userRotation.toFloat())
    }

    /**
     * The stored-pixel rectangle that shows up as [crop] after [orient].
     *
     * All transforms are quarter turns and mirrors, so a rectangle maps to an exact rectangle and
     * `mapRect`'s bounding box loses nothing. The shown picture's bounds start wherever the
     * rotation put them (e.g. negative x after 90°), so the crop is offset by that origin before
     * mapping back.
     */
    private fun sourceRegion(orient: Matrix, srcWidth: Int, srcHeight: Int, crop: CropRect): Rect {
        val shown = RectF(0f, 0f, srcWidth.toFloat(), srcHeight.toFloat())
        orient.mapRect(shown)
        val cropShown = RectF(
            shown.left + crop.left * shown.width(),
            shown.top + crop.top * shown.height(),
            shown.left + crop.right * shown.width(),
            shown.top + crop.bottom * shown.height()
        )
        val inverse = Matrix()
        orient.invert(inverse)
        inverse.mapRect(cropShown)
        val region = Rect(
            floor(cropShown.left).toInt().coerceIn(0, srcWidth - 1),
            floor(cropShown.top).toInt().coerceIn(0, srcHeight - 1),
            ceil(cropShown.right).toInt().coerceIn(1, srcWidth),
            ceil(cropShown.bottom).toInt().coerceIn(1, srcHeight)
        )
        // A crop thinner than a pixel after rounding still decodes one pixel.
        if (region.right <= region.left) region.right = region.left + 1
        if (region.bottom <= region.top) region.bottom = region.top + 1
        return region
    }

    /**
     * Smallest power-of-two sample that brings the region's long side to at most
     * [SAMPLE_HEADROOM] × [maxLongSide]; the exact scale is done afterwards. Decoding a bit above
     * the target and scaling down keeps detail; the headroom caps the worst case (Original: about
     * 5100 px long, ~80 MB of native memory, freed right after the next step).
     */
    private fun sampleSize(regionLong: Int, maxLongSide: Int): Int {
        val limit = maxLongSide * SAMPLE_HEADROOM
        var sample = 1
        while (regionLong / sample > limit) sample *= 2
        return sample
    }

    /**
     * Decodes [region] at 1/[sample] size. If the format needs a full decode, [fullSample]
     * bounds memory using the full image dimensions before the in-memory crop.
     */
    private fun decodeRegion(ref: PdfDocumentRef, region: Rect, sample: Int, fullSample: Int): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val viaRegion = try {
            open(ref).use { stream ->
                newRegionDecoder(stream)?.let { decoder -> decodeAndRecycle(decoder, region, options) }
            }
        } catch (_: IOException) {
            // BitmapRegionDecoder only reads JPEG, PNG, WebP and HEIF; the fallback below covers the rest.
            null
        }
        return viaRegion ?: decodeFullAndCrop(ref, region, options.apply { inSampleSize = fullSample })
    }

    private fun decodeAndRecycle(
        decoder: BitmapRegionDecoder,
        region: Rect,
        options: BitmapFactory.Options
    ): Bitmap? = try {
        decoder.decodeRegion(region, options)
    } finally {
        decoder.recycle()
    }

    /** `newInstance(InputStream)` exists from Android 12; the older overload is deprecated there. */
    private fun newRegionDecoder(stream: InputStream): BitmapRegionDecoder? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BitmapRegionDecoder.newInstance(stream)
        } else {
            @Suppress("DEPRECATION")
            BitmapRegionDecoder.newInstance(stream, false)
        }

    private fun decodeFullAndCrop(ref: PdfDocumentRef, region: Rect, options: BitmapFactory.Options): Bitmap? {
        val full = open(ref).use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val sample = options.inSampleSize
        val left = (region.left / sample).coerceIn(0, full.width - 1)
        val top = (region.top / sample).coerceIn(0, full.height - 1)
        val width = (region.width() / sample).coerceIn(1, full.width - left)
        val height = (region.height() / sample).coerceIn(1, full.height - top)
        if (left == 0 && top == 0 && width == full.width && height == full.height) return full
        return try {
            Bitmap.createBitmap(full, left, top, width, height)
        } finally {
            full.recycle()
        }
    }

    /** Turns [decoded] upright and scales it to at most [maxLongSide]; recycles [decoded] if a new bitmap was made. */
    private fun transform(decoded: Bitmap, orient: Matrix, maxLongSide: Int): Bitmap {
        val scale = min(1f, maxLongSide.toFloat() / max(decoded.width, decoded.height))
        val matrix = Matrix(orient).apply { if (scale < 1f) postScale(scale, scale) }
        if (matrix.isIdentity) return decoded
        val result = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (result !== decoded) decoded.recycle()
        return result
    }

    /**
     * Applies [colorMatrix] (if any) and paints onto white when the bitmap has transparency.
     * Recycles [bitmap] if a new one was made.
     */
    private fun finish(bitmap: Bitmap, colorMatrix: FloatArray?): Bitmap {
        if (colorMatrix == null && !bitmap.hasAlpha()) return bitmap
        val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorMatrix?.let { colorFilter = ColorMatrixColorFilter(ColorMatrix(it)) }
        }
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        // Opaque now: JPEGFactory would otherwise add an (all-white) soft mask.
        result.setHasAlpha(false)
        bitmap.recycle()
        return result
    }

    private companion object {
        const val QUARTER_TURN = 90f
        const val HALF_TURN = 180f
        const val FULL_TURN = 360

        /** Decode up to this many times the target long side before the exact scale-down. */
        const val SAMPLE_HEADROOM = 1.25f
    }
}

/** Longest side, in pixels, a picture may keep at this quality (A4 at 300 dpi for Balanced). */
internal val ImageQuality.maxLongSide: Int
    get() = when (this) {
        ImageQuality.Original -> ORIGINAL_LONG_SIDE
        ImageQuality.Balanced -> BALANCED_LONG_SIDE
        ImageQuality.Small -> SMALL_LONG_SIDE
    }

/** JPEG quality (0–1) of the embedded pictures at this quality. */
internal val ImageQuality.jpegQuality: Float
    get() = when (this) {
        ImageQuality.Original -> ORIGINAL_JPEG
        ImageQuality.Balanced -> BALANCED_JPEG
        ImageQuality.Small -> SMALL_JPEG
    }

private const val ORIGINAL_LONG_SIDE = 4096
private const val BALANCED_LONG_SIDE = 2480
private const val SMALL_LONG_SIDE = 1600
private const val ORIGINAL_JPEG = 0.92f
private const val BALANCED_JPEG = 0.8f
private const val SMALL_JPEG = 0.6f
