/**
 * The Images to PDF and Scan tools' work (`core:pdf`, Phase 10: P10.1, P10.3).
 *
 * Both turn a list of pictures into one PDF, one page per picture, so one processor serves both:
 * - **Images to PDF** (`ToolOptions.ImagesToPdf`): Photo Picker pictures with the user's rotation
 *   and crop; page size Fit image / A4 / Letter, margin, quality. Output `Images_<date>.pdf`.
 * - **Scan** (`ToolOptions.Scan`): the ML Kit scanner's JPEGs after Scan review (rotation, crop,
 *   filter); page size and quality, no margin. Output `<name the user chose>.pdf` — a scan's
 *   default name starts with "Scan_", which is what the library's Scans filter looks for.
 *
 * Neither tool has an input PDF (`ToolRunInput.inputs` is empty; the pictures travel in the
 * options). Memory: the document keeps everything in scratch files inside the job folder
 * (`PdfMemory.heavy`), and pictures are loaded, embedded as JPEG and recycled one at a time
 * ([PictureLoader] samples huge photos down while decoding), so a 40-photo run holds one picture in
 * memory at a time (BUILD_PLAN Phase 10 "Done when"). Bound in `di/CreateToolsModule`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.ImageQuality
import com.paperloom.pdf.core.model.tool.OcrScript
import com.paperloom.pdf.core.model.tool.PageMargin
import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.ocr.OcrTextLayer
import com.paperloom.pdf.core.pdf.tools.create.PictureLoader
import com.paperloom.pdf.core.pdf.tools.create.PicturePageLayout
import com.paperloom.pdf.core.pdf.tools.create.jpegQuality
import com.paperloom.pdf.core.pdf.tools.create.maxLongSide
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Makes a PDF from pictures.
 *
 * @param pictures loads scanned or imported images.
 * @param time supplies default output timestamps.
 * @param dispatchers runs PDF work on IO.
 * @param logger records catalogue errors.
 * @param ocr appends a text layer to a searchable scan.
 */
internal class ImagePdfProcessor @Inject constructor(
    private val pictures: PictureLoader,
    private val time: TimeSource,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
    private val ocr: OcrTextLayer
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.ImagesToPdf, ToolId.Scan)

    /**
     * Builds the PDF described by `input.options`.
     *
     * @return one output, or E41 (no / unknown options, no pictures, more than
     *   [ImagePage.MAX_PAGES]), E01 / E02 (a picture is gone or its access was lost), E20 (a picture
     *   can't be decoded), E03 storage full, E40 out of memory.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val job = jobFor(input.options) ?: return AppResult.Failure(AppError.ToolFailed())
        if (job.pages.isEmpty() || job.pages.size > ImagePage.MAX_PAGES) return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val output = input.job.file(OUTPUT_NAME)
        return runPageTool(input.tool, dispatchers, logger) {
            PDDocument(PdfMemory.heavy(input.job.directory)).use { document ->
                val total = job.pages.size
                val pictureShare = if (job.ocrScript == null) WORK_SHARE else WORK_SHARE / OCR_PROGRESS_PARTS
                for ((index, page) in job.pages.withIndex()) {
                    currentCoroutineContext().ensureActive()
                    if (!addPicturePage(document, page, job)) return@runPageTool AppResult.Failure(AppError.Corrupt())
                    onProgress(ToolProgress(ToolStep.Processing, pictureShare * (index + 1) / total, index + 1, total))
                }
                save(document, job, output, onProgress)
            }
        }
    }

    private suspend fun save(
        document: PDDocument,
        job: PictureJob,
        output: java.io.File,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        suspend fun write(): AppResult<List<ProcessedFile>> {
            onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
            document.save(output)
            return AppResult.Success(listOf(ProcessedFile(output, job.fileName)))
        }
        val script = job.ocrScript ?: return write()
        val total = document.numberOfPages
        return ocr.fonts(document, script).use { fonts ->
            ocr.append(document, (0 until total).toList(), script, fonts) { recognized ->
                val share = WORK_SHARE / OCR_PROGRESS_PARTS
                onProgress(ToolProgress(ToolStep.Processing, share + share * recognized / total, recognized, total))
            }.flatMap { write() }
        }
    }

    /**
     * Loads [page], embeds it as JPEG and adds a page around it.
     *
     * @return false when the picture can't be decoded.
     */
    private fun addPicturePage(document: PDDocument, page: ImagePage, job: PictureJob): Boolean {
        val bitmap = pictures.load(page, job.quality.maxLongSide) ?: return false
        try {
            val image = JPEGFactory.createFromImage(document, bitmap, job.quality.jpegQuality)
            val place = PicturePageLayout.place(bitmap.width, bitmap.height, job.pageSize, job.margin)
            val pdfPage = PDPage(PDRectangle(place.pageWidth, place.pageHeight))
            document.addPage(pdfPage)
            PDPageContentStream(document, pdfPage).use { content ->
                content.drawImage(image, place.x, place.y, place.width, place.height)
            }
        } finally {
            // The JPEG bytes now live in the document's scratch file; the pixels can go.
            bitmap.recycle()
        }
        return true
    }

    /** The run's pictures and settings from either tool's options; null for other options. */
    private fun jobFor(options: ToolOptions): PictureJob? = when (options) {
        is ToolOptions.ImagesToPdf -> PictureJob(
            pages = options.images,
            pageSize = options.pageSize,
            margin = options.margin,
            quality = options.quality,
            // "Images_2026-12-04_18-42.pdf"
            fileName = ToolDocuments.outputName(IMAGES_PREFIX, timestamp())
        )

        is ToolOptions.Scan -> PictureJob(
            pages = options.pages,
            pageSize = options.pageSize,
            margin = PageMargin.None,
            quality = options.quality,
            fileName = options.name.trim().ifEmpty { "${SCAN_PREFIX}_${timestamp()}" } + PDF_EXTENSION,
            ocrScript = options.ocrScript
        )

        else -> null
    }

    /** "2026-12-04_18-42" in the phone's time zone (default names, never logged). */
    private fun timestamp(): String =
        Instant.ofEpochMilli(time.nowMillis()).atZone(ZoneId.systemDefault()).format(STAMP_FORMAT)

    /** One run's pictures and settings. `fileName` is user data: never logged. */
    private data class PictureJob(
        val pages: List<ImagePage>,
        val pageSize: PdfPageSize,
        val margin: PageMargin,
        val quality: ImageQuality,
        val fileName: String,
        val ocrScript: OcrScript? = null
    ) {
        override fun toString(): String = "PictureJob(${pages.size} pages)"
    }

    private companion object {
        const val OCR_PROGRESS_PARTS = 2
        const val OUTPUT_NAME = "pictures.pdf"
        const val IMAGES_PREFIX = "Images"
        const val SCAN_PREFIX = "Scan"
        const val PDF_EXTENSION = ".pdf"
        val STAMP_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm", Locale.ROOT)
    }
}
