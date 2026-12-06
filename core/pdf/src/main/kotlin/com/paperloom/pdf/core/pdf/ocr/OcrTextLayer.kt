/**
 * Invisible PDF text layer (core:pdf, P15.1). Recognizes each requested page without rasterizing the output.
 */
package com.paperloom.pdf.core.pdf.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.tool.OcrScript
import com.paperloom.pdf.core.pdf.annotation.write.AnnotationFonts
import com.paperloom.pdf.core.pdf.tools.shownToUser
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import com.tom_roush.pdfbox.rendering.PDFRenderer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Reuses one recognizer and font set for a bounded, sequential run. The caller runs this on IO and saves the PDF.
 *
 * @param context reads the bundled Devanagari font.
 */
internal class OcrTextLayer @Inject constructor(@ApplicationContext private val context: Context) {
    /**
     * Appends invisible OCR text to [pages] of [document].
     *
     * @param script ML Kit model to run.
     * @param fonts open font set kept alive until the PDF is saved.
     * @param onPage receives the number of pages processed, including blank pages.
     * @return count of pages with OCR text, or E41 if recognition fails.
     * @throws java.io.IOException for PDF failures, which the tool runner maps to the catalogue.
     */
    suspend fun append(
        document: PDDocument,
        pages: List<Int>,
        script: OcrScript,
        fonts: AnnotationFonts,
        onPage: suspend (Int) -> Unit
    ): AppResult<Int> {
        val recognizer = recognizer(script)
        val renderer = PDFRenderer(document).apply { setSubsamplingAllowed(true) }
        var written = 0
        try {
            for ((offset, index) in pages.withIndex()) {
                currentCoroutineContext().ensureActive()
                val geometry = ocrPageGeometry(document.getPage(index))
                val bitmap = renderer.renderImage(index, geometry.renderScale)
                val result = try {
                    recognize(recognizer, bitmap)?.let { text ->
                        writePage(document, index, geometry, bitmap, fonts, text)
                    }
                } finally {
                    bitmap.recycle()
                }
                currentCoroutineContext().ensureActive()
                if (result == null) return AppResult.Failure(AppError.ToolFailed())
                if (result) written++
                onPage(offset + 1)
            }
        } finally {
            recognizer.close()
        }
        return AppResult.Success(written)
    }

    /** @return fonts for [document], with a bundled Hindi fallback when [script] uses Devanagari. */
    fun fonts(document: PDDocument, script: OcrScript): AnnotationFonts {
        val devanagari = if (script == OcrScript.Devanagari) {
            context.assets.open(DEVANAGARI_FONT).use { PDType0Font.load(document, it) }
        } else {
            null
        }
        return AnnotationFonts(document, preferredFont = devanagari)
    }

    private fun recognizer(script: OcrScript): TextRecognizer = when (script) {
        OcrScript.Latin -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        OcrScript.Devanagari -> TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
    }

    private suspend fun recognize(recognizer: TextRecognizer, bitmap: Bitmap): Text? = withContext(NonCancellable) {
        // ML Kit owns these pixels until its task completes, even if WorkManager cancels the job.
        suspendCancellableCoroutine { continuation ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0)).addOnCompleteListener { task ->
                continuation.resume(if (task.isSuccessful) task.result else null)
            }
        }
    }

    private fun writePage(
        document: PDDocument,
        index: Int,
        geometry: OcrPageGeometry,
        bitmap: Bitmap,
        fonts: AnnotationFonts,
        text: Text
    ): Boolean {
        val lines = text.textBlocks.flatMap { it.lines }.mapNotNull { line ->
            val box = line.boundingBox ?: return@mapNotNull null
            if (box.width() > 0 && box.height() > 0 && line.text.isNotBlank()) box to line.text else null
        }
        if (lines.isEmpty()) return false
        val page = document.getPage(index)
        val scaleX = geometry.width / bitmap.width
        val scaleY = geometry.height / bitmap.height
        PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
            stream.saveGraphicsState()
            stream.transform(shownToUser(geometry.box, geometry.rotation, geometry.width, geometry.height))
            lines.forEach { (box, line) ->
                writeLine(stream, box, scaleX, scaleY, geometry.height, fonts, line)
            }
            stream.restoreGraphicsState()
        }
        return true
    }

    private fun writeLine(
        stream: PDPageContentStream,
        box: Rect,
        scaleX: Float,
        scaleY: Float,
        pageHeight: Float,
        fonts: AnnotationFonts,
        text: String
    ) {
        val runs = fonts.runs(text, bold = false)
        val fontSize = box.height() * scaleY
        val width = fonts.width(runs, fontSize)
        if (width > 0f) {
            stream.beginText()
            stream.setRenderingMode(RenderingMode.NEITHER)
            stream.setHorizontalScaling(PERCENT * box.width() * scaleX / width)
            val baseline = pageHeight - box.bottom * scaleY + fontSize * DESCENDER_FRACTION
            stream.newLineAtOffset(box.left * scaleX, baseline)
            runs.forEach { run ->
                stream.setFont(run.font, fontSize)
                stream.showText(run.text)
            }
            stream.endText()
        }
    }

    private companion object {
        const val DEVANAGARI_FONT = "paperloom/ocr/noto_sans_devanagari.ttf"
        const val DESCENDER_FRACTION = 0.18f
        const val PERCENT = 100f
    }
}
