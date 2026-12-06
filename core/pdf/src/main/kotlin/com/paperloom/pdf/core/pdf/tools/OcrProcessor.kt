/**
 * Make Searchable worker (core:pdf, P15.1). Applies OCR to a scratch document and saves a separate PDF.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.tool.OcrScript
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.ocr.OcrTextLayer
import com.paperloom.pdf.core.pdf.ocr.imageOnlyPages
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import javax.inject.Inject

/**
 * Generates searchable PDFs without altering the input.
 *
 * @param files reads the input name for the result.
 * @param documents opens PDF tool inputs.
 * @param textLayer appends OCR output to pages with no PDF text.
 * @param dispatchers runs PDF work on IO.
 * @param logger records non-sensitive catalogue errors.
 */
internal class OcrProcessor @Inject constructor(
    private val files: FileRepository,
    private val documents: ToolDocuments,
    private val textLayer: OcrTextLayer,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {
    /** Selects this processor for Make Searchable jobs. */
    override val tools = setOf(ToolId.Ocr)

    /**
     * Processes [input] and reports page counts through [onProgress].
     *
     * @return a searchable copy, E26 when no scanned text was recognized, or a PDF/write error.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.singleOrNull() ?: return AppResult.Failure(AppError.ToolFailed())
        val options = input.options as? ToolOptions.Ocr ?: ToolOptions.Ocr()
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        return files.describe(ref).flatMap { entry ->
            val name = ToolDocuments.outputName(ToolDocuments.baseName(entry.displayName), OUTPUT_SUFFIX)
            val output = input.job.file(OUTPUT_NAME)
            runPageTool(input.tool, dispatchers, logger) {
                val opened = ArrayList<PDDocument>(1)
                try {
                    val loaded = documents.open(ref, input.job, INPUT_NAME, opened) {
                        it.canModify() && it.canExtractContent()
                    }
                    loaded.flatMap { document ->
                        write(document, options.script, output, onProgress).flatMap {
                            AppResult.Success(listOf(ProcessedFile(output, name)))
                        }
                    }
                } finally {
                    opened.closeAll()
                }
            }
        }
    }

    private suspend fun write(
        document: PDDocument,
        script: OcrScript,
        output: File,
        progress: suspend (ToolProgress) -> Unit
    ): AppResult<Unit> {
        val pages = imageOnlyPages(document)
        return textLayer.fonts(document, script).use { fonts ->
            textLayer.append(document, pages, script, fonts) { complete ->
                progress(ToolProgress(ToolStep.Processing, WORK_SHARE * complete / pages.size, complete, pages.size))
            }.flatMap { recognized ->
                if (recognized == 0 && pages.isNotEmpty()) {
                    AppResult.Failure(AppError.NoText())
                } else {
                    progress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                    document.save(output)
                    AppResult.Success(Unit)
                }
            }
        }
    }

    private companion object {
        const val INPUT_NAME = "ocr_input.pdf"
        const val OUTPUT_NAME = "searchable.pdf"
        const val OUTPUT_SUFFIX = "searchable"
    }
}
