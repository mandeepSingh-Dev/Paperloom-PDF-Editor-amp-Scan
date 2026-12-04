/**
 * Small helpers every page-tool processor uses (`core:pdf`, session 8A, Phase 8).
 *
 * [runPageTool] is the processors' `pdfCatching` + IO + logging wrapper: PdfBox work runs on the
 * IO dispatcher, every failure becomes a catalogue `AppError` (ADR-006) and is logged with the
 * tool key and code only (ADR-007). [describeAll] reads the inputs' display names, which the tools
 * need for output names and Merge's bookmarks.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.withContext

/** Log tag shared by the page tools. */
internal const val PAGE_TOOLS_TAG = "PageTools"

/** Share of the progress ring for the page work; the rest is saving. */
internal const val WORK_SHARE = 0.9f

/**
 * Runs [block] on IO, maps PdfBox failures to catalogue errors and logs failures without user data.
 *
 * @param tool for the log line.
 * @param passwordSupplied true when [block] opens the file with a password the user typed
 *   (Unlock, Phase 9): a rejected password then maps to E22 `WrongPassword` instead of E21.
 * @param block the blocking PDF work; may suspend for progress and cancellation checks.
 * @return [block]'s result or the mapped error (E04, E10, E20, E21, E22, E25, E03, E40 …).
 */
internal suspend fun <T> runPageTool(
    tool: ToolId,
    dispatchers: DispatcherProvider,
    logger: Logger,
    passwordSupplied: Boolean = false,
    block: suspend () -> AppResult<T>
): AppResult<T> = withContext(dispatchers.io) {
    pdfCatching(passwordSupplied) { block() }.flatMap { it }
}.onFailure { error ->
    logger.w(PAGE_TOOLS_TAG) { "${tool.key} failed: ${error.code} (${error.cause?.javaClass?.simpleName})" }
}

/**
 * Describes every input, in order.
 *
 * @return the entries, or the first input's E01 `FileNotFound` / E02 `PermissionLost`.
 */
internal suspend fun FileRepository.describeAll(refs: List<PdfDocumentRef>): AppResult<List<FileEntry>> {
    val entries = ArrayList<FileEntry>(refs.size)
    for (ref in refs) {
        when (val described = describe(ref)) {
            is AppResult.Success -> entries += described.value
            is AppResult.Failure -> return described
        }
    }
    return AppResult.Success(entries)
}

/**
 * Where a tool's outputs go and how they're named.
 *
 * @property base the input's name without `.pdf` (user data, never logged).
 * @property job the run's temp job; outputs are written inside it.
 */
internal data class Output(val base: String, val job: TempJob) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "Output(${job.id})"
}

/** Closes every document in this list (releasing their scratch files) and empties it. */
internal fun MutableList<PDDocument>.closeAll() {
    forEach(PDDocument::close)
    clear()
}
