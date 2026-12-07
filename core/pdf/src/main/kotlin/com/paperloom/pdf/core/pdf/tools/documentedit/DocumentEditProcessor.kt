/**
 * Worker entry point for Header & footer, Metadata and Bookmarks edits.
 */
package com.paperloom.pdf.core.pdf.tools.documentedit

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.onSuccess
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.tool.DocumentEdits
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.paperloom.pdf.core.pdf.tools.WORK_SHARE
import com.paperloom.pdf.core.pdf.tools.runPageTool
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Applies sensitive in-memory edit drafts to scratch PDFs.
 *
 * @param files reads the original display name.
 * @param loader opens the PDF.
 * @param drafts provides each private draft by opaque handle.
 * @param time supplies the date used for Header & footer.
 * @param dispatchers runs PdfBox work on IO.
 * @param logger reports catalogue errors through the shared runner.
 */
internal class DocumentEditProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val drafts: ToolSecretStore,
    private val time: TimeSource,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {
    /** Supported tools. */
    override val tools: Set<ToolId> = setOf(ToolId.HeaderFooter, ToolId.Metadata, ToolId.Bookmarks)

    /** Reads [input]'s draft and writes one result, reporting [onProgress]. */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val options = input.options as? ToolOptions.DocumentEdit
        val source = input.inputs.singleOrNull()
        if (options == null || source == null) return AppResult.Failure(AppError.ToolFailed())
        val edit = DocumentEdits.decode(drafts.get(options.draftId))
        val suffix = when {
            input.tool == ToolId.HeaderFooter && edit is DocumentEdits.Bands -> "header-footer"
            input.tool == ToolId.Metadata && edit is DocumentEdits.Details -> "details"
            input.tool == ToolId.Bookmarks && edit is DocumentEdits.Bookmarks -> "bookmarks"
            else -> return AppResult.Failure(AppError.ToolFailed())
        }
        checkNotNull(edit)
        onProgress(ToolProgress(ToolStep.Reading, null))
        return files.describe(source).flatMap { info ->
            runPageTool(input.tool, dispatchers, logger) {
                loader.headerError(source)?.let { return@runPageTool AppResult.Failure(it) }
                loader.load(source, null, PdfMemory.heavy(input.job.directory)).use { pdf ->
                    loader.structureError(pdf)?.let { return@use AppResult.Failure(it) }
                    if (pdf.isEncrypted && !pdf.currentAccessPermission.canModify()) {
                        return@use AppResult.Failure(AppError.UnsupportedRestricted())
                    }
                    applyEdit(pdf, edit, info.displayName, onProgress).flatMap {
                        onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                        val file = input.job.file("$suffix.pdf")
                        if (pdf.isEncrypted) reprotect(pdf)
                        pdf.save(file)
                        val name = ToolDocuments.outputName(ToolDocuments.baseName(info.displayName), suffix)
                        AppResult.Success(listOf(ProcessedFile(file, name)))
                    }
                }
            }
        }.onSuccess { drafts.remove(options.draftId) }
    }

    /** Invokes the selected writer and forwards its catalogue error when it cannot proceed. */
    private suspend fun applyEdit(
        pdf: PDDocument,
        edit: DocumentEdits,
        name: String,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<Unit> {
        onProgress(ToolProgress(ToolStep.Processing, null))
        return when (edit) {
            is DocumentEdits.Bands -> writeBands(pdf, edit, name, onProgress)
            is DocumentEdits.Details -> AppResult.Success(pdf.writeDetails(edit))
            is DocumentEdits.Bookmarks -> pdf.writeBookmarks(edit)
        }
    }

    /** Validates and stamps all pages with a single date, checking cancellation between pages. */
    private suspend fun writeBands(
        pdf: PDDocument,
        edit: DocumentEdits.Bands,
        name: String,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<Unit> {
        if (edit.pageCount != pdf.numberOfPages || edit.header.size != SLOTS || edit.footer.size != SLOTS) {
            return AppResult.Failure(AppError.ToolFailed())
        }
        val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
            .format(Instant.ofEpochMilli(time.nowMillis()).atZone(ZoneId.systemDefault()))
        pdf.pages.forEachIndexed { index, page ->
            currentCoroutineContext().ensureActive()
            stampBands(pdf, page, edit, index + 1, date, name)
            val total = pdf.numberOfPages
            onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * (index + 1) / total, index + 1, total))
        }
        return AppResult.Success(Unit)
    }

    /** Keeps access flags when a permitted PDF had an owner-only password. */
    private fun reprotect(document: PDDocument) {
        val policy = StandardProtectionPolicy(UUID.randomUUID().toString(), "", document.currentAccessPermission)
        policy.encryptionKeyLength = AES_BITS
        document.protect(policy)
    }

    private companion object {
        const val SLOTS = 3
        const val AES_BITS = 256
    }
}
