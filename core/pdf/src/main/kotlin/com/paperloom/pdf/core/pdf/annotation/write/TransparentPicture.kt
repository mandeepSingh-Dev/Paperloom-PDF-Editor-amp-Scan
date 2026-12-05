/**
 * Embeds a picture with its transparency (`core:pdf`, `annotation/write/`, P12.2 signature placement).
 *
 * `PdfBoxAnnotationWriterRepository` embeds ordinary pictures as JPEG on white (`PictureLoader`), which is right for
 * photos but would put a white box around a signature and hide the line or text under it. A picture marked
 * `Annotation.Image.transparent` (a saved signature: a transparent PNG in app-private storage, `file://`) goes
 * through [embedTransparentPicture] instead: decoded as ARGB and embedded with PdfBox's `LosslessFactory`, which
 * writes the colour as a Flate image plus the alpha channel as a soft mask (`/SMask`), so viewers show the page
 * around the ink. Blocking; called on the IO dispatcher inside the writer. Nothing here logs (ADR-007).
 */
package com.paperloom.pdf.core.pdf.annotation.write

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.source.DocumentSourceResolver
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.IOException
import kotlin.math.max

/**
 * The picture at [uri] embedded losslessly with its alpha channel, or null when it can't be read (gone, access
 * lost, or not an image) — the writer then skips and counts it like any unreadable picture.
 *
 * @param pdf the document being written.
 * @param sources opens `file://` and `content://` URIs.
 * @param uri the picture's URI. Never logged.
 * @param maxPx longest side kept, in pixels; larger pictures are sub-sampled by a power of two.
 * @return the image XObject, or null.
 */
internal fun embedTransparentPicture(
    pdf: PDDocument,
    sources: DocumentSourceResolver,
    uri: String,
    maxPx: Int
): PDImageXObject? {
    val bitmap = try {
        decodeArgb(sources, PdfDocumentRef(uri), maxPx)
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } ?: return null
    return try {
        LosslessFactory.createFromImage(pdf, bitmap)
    } finally {
        bitmap.recycle()
    }
}

/**
 * Decodes [ref] as ARGB_8888 (alpha kept), sub-sampled so its long side is at most about [maxPx].
 *
 * @return the bitmap (the caller recycles it), or null when it isn't a readable image.
 * @throws IOException / SecurityException when the file can't be opened.
 */
private fun decodeArgb(sources: DocumentSourceResolver, ref: PdfDocumentRef, maxPx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    sources.openInputStream(ref).use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    // Signatures are saved at most 2048 px long (P12.1), so this normally stays 1.
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / sample > maxPx) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return sources.openInputStream(ref).use { BitmapFactory.decodeStream(it, null, options) }
}
