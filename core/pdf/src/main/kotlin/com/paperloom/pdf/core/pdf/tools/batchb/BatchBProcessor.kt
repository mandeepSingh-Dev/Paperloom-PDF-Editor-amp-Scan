/** Worker implementations for embedded images and grayscale PDFs. */
package com.paperloom.pdf.core.pdf.tools.batchb

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.ocr.OcrTextLayer
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.paperloom.pdf.core.pdf.tools.runPageTool
import javax.inject.Inject

/** Handles Batch B's two file-producing operations through the normal worker. */
internal class BatchBProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val ocr: OcrTextLayer,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {
    override val tools = setOf(ToolId.ExtractImages, ToolId.Grayscale)

    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.singleOrNull() ?: return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, null))
        return files.describe(ref).flatMap { entry ->
            val base = ToolDocuments.baseName(entry.displayName)
            runPageTool(input.tool, dispatchers, logger) {
                loader.headerError(ref)?.let { return@runPageTool AppResult.Failure(it) }
                loader.load(ref, null, PdfMemory.heavy(input.job.directory)).use { pdf ->
                    loader.structureError(pdf)?.let { return@use AppResult.Failure(it) }
                    if (input.tool == ToolId.Grayscale && pdf.signatureDictionaries.isNotEmpty()) {
                        return@use AppResult.Failure(AppError.UnsupportedSigned())
                    }
                    val access = pdf.currentAccessPermission
                    if (pdf.isEncrypted && (!access.canExtractContent() || input.tool == ToolId.Grayscale)) {
                        return@use AppResult.Failure(AppError.UnsupportedRestricted())
                    }
                    when (val options = input.options) {
                        is ToolOptions.ExtractImages -> if (input.tool == ToolId.ExtractImages) {
                            pdf.extractImageArchive(input.job, base, options, onProgress)
                        } else AppResult.Failure(AppError.ToolFailed())
                        is ToolOptions.Grayscale -> if (input.tool == ToolId.Grayscale) {
                            pdf.writeGrayscale(input.job, base, options.script, ocr, onProgress)
                        } else AppResult.Failure(AppError.ToolFailed())
                        else -> AppResult.Failure(AppError.ToolFailed())
                    }
                }
            }
        }
    }
}
