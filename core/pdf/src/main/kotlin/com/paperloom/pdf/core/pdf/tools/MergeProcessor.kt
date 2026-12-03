/**
 * The Merge tool's work (`core:pdf`, session 8A, P8.1).
 *
 * Joins 2–20 PDFs in the user's order into one new file, inside the run's temp job:
 * 1. Opens every input with file-backed scratch memory (plan §9.9 "temp-file memory mode"; a
 *    10-file / 300-page merge never holds pages in RAM) and checks its page selection.
 * 2. Drops the pages the user didn't pick, then appends each file with PdfBox's
 *    `PDFMergerUtility.appendDocument`, which deep-copies pages, forms (renaming clashing field
 *    names) and, unless replaced, the files' bookmarks into the new document.
 * 3. Optional: a blank page between files, every page scaled to A4 ([A4Fitter]), one bookmark per
 *    file named after it (replacing the files' own bookmarks).
 * 4. Saves once to the job folder; `ToolWorker` moves it to the outputs store.
 *
 * The inputs are never changed. All inputs stay open until the result is saved, because copied
 * objects may still be read from them while saving. Bound into the worker's processor set in
 * `di/PageToolsModule`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.map
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfMemory
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PageMode
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageFitDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Merges PDFs. */
internal class MergeProcessor @Inject constructor(
    private val files: FileRepository,
    private val documents: ToolDocuments,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.Merge)

    /**
     * Merges `input.inputs` with `input.options` ([ToolOptions.Merge]; defaults if absent).
     *
     * @return one output `{first name}_merged.pdf`, or E41 (fewer than two inputs), E01/E02 (an
     *   input is gone), E10/E20/E27 (not a PDF, damaged, no pages), E21 (an input needs a
     *   password), E25 (an input forbids page assembly), E43 (a page selection no longer fits the
     *   file), E03 storage full, E40 out of memory.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        if (input.inputs.size < MIN_FILES) return AppResult.Failure(AppError.ToolFailed())
        val options = input.options as? ToolOptions.Merge ?: ToolOptions.Merge()
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val names = when (val described = files.describeAll(input.inputs)) {
            is AppResult.Success -> described.value.map { ToolDocuments.baseName(it.displayName) }
            is AppResult.Failure -> return described
        }
        val output = input.job.file(OUTPUT_NAME)
        return runPageTool(input.tool, dispatchers, logger) {
            val opened = ArrayList<PDDocument>(input.inputs.size)
            try {
                openAll(input, options, opened).map { sources ->
                    merge(sources, options, names, input.job, onProgress)
                }
            } finally {
                opened.closeAll()
            }
        }.map { listOf(ProcessedFile(output, ToolDocuments.outputName(names.first(), OUTPUT_SUFFIX))) }
    }

    /**
     * Opens every input and resolves its page selection.
     *
     * @return (document, 0-based pages to keep) per input, or the first input's error.
     */
    private suspend fun openAll(
        input: ToolRunInput,
        options: ToolOptions.Merge,
        opened: MutableList<PDDocument>
    ): AppResult<List<Source>> {
        val sources = ArrayList<Source>(input.inputs.size)
        for ((index, ref) in input.inputs.withIndex()) {
            currentCoroutineContext().ensureActive()
            val document = when (val open = documents.open(ref, input.job, "input_$index.pdf", opened)) {
                is AppResult.Success -> open.value
                is AppResult.Failure -> return open
            }
            val text = options.files.getOrNull(index)?.pages.orEmpty()
            when (val pages = ToolDocuments.pageIndices(text, document.numberOfPages)) {
                is AppResult.Success -> sources += Source(document, pages.value)
                is AppResult.Failure -> return pages
            }
        }
        return AppResult.Success(sources)
    }

    /**
     * Builds the merged document and saves it as [OUTPUT_NAME] in [job].
     *
     * @return the output's page count.
     */
    private suspend fun merge(
        sources: List<Source>,
        options: ToolOptions.Merge,
        names: List<String>,
        job: TempJob,
        onProgress: suspend (ToolProgress) -> Unit
    ): Int = PDDocument(PdfMemory.heavy(job.directory)).use { target ->
        val merger = PDFMergerUtility()
        val total = sources.sumOf { it.pages.size }
        val firstPages = ArrayList<Int>(sources.size)
        var done = 0
        for ((index, source) in sources.withIndex()) {
            currentCoroutineContext().ensureActive()
            keepOnly(source.document, source.pages)
            // The file-name bookmarks replace the files' own ones (else both would be listed).
            if (options.bookmarkEachFile) source.document.documentCatalog.documentOutline = null
            firstPages += target.numberOfPages
            merger.appendDocument(target, source.document)
            done += source.pages.size
            onProgress(ToolProgress(ToolStep.Processing, WORK_SHARE * done / total, done, total))
            if (options.blankPageBetween && index < sources.lastIndex) target.addPage(blankLike(target.lastPage()))
        }
        currentCoroutineContext().ensureActive()
        if (options.makeA4) A4Fitter.fitAll(target)
        if (options.bookmarkEachFile) addBookmarks(target, firstPages, names)
        onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
        target.save(job.file(OUTPUT_NAME))
        target.numberOfPages
    }

    /** Removes every page of [document] not in [keep] (0-based, ascending), last page first. */
    private fun keepOnly(document: PDDocument, keep: List<Int>) {
        if (keep.size == document.numberOfPages) return
        val wanted = keep.toHashSet()
        // Backwards, so earlier indices stay valid while removing.
        for (index in document.numberOfPages - 1 downTo 0) {
            if (index !in wanted) document.removePage(index)
        }
    }

    private fun PDDocument.lastPage(): PDPage = getPage(numberOfPages - 1)

    /** An empty page the size and orientation of [page]. */
    private fun blankLike(page: PDPage): PDPage {
        val box = page.mediaBox
        return PDPage(PDRectangle(box.width, box.height)).apply { rotation = page.rotation }
    }

    /** One top-level bookmark per file, named after it, opening its first page; outline shown on open. */
    private fun addBookmarks(target: PDDocument, firstPages: List<Int>, names: List<String>) {
        val outline = PDDocumentOutline()
        firstPages.forEachIndexed { index, first ->
            val item = PDOutlineItem()
            item.title = names[index]
            item.destination = PDPageFitDestination().apply { page = target.getPage(first) }
            outline.addLast(item)
        }
        outline.openNode()
        target.documentCatalog.documentOutline = outline
        target.documentCatalog.pageMode = PageMode.USE_OUTLINES
    }

    /** An open input and the pages taken from it. */
    private class Source(val document: PDDocument, val pages: List<Int>)

    /** Constants. */
    private companion object {
        const val MIN_FILES = 2

        /** Neutral name inside the job folder (ADR-007). */
        const val OUTPUT_NAME = "merged.pdf"

        /** Output display name: `{first file}_merged.pdf` (BUILD_PLAN P7.7 `{name}_{tool}`). */
        const val OUTPUT_SUFFIX = "merged"
    }
}
