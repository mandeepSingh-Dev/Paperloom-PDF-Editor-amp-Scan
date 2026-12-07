/**
 * The one input of a single-file page tool (`feature:tools-pages`, session 8B).
 *
 * Extract pages (P8.4) and Split (P8.3) both start from one picked PDF and need its name, size
 * and page count before they can draw anything (page grid, preview strip, "12 pages · 5.8 MB").
 * [loadPagesToolFile] reads them through the repositories (IO happens inside them, CLAUDE.md);
 * the Page organizer (8C) can use the same helper.
 */
package com.paperloom.pdf.feature.tools.pages.common

import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.feature.tools.pages.R

/**
 * What a page tool knows about its input.
 *
 * @property ref the file. Never logged.
 * @property name display name with `.pdf`. User data: never logged.
 * @property sizeBytes size in bytes, or -1 when unknown.
 * @property firstPageSize the displayed size of the first page when known.
 * @property pageCount pages, at least 1.
 */
data class PagesToolFile(
    val ref: PdfDocumentRef,
    val name: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val firstPageSize: PageSize? = null
) {
    /** The name without `.pdf`, as the processors use it for output names (`{base}_part1.pdf`). */
    val baseName: String
        get() = if (name.endsWith(FileNameValidator.PDF_EXTENSION, ignoreCase = true)) {
            name.dropLast(FileNameValidator.PDF_EXTENSION.length)
        } else {
            name
        }

    /** "Report.pdf · 12 pages · 5.8 MB" (size left out when unknown), the line under the title. */
    val summary: UiText
        get() {
            val pages = UiText.Plural(R.plurals.pages_tool_pages, pageCount, listOf(pageCount))
            return if (sizeBytes >= 0) {
                UiText.Resource(R.string.pages_tool_summary_three, listOf(name, pages, UiText.FileSize(sizeBytes)))
            } else {
                UiText.Resource(R.string.pages_tool_summary_two, listOf(name, pages))
            }
        }

    /**
     * Image model of one page for the kit's page tiles (rendered by the app's `PdfPageFetcher`).
     *
     * @param index zero-based page.
     * @param widthPx bitmap width; one fixed width per screen so repeats hit the image cache.
     */
    fun page(index: Int, widthPx: Int): PdfPageRequest = PdfPageRequest(ref, index, widthPx)

    /** Hides the name and URI (ADR-007). */
    override fun toString(): String = "PagesToolFile(pages=$pageCount, size=$sizeBytes)"
}

/**
 * Reads name, size and page count of [ref].
 *
 * @return the details, or the repositories' errors: E01/E02 (gone / no access), E10/E20/E27
 *   (not a PDF / damaged / empty), E21 (needs a password; page tools don't prompt for one).
 */
suspend fun loadPagesToolFile(
    files: FileRepository,
    pdf: PdfRepository,
    ref: PdfDocumentRef
): AppResult<PagesToolFile> = files.describe(ref).flatMap { entry ->
    pdf.inspect(ref).flatMap { info ->
        AppResult.Success(PagesToolFile(ref, entry.displayName, entry.sizeBytes, info.pageCount, info.firstPageSize))
    }
}
