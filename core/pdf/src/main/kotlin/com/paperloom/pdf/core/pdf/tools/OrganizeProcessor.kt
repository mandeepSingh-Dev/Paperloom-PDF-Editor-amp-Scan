/**
 * The Page organizer's work (`core:pdf`, P8.2, session 8C).
 *
 * The organizer screen (`feature:tools-pages`) keeps every move, rotation, deletion and duplicate
 * in memory and sends only the finished page order (`ToolOptions.Organize`, [OrganizePages] text).
 * This processor turns that into a `PagePlan` and hands it to [PageOpsRepository] (P4.6), which
 * rebuilds the page tree in one pass and keeps document-level data (metadata, bookmarks, forms);
 * owner-password-only files keep their restrictions (re-protected with AES-256). The result is
 * `{name}_organized.pdf` inside the run's temp job; the input is never changed. Bound into the
 * worker's processor set in `di/PageToolsModule`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pages.PageOpsRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.pages.PagePlan
import com.paperloom.pdf.core.model.tool.OrganizePages
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import javax.inject.Inject

/** Applies an organized page order. */
internal class OrganizeProcessor @Inject constructor(
    private val files: FileRepository,
    private val pageOps: PageOpsRepository,
    private val insertPages: InsertPagesProcessor
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.Organize)

    /**
     * Writes the first input in the order `input.options` ([ToolOptions.Organize]) gives.
     *
     * @return one output; or E41 `ToolFailed` (no input, no or unreadable options, or the file's
     *   page count changed since the screen read it), E01/E02, E10/E20, E21, E25, E03, E40 from
     *   the page writer.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val insertion = input.options as? ToolOptions.InsertPages
        if (insertion != null) return insertPages.process(input, insertion, onProgress)

        val ref = input.inputs.firstOrNull()
        val options = input.options as? ToolOptions.Organize
        val pages = options?.let { OrganizePages.decode(it.pages, it.pageCount) }
        if (ref == null || options == null || pages == null) return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        return files.describeAll(listOf(ref)).flatMap { described ->
            val base = ToolDocuments.baseName(described.first().displayName)
            val output = input.job.file(OUTPUT_NAME)
            // One pass: the writer loads, rebuilds and saves; no per-page progress to report.
            onProgress(ToolProgress(ToolStep.Processing, fraction = null, page = 0, pageCount = pages.size))
            pageOps.write(ref, null, PagePlan(options.pageCount, pages), output).flatMap {
                onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                AppResult.Success(listOf(ProcessedFile(output, ToolDocuments.outputName(base, OUTPUT_SUFFIX))))
            }
        }
    }

    /** Constants. */
    private companion object {
        /** Neutral name inside the job folder (ADR-007). */
        const val OUTPUT_NAME = "organized.pdf"

        const val OUTPUT_SUFFIX = "organized"
    }
}
