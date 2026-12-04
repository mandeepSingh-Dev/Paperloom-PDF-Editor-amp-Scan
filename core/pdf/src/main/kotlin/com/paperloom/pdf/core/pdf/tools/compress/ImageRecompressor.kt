/**
 * Re-encodes one PDF image smaller (`core:pdf`, P9.1, Phase 9).
 *
 * Big scans are big because of their page images, so Compress scales images that are sharper than
 * the level needs down to its dpi cap and stores them as JPEG at the level's quality (Android's
 * own codec through `Bitmap.compress`). Images where that would hurt or can't work are left
 * exactly as they are ([isCandidate]): black-and-white scans (1-bit, JBIG2 / CCITT, already tiny
 * and sharper than any JPEG), JPEG 2000 (no decoder on Android), images with transparency masks
 * or decode arrays, and unusual colour spaces (CMYK, spot colours) whose colours a JPEG round trip
 * would change. A re-encoded image is only used if it saves at least [MIN_SAVING_SHARE].
 *
 * Decoding uses PdfBox's subsampling so a 5000 px scan never sits in memory at full size.
 * Blocking: call on IO. An `OutOfMemoryError` is not caught here (the tool maps it to E40).
 */
package com.paperloom.pdf.core.pdf.tools.compress

import android.graphics.Bitmap
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceGray
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDICCBased
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Image eligibility, decoding and JPEG encoding. */
internal object ImageRecompressor {

    /** Images whose stored data is smaller than this aren't worth touching. */
    private const val MIN_ENCODED_BYTES = 16L * 1024

    /** Images smaller than this on their short side (icons, rules) are left alone. */
    private const val MIN_SIDE_PX = 64

    /** The dpi cap never scales an image's long side below this. */
    private const val MIN_TARGET_PX = 256

    /** A new encoding must be at most 90 % of the old one to replace it. */
    const val MIN_SAVING_SHARE = 0.10

    /** Points per inch (PDF user space). */
    private const val POINTS_PER_INCH = 72f

    /** Scale only when the decoded bitmap is more than 2 % bigger than the target. */
    private const val SCALE_TOLERANCE = 1.02f

    /** Filters Android can't decode, or whose output a JPEG can't beat. */
    private val KEEP_FILTERS = setOf(
        COSName.JBIG2_DECODE,
        COSName.CCITTFAX_DECODE,
        COSName.CCITTFAX_DECODE_ABBREVIATION,
        COSName.JPX_DECODE
    )

    /** ICC profiles with this many components are RGB or grey (CMYK has 4). */
    private val RGB_OR_GRAY_COMPONENTS = setOf(1, 3)

    /** Image keys whose effect a plain JPEG can't carry: soft mask, mask / colour key, decode array. */
    private val KEEP_KEYS = listOf(COSName.SMASK, COSName.MASK, COSName.DECODE)

    /**
     * Cheap checks (no decoding): whether [image] may be re-encoded at all.
     *
     * @return true for a large-enough, opaque, RGB or grey image in a format Android can decode.
     */
    fun isCandidate(image: PDImageXObject): Boolean =
        isPlainImage(image) && isLargeEnough(image) && isDecodable(image) && hasRgbOrGrayColors(image)

    /** Not a stencil mask, not 1-bit, no mask / decode tricks. */
    private fun isPlainImage(image: PDImageXObject): Boolean =
        !image.isStencil && image.bitsPerComponent > 1 && KEEP_KEYS.none(image.cosObject::containsKey)

    /** Big enough in bytes and pixels to be worth the work. */
    private fun isLargeEnough(image: PDImageXObject): Boolean =
        image.cosObject.length >= MIN_ENCODED_BYTES && min(image.width, image.height) >= MIN_SIDE_PX

    /** Stored in a format Android can decode and a JPEG can beat. */
    private fun isDecodable(image: PDImageXObject): Boolean = image.stream.filters.orEmpty().none { it in KEEP_FILTERS }

