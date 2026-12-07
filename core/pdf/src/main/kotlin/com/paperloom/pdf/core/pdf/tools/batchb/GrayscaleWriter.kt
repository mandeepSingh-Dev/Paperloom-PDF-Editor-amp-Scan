/** Rasterizes grayscale copies at bounded resolution and can add an OCR text layer. */
package com.paperloom.pdf.core.pdf.tools.batchb

import android.graphics.Bitmap
import android.graphics.Color
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.tool.OcrScript
import com.paperloom.pdf.core.model.tool.PdfImageResolution
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.ocr.OcrTextLayer
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.paperloom.pdf.core.pdf.tools.WORK_SHARE
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceGray
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.rendering.PDFRenderer
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.sqrt

/** Produces grayscale pages with their original displayed dimensions. */
internal suspend fun PDDocument.writeGrayscale(
    job: TempJob,
    base: String,
    script: OcrScript?,
    ocr: OcrTextLayer,
    progress: suspend (ToolProgress) -> Unit
): AppResult<List<ProcessedFile>> {
    val target = job.file("grayscale.pdf")
    val renderer = PDFRenderer(this).apply { setSubsamplingAllowed(true) }
    val count = numberOfPages
    val renderShare = if (script == null) WORK_SHARE else WORK_SHARE / 2
    PDDocument(PdfMemory.heavy(job.directory)).use { output ->
        for ((index, source) in pages.withIndex()) {
            currentCoroutineContext().ensureActive()
            val size = source.grayPageSize() ?: return AppResult.Failure(AppError.Corrupt())
            output.appendGrayPage(renderer, index, size)
            val complete = index + 1
            progress(ToolProgress(ToolStep.Processing, renderShare * complete / count, complete, count))
        }
        if (script != null) {
            val result = ocr.fonts(output, script).use { fonts ->
                val written = ocr.append(output, List(count) { it }, script, fonts) { done ->
                    val fraction = renderShare + (WORK_SHARE - renderShare) * done / count
                    progress(ToolProgress(ToolStep.Processing, fraction, done, count))
                }
                if (written is AppResult.Success && written.value > 0) {
                    progress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                    output.save(target)
                }
                written
            }
            if (result is AppResult.Failure) return result
            if (result is AppResult.Success && result.value == 0) return AppResult.Failure(AppError.NoText())
        } else {
            progress(ToolProgress(ToolStep.Saving, WORK_SHARE))
            output.save(target)
        }
    }
    return AppResult.Success(listOf(ProcessedFile(target, ToolDocuments.outputName(base, "grayscale"))))
}

private data class GrayPageSize(val width: Float, val height: Float, val scale: Float)

private fun PDPage.grayPageSize(): GrayPageSize? {
    val box = cropBox
    val width = box.width * userUnit
    val height = box.height * userUnit
    if (width !in 1f..MAX_PAGE_POINTS || height !in 1f..MAX_PAGE_POINTS) return null
    val scale = minOf(
        PdfImageResolution.Standard.pixelsPerPoint,
        sqrt(PIXEL_BUDGET / (width * height)),
        MAX_RASTER_EDGE / maxOf(width, height)
    )
    val turns = rotation % HALF_TURN != 0
    return GrayPageSize(if (turns) height else width, if (turns) width else height, scale * userUnit)
}

private suspend fun PDDocument.appendGrayPage(renderer: PDFRenderer, index: Int, size: GrayPageSize) {
    val pixels = renderer.renderImage(index, size.scale)
    try {
        val image = PDImageXObject(this).apply {
            width = pixels.width
            height = pixels.height
            bitsPerComponent = GRAY_BITS
            colorSpace = PDDeviceGray.INSTANCE
        }
        pixels.writeDeviceGray(image)
        val output = PDPage(PDRectangle(size.width, size.height))
        addPage(output)
        PDPageContentStream(this, output).use { it.drawImage(image, 0f, 0f, size.width, size.height) }
    } finally {
        pixels.recycle()
    }
}

private suspend fun Bitmap.writeDeviceGray(image: PDImageXObject) {
    val colors = IntArray(width)
    val grays = ByteArray(width)
    val context = currentCoroutineContext()
    // One Flate-compressed sample per pixel produces actual DeviceGray rather than neutral RGB.
    image.cosObject.createOutputStream(COSName.FLATE_DECODE).use { stream ->
        for (y in 0 until height) {
            context.ensureActive()
            getPixels(colors, 0, width, 0, y, width, 1)
            for (x in colors.indices) {
                val pixel = colors[x]
                val luma = RED_WEIGHT * Color.red(pixel) + GREEN_WEIGHT * Color.green(pixel) +
                    BLUE_WEIGHT * Color.blue(pixel)
                grays[x] = ((luma + LUMA_DIVISOR / 2) / LUMA_DIVISOR).toByte()
            }
            stream.write(grays)
        }
    }
}

private const val MAX_RASTER_EDGE = 4096f
private const val PIXEL_BUDGET = 4_000_000f
private const val MAX_PAGE_POINTS = 14_400f
private const val HALF_TURN = 180
private const val GRAY_BITS = 8
private const val RED_WEIGHT = 299
private const val GREEN_WEIGHT = 587
private const val BLUE_WEIGHT = 114
private const val LUMA_DIVISOR = 1000
