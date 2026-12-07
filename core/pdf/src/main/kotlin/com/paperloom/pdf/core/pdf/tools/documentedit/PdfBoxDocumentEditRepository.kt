/**
 * Reads edit snapshots through isolated PdfBox sessions for the Metadata and Bookmarks tools.
 */
package com.paperloom.pdf.core.pdf.tools.documentedit

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.pages.DocumentEditRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.DocumentDetailsDraft
import com.paperloom.pdf.core.model.tool.OutlineDraftRow
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.outline.outlineNodes
import com.paperloom.pdf.core.pdf.tools.runPageTool
import com.tom_roush.pdfbox.pdmodel.PDDocument
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Implements the main-safe reader contract, with a temp job per load. */
internal class PdfBoxDocumentEditRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val jobs: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : DocumentEditRepository {
    /** Returns the metadata editor snapshot of [ref]. */
    override suspend fun details(ref: PdfDocumentRef): AppResult<DocumentDetailsDraft> =
        read(ref, ToolId.Metadata) { pdf -> AppResult.Success(pdf.readDetails()) }

    /** Returns a complete outline of [ref], or E41 for a tree that is cyclic or too large to edit. */
    override suspend fun bookmarks(ref: PdfDocumentRef): AppResult<List<OutlineDraftRow>> =
        read(ref, ToolId.Bookmarks) { pdf ->
            pdf.outlineNodes(strict = true)?.let { AppResult.Success(it.map { node -> node.row }) }
                ?: AppResult.Failure(AppError.ToolFailed())
        }

    /** Opens [ref] for [tool] on IO and closes it and its scratch files after [block]. */
    private suspend fun <T> read(
        ref: PdfDocumentRef,
        tool: ToolId,
        block: suspend (PDDocument) -> AppResult<T>
    ): AppResult<T> = runPageTool(tool, dispatchers, logger) {
        loader.headerError(ref)?.let { return@runPageTool AppResult.Failure(it) }
        jobs.createJob().flatMap { job ->
            try {
                loader.load(ref, null, PdfMemory.light(job.directory)).use { pdf ->
                    loader.structureError(pdf)?.let { return@use AppResult.Failure(it) }
                    block(pdf)
                }
            } finally {
                withContext(NonCancellable) { jobs.endJob(job) }
            }
        }
    }
}
