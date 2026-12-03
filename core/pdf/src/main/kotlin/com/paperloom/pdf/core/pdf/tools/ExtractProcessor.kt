/**
 * The Extract pages tool's work (`core:pdf`, session 8A; screen in 8B, P8.4).
 *
 * Copies the picked pages of one PDF into a new file (`{name}_extracted.pdf`), or into one file
 * per page (`{name}_page3.pdf` …), inside the run's temp job. Pages come from the screen as range
 * text ("1-3,7", `ToolOptions.Extract.pages`) and are written in page order. The input is never
 * changed. Bound into the worker's processor set in `di/PageToolsModule`.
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

/** Extracts pages. */
internal class ExtractProcessor @Inject constructor(
    private val files: FileRepository,
    private val documents: ToolDocuments,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.ExtractPages)

    /**
     * Extracts pages of the first input as `input.options` ([ToolOptions.Extract]) says.
     *
     * @return one output, or one per page; or E41 (no input or no options), E01/E02,
     *   E10/E20/E27, E21, E25, E43 (the pages don't fit the file), E03, E40.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.firstOrNull()
        val options = input.options as? ToolOptions.Extract
        if (ref == null || options == null) return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val base = when (val described = files.describeAll(listOf(ref))) {
            is AppResult.Success -> ToolDocuments.baseName(described.value.first().displayName)
            is AppResult.Failure -> return described
        }
        return runPageTool(input.tool, dispatchers, logger) {
            val opened = ArrayList<PDDocument>(1)
            try {
                documents.open(ref, input.job, INPUT_NAME, opened).flatMap { source ->
                    ToolDocuments.pageIndices(options.pages, source.numberOfPages).flatMap { pages ->
                        AppResult.Success(write(source, pages, options.onePerPage, Output(base, input.job), onProgress))
                    }
                }
            } finally {
                opened.closeAll()
            }
        }
    }

    /** Writes [pages] (0-based) as one file, or one file per page when [onePerPage]. */
    private suspend fun write(
        source: PDDocument,
        pages: List<Int>,
        onePerPage: Boolean,
        output: Output,
        onProgress: suspend (ToolProgress) -> Unit
    ): List<ProcessedFile> {
        val (base, job) = output
        if (!onePerPage) {
            onProgress(ToolProgress(ToolStep.Processing, fraction = null, page = 0, pageCount = pages.size))
            val file = job.file(OUTPUT_NAME)
            PageSubsetWriter.write(source, pages, file, job.directory)
            onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
            return listOf(ProcessedFile(file, ToolDocuments.outputName(base, OUTPUT_SUFFIX)))
        }
        return pages.mapIndexed { done, index ->
            currentCoroutineContext().ensureActive()
            val file = job.file("page_${index + 1}.pdf")
            PageSubsetWriter.write(source, listOf(index), file, job.directory)
            onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * (done + 1) / pages.size, done + 1, pages.size))
            ProcessedFile(file, ToolDocuments.outputName(base, "$PAGE_SUFFIX${index + 1}"))
        }
    }

    /** Constants. */
    private companion object {
        /** Neutral names inside the job folder (ADR-007). */
        const val INPUT_NAME = "input.pdf"
        const val OUTPUT_NAME = "extracted.pdf"

        const val OUTPUT_SUFFIX = "extracted"
        const val PAGE_SUFFIX = "page"
    }
}
