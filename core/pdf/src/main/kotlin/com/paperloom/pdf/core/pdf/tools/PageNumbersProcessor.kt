/**
 * Page Numbers tool processor in core:pdf (P12.5). Opens a scratch copy and writes a separate result.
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
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.tom_roush.pdfbox.pdmodel.PDDocument
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Writes sequential labels on visible pages of one PDF.
 *
 * @param files reads the source display name for the result.
 * @param documents opens PDFs with scratch storage and the tool's password policy.
 * @param dispatchers runs PDF work on IO.
 * @param logger records catalogue errors through the tool runner.
 */
internal class PageNumbersProcessor @Inject constructor(
    private val files: FileRepository,
    private val documents: ToolDocuments,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    /** Selects this processor for Page Numbers jobs. */
    override val tools: Set<ToolId> = setOf(ToolId.PageNumbers)

    /**
     * Numbers the first input as `input.options` ([ToolOptions.PageNumbers]) says.
     *
     * @param input the picked document, numbering options and temporary job.
     * @param onProgress reports reading, page processing and saving.
     * @return one output, or E41, E01/E02, E10/E20/E27, E21, E25, E03 or E40.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.firstOrNull()
        val options = input.options as? ToolOptions.PageNumbers
        if (ref == null || options == null) return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        return files.describe(ref).flatMap { described ->
            val base = ToolDocuments.baseName(described.displayName)
            runPageTool(input.tool, dispatchers, logger) {
                val opened = ArrayList<PDDocument>(1)
                try {
                    documents.open(ref, input.job, INPUT_NAME, opened).flatMap { document ->
                        stamp(document, options, Output(base, input.job), onProgress)
                    }
                } finally {
                    opened.closeAll()
                }
            }
        }
    }

    /** Numbers each eligible page, checking cancellation between pages, then saves the output. */
    private suspend fun stamp(
        document: PDDocument,
        options: ToolOptions.PageNumbers,
        output: Output,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val total = document.numberOfPages
        if (total == 0) return AppResult.Failure(AppError.ToolFailed())
        document.pages.forEachIndexed { index, page ->
            currentCoroutineContext().ensureActive()
            options.label(index, total)?.let { label -> stampPageNumber(document, page, label, options.position) }
            onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * (index + 1) / total, index + 1, total))
        }
        onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
        val file = output.job.file(OUTPUT_NAME)
        document.save(file)
        return AppResult.Success(listOf(ProcessedFile(file, ToolDocuments.outputName(output.base, OUTPUT_SUFFIX))))
    }

    private companion object {
        const val INPUT_NAME = "input.pdf"
        const val OUTPUT_NAME = "numbered.pdf"
        const val OUTPUT_SUFFIX = "numbered"
    }
}
