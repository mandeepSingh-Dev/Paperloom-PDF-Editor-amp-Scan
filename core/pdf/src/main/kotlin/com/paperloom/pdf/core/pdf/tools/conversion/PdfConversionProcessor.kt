/**
 * PDF conversion worker. Opens one permitted input and writes an archive or UTF-8 text results.
 */
package com.paperloom.pdf.core.pdf.tools.conversion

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
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.paperloom.pdf.core.pdf.tools.runPageTool
import javax.inject.Inject

/**
 * Streams PDF conversion to the job folder.
 *
 * @param files source file descriptions and output naming.
 * @param loader opens PDFs with app-private scratch storage.
 * @param dispatchers runs conversion on IO.
 * @param logger reports catalogue error codes through the shared runner.
 */
internal class PdfConversionProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {
    /** Conversion jobs supported by this processor. */
    override val tools: Set<ToolId> = setOf(ToolId.PdfToImages, ToolId.PdfToText)

    /** Reads [input] and reports [onProgress] while producing its results. */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.singleOrNull() ?: return AppResult.Failure(AppError.ToolFailed())
        val options = input.options
        onProgress(ToolProgress(ToolStep.Reading, null))
        return files.describe(ref).flatMap { entry ->
            runPageTool(input.tool, dispatchers, logger) {
                loader.headerError(ref)?.let { return@runPageTool AppResult.Failure(it) }
                loader.load(ref, null, PdfMemory.heavy(input.job.directory)).use { pdf ->
                    loader.structureError(pdf)?.let { return@use AppResult.Failure(it) }
                    if (pdf.isEncrypted && !pdf.currentAccessPermission.canExtractContent()) {
                        return@use AppResult.Failure(AppError.UnsupportedRestricted())
                    }
                    val base = ToolDocuments.baseName(entry.displayName)
                    when {
                        input.tool == ToolId.PdfToImages && options is ToolOptions.PdfToImages ->
                            exportImageArchive(pdf, options, input.job, base, onProgress)

                        input.tool == ToolId.PdfToText && options == ToolOptions.None ->
                            exportPdfText(pdf, input.job, base, onProgress)

                        else -> AppResult.Failure(AppError.ToolFailed())
                    }
                }
            }
        }
    }
}
