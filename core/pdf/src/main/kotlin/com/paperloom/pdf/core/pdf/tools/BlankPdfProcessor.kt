/**
 * The Blank PDF tool's work (`core:pdf`, Phase 10, Create sheet P10.2).
 *
 * Writes a new PDF of empty pages (A4 or Letter, portrait or landscape) into the run's temp job.
 * Takes no input file. Output `Blank_<date>.pdf`; the user can rename it on Result. Bound in
 * `di/CreateToolsModule`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.tools.create.PicturePageLayout
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/** Makes a PDF of empty pages. */
internal class BlankPdfProcessor @Inject constructor(
    private val time: TimeSource,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.BlankPdf)

    /**
     * Writes `pageCount` blank pages (`ToolOptions.BlankPdf`; defaults if absent, count clamped to
     * 1–[ToolOptions.BLANK_MAX_PAGES]).
     *
     * @return one output, or E03 storage full / E04 write failure.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val options = input.options as? ToolOptions.BlankPdf ?: ToolOptions.BlankPdf()
        val count = options.pageCount.coerceIn(1, ToolOptions.BLANK_MAX_PAGES)
        val (shortSide, longSide) = PicturePageLayout.portraitSize(options.pageSize)
        val box = if (options.landscape) PDRectangle(longSide, shortSide) else PDRectangle(shortSide, longSide)
        val output = input.job.file(OUTPUT_NAME)
        val stamp = Instant.ofEpochMilli(time.nowMillis()).atZone(ZoneId.systemDefault()).format(STAMP_FORMAT)
        return runPageTool(input.tool, dispatchers, logger) {
            onProgress(ToolProgress(ToolStep.Processing, fraction = null))
            PDDocument(PdfMemory.heavy(input.job.directory)).use { document ->
                repeat(count) { document.addPage(PDPage(box)) }
                onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                document.save(output)
            }
            AppResult.Success(listOf(ProcessedFile(output, ToolDocuments.outputName(BLANK_PREFIX, stamp))))
        }
    }

    private companion object {
        const val OUTPUT_NAME = "blank.pdf"
        const val BLANK_PREFIX = "Blank"
        val STAMP_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm", Locale.ROOT)
    }
}
