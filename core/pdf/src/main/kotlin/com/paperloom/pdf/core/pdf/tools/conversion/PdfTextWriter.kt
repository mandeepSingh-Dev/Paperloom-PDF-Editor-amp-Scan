/**
 * Writes two UTF-8 text variants in one PDFBox traversal without buffering full document text.
 */
package com.paperloom.pdf.core.pdf.tools.conversion

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.tools.WORK_SHARE
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.Writer
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Extracts the existing text layer of [pdf] to two UTF-8 files in [job].
 *
 * @param base source display name without extension.
 * @param onProgress reports entry into extraction and saving.
 * @return plain text first and numbered page-break text second.
 */
internal suspend fun exportPdfText(
    pdf: PDDocument,
    job: TempJob,
    base: String,
    onProgress: suspend (ToolProgress) -> Unit
): AppResult<List<ProcessedFile>> {
    val plain = job.file("plain.txt")
    val marked = job.file("pages.txt")
    onProgress(ToolProgress(ToolStep.Processing, null))
    val context = currentCoroutineContext()
    plain.bufferedWriter(Charsets.UTF_8).use { first ->
        marked.bufferedWriter(Charsets.UTF_8).use { second ->
            val stripper = PageBreakStripper(second, context).apply {
                sortByPosition = true
                setPageEnd("\n")
            }
            stripper.writeText(pdf, SharedTextWriter(first, second))
            stripper.markThrough(pdf.numberOfPages)
        }
    }
    onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
    return AppResult.Success(
        listOf(ProcessedFile(plain, "${base}_text.txt"), ProcessedFile(marked, "${base}_pages.txt"))
    )
}

/** Adds visible page markers only to the annotated result. */
private class PageBreakStripper(
    private val marked: Writer,
    private val context: CoroutineContext
) : PDFTextStripper() {
    private var next = 1

    override fun startPage(page: PDPage) {
        context.ensureActive()
        markThrough(currentPageNo)
        super.startPage(page)
    }

    override fun processPage(page: PDPage) {
        context.ensureActive()
        super.processPage(page)
    }

    /** Includes [page] and any blank pages that PDFBox skipped before it. */
    fun markThrough(page: Int) {
        while (next <= page) {
            context.ensureActive()
            if (next > 1) marked.write("\n")
            marked.write("--- Page $next ---\n")
            next++
        }
    }
}

/** Writes extracted text to both variants; the calling scope owns and closes the streams. */
private class SharedTextWriter(private val plain: Writer, private val marked: Writer) : Writer() {
    override fun write(buffer: CharArray, offset: Int, length: Int) {
        plain.write(buffer, offset, length)
        marked.write(buffer, offset, length)
    }

    override fun flush() {
        plain.flush()
        marked.flush()
    }

    override fun close() = flush()
}
