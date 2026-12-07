/** Writes selected drawn images to the app's existing image archive format. */
package com.paperloom.pdf.core.pdf.tools.batchb

import android.graphics.Bitmap
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.tool.MAX_PDF_IMAGE_PIXELS
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.paperloom.pdf.core.pdf.tools.WORK_SHARE
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImage
import java.io.IOException
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Archives original-size image pixels rather than rendering pages. */
internal suspend fun PDDocument.extractImageArchive(
    job: TempJob,
    base: String,
    options: ToolOptions.ExtractImages,
    progress: suspend (ToolProgress) -> Unit
): AppResult<List<ProcessedFile>> {
    val invalid = AppResult.Failure(AppError.InvalidRange(options.imageCount.coerceAtLeast(1)))
    if (options.selection.isBlank() || options.imageCount !in 1..MAX_IMAGES) return invalid
    val selected = ToolDocuments.pageIndices(options.selection, options.imageCount).getOrNull()?.toSet()
        ?: return invalid
    val target = job.file("embedded-images.zip")
    val context = currentCoroutineContext()
    val counter = ImageCounter()
    ZipOutputStream(target.outputStream().buffered()).use { zip ->
        zip.setLevel(Deflater.NO_COMPRESSION)
        pages.forEachIndexed { index, page ->
            context.ensureActive()
            PageImages(page, context) { image ->
                val entry = counter.next(image, index + 1)
                if (entry.number - 1 in selected) zip.appendImage(image, entry.number)
            }.processPage(page)
            val pageNumber = index + 1
            val fraction = WORK_SHARE * pageNumber / numberOfPages
            progress(ToolProgress(ToolStep.Processing, fraction, pageNumber, numberOfPages))
        }
    }
    if (counter.total != options.imageCount) return AppResult.Failure(AppError.ToolFailed())
    progress(ToolProgress(ToolStep.Saving, WORK_SHARE))
    return AppResult.Success(listOf(ProcessedFile(target, "${base}_embedded_images.zip")))
}

private fun ZipOutputStream.appendImage(image: PDImage, index: Int) {
    if (image.width.toLong() * image.height > MAX_PDF_IMAGE_PIXELS) throw IOException("Embedded image too large")
    // PDFBox may cache and reuse the decoded bitmap for another draw of the same XObject.
    val bitmap = image.image ?: throw IOException("Image decode failed")
    putNextEntry(ZipEntry("page-$index.png"))
    if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, this)) throw IOException("Image encoding failed")
    closeEntry()
}

private const val PNG_QUALITY = 100
