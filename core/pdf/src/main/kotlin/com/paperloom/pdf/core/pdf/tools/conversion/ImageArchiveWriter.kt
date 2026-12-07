/**
 * Renders one page at a time and compresses directly to the result ZIP.
 */
package com.paperloom.pdf.core.pdf.tools.conversion

import android.graphics.Bitmap
import android.os.Build
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.tool.MAX_PDF_IMAGE_PIXELS
import com.paperloom.pdf.core.model.tool.PdfImageFormat
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.tools.WORK_SHARE
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.rendering.PDFRenderer
import java.io.IOException
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Packages rendered pages from [pdf] as one archive in [job].
 *
 * @param options format, resolution and quality.
 * @param base source name without its extension.
 * @param onProgress reports the completed page count.
 * @return the archive, or E40 when a single requested raster would exceed the bitmap budget.
 */
internal suspend fun exportImageArchive(
    pdf: PDDocument,
    options: ToolOptions.PdfToImages,
    job: TempJob,
    base: String,
    onProgress: suspend (ToolProgress) -> Unit
): AppResult<List<ProcessedFile>> {
    if (options.quality !in 1..MAX_QUALITY) return AppResult.Failure(AppError.ToolFailed())
    val renderer = PDFRenderer(pdf).apply { setSubsamplingAllowed(true) }
    val total = pdf.numberOfPages
    val digits = total.toString().length
    val format = options.format.bitmapFormat()
    val archive = job.file("images.zip")
    ZipOutputStream(archive.outputStream().buffered()).use { zip ->
        // JPEG, PNG and WebP already encode compressed data.
        zip.setLevel(Deflater.NO_COMPRESSION)
        pdf.pages.forEachIndexed { index, page ->
            currentCoroutineContext().ensureActive()
            val scale = options.resolution.pixelsPerPoint * page.userUnit
            val box = page.cropBox
            val width = box.width * scale
            val height = box.height * scale
            if (width !in 1f..MAX_EDGE || height !in 1f..MAX_EDGE || width * height > MAX_PDF_IMAGE_PIXELS) {
                return AppResult.Failure(AppError.OutOfMemory())
            }
            val label = (index + 1).toString().padStart(digits, '0')
            val bitmap = renderer.renderImage(index, scale)
            try {
                zip.putNextEntry(ZipEntry("page-$label.${options.format.extension}"))
                if (!bitmap.compress(format, options.quality, zip)) throw IOException("Image encoding failed")
                zip.closeEntry()
            } finally {
                bitmap.recycle()
            }
            onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * (index + 1) / total, index + 1, total))
        }
    }
    onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
    return AppResult.Success(listOf(ProcessedFile(archive, "${base}_images.zip")))
}

/** Maps formats to encoders, using the legacy lossy WebP encoder on Android 9 and 10. */
@Suppress("DEPRECATION")
private fun PdfImageFormat.bitmapFormat(): Bitmap.CompressFormat = when (this) {
    PdfImageFormat.Jpg -> Bitmap.CompressFormat.JPEG
    PdfImageFormat.Png -> Bitmap.CompressFormat.PNG
    PdfImageFormat.Webp -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
    } else {
        Bitmap.CompressFormat.WEBP
    }
}

private const val MAX_QUALITY = 100
private const val MAX_EDGE = 8192f