    /** True for DeviceRGB, DeviceGray or an RGB / grey ICC profile (colour space read may fail). */
    private fun hasRgbOrGrayColors(image: PDImageXObject): Boolean {
        val colorSpace = try {
            image.colorSpace
        } catch (_: IOException) {
            return false
        }
        return colorSpace is PDDeviceRGB ||
            colorSpace is PDDeviceGray ||
            (colorSpace is PDICCBased && colorSpace.numberOfComponents in RGB_OR_GRAY_COMPONENTS)
    }

    /**
     * The long side, in pixels, [image] should have under [profile] on a page whose long side is
     * [pageLongSide] points: the dpi cap, but never more than the image already has.
     */
    fun targetLongSide(image: PDImageXObject, pageLongSide: Float, profile: CompressProfile): Int {
        val capped = (pageLongSide / POINTS_PER_INCH * profile.maxDpi).roundToInt().coerceAtLeast(MIN_TARGET_PX)
        return min(max(image.width, image.height), capped)
    }

    /**
     * Re-encodes [image] for [profile].
     *
     * @return the new JPEG bytes, or null to keep the image as it is (not a candidate's job: call
     *   [isCandidate] first; null here means "already small enough" or "saving too small" or the
     *   image couldn't be decoded).
     */
    fun recompress(image: PDImageXObject, pageLongSide: Float, profile: CompressProfile): ByteArray? {
        val original = image.cosObject.length
        val target = targetLongSide(image, pageLongSide, profile)
        // Light leaves images alone unless they're sharper than its cap.
        val worthTrying = target < max(image.width, image.height) || profile.reencodeUnscaled
        val bitmap = if (worthTrying) decode(image, target) else null
        return bitmap?.let { encode(it, target, profile.jpegQuality) }
            ?.takeIf { it.size <= original * (1 - MIN_SAVING_SHARE) }
    }

    /**
     * Decodes [image] at about [longSidePx] on its long side.
     *
     * PdfBox subsamples while decoding (every n-th pixel), which keeps memory low; the exact size
     * is reached later in [encode]. The bitmap may be PdfBox's own cached copy, so callers never
     * recycle it.
     *
     * @return the bitmap, or null when the image can't be decoded (it is then kept).
     */
    fun decode(image: PDImageXObject, longSidePx: Int): Bitmap? {
        val subsampling = (max(image.width, image.height) / longSidePx.coerceAtLeast(1)).coerceAtLeast(1)
        val raw = decodeRaw(image, subsampling) ?: return null
        // JPEG encoding needs a colour bitmap; grey images can come back as ALPHA_8 on some paths.
        return when (raw.config) {
            Bitmap.Config.ARGB_8888, Bitmap.Config.RGB_565 -> raw
            else -> raw.copy(Bitmap.Config.ARGB_8888, false)
        }
    }

    /** PdfBox's decode; null when the data is broken (the image is then kept as it is). */
    private fun decodeRaw(image: PDImageXObject, subsampling: Int): Bitmap? = try {
        image.getImage(null, subsampling)
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        // Thrown by PdfBox-Android for some malformed image dictionaries.
        null
    }

    /**
     * Encodes [bitmap] as JPEG, first scaling a copy down so its long side is [longSidePx].
     *
     * @return the JPEG bytes.
     */
    fun encode(bitmap: Bitmap, longSidePx: Int, quality: Int): ByteArray {
        val longSide = max(bitmap.width, bitmap.height)
        val scaled = if (longSide > longSidePx * SCALE_TOLERANCE) {
            val factor = longSidePx.toFloat() / longSide
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * factor).roundToInt().coerceAtLeast(1),
                (bitmap.height * factor).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        // Only the scaled copy is ours to recycle; the input may be PdfBox's cached bitmap.
        if (scaled !== bitmap) scaled.recycle()
        return out.toByteArray()
    }
}
