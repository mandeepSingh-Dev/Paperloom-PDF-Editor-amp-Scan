/**
 * The page-operations model (`core:model`, P4.6).
 *
 * One model for every tool that rearranges pages: Page organizer (P8.2), Extract (P8.4), Merge
 * (P8.1), Annotate's page panel (Phase 11) and Insert pages (P16.3). Screens keep a list of
 * [PageOp]s (which makes undo/redo trivial: drop the last op and re-plan); `PagePlanner`
 * (`core:domain`) folds them into a [PagePlan]; `PageOpsRepository` (`core:pdf`) writes the plan
 * to a new file in a single pass on Save.
 *
 * All positions and page indices are **zero-based**. Positions refer to the plan as it is when
 * the op is applied, i.e. after all earlier ops.
 */
package com.paperloom.pdf.core.model.pages

import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** One user action on the page list. */
sealed interface PageOp {

    /**
     * Rotates pages clockwise.
     *
     * @property positions pages to rotate.
     * @property degrees a multiple of 90; negative values rotate counter-clockwise.
     */
    data class Rotate(val positions: List<Int>, val degrees: Int) : PageOp

    /** Removes pages. At least one page must remain. */
    data class Delete(val positions: List<Int>) : PageOp

    /**
     * Moves one page (drag and drop).
     *
     * @property from current position of the page.
     * @property to position it should have afterwards.
     */
    data class Move(val from: Int, val to: Int) : PageOp

    /** Inserts a copy of each page right after it. */
    data class Duplicate(val positions: List<Int>) : PageOp

    /**
     * Inserts blank pages.
     *
     * @property at position of the first new page (0 = before the first page, size = at the end).
     * @property size page size in points.
     * @property count how many blank pages.
     */
    data class InsertBlank(val at: Int, val size: PageSize, val count: Int = 1) : PageOp

    /**
     * Inserts pages from another PDF (Merge, Insert pages).
     *
     * @property at position of the first inserted page.
     * @property document the other PDF; must open without a password (decrypt to a temp copy first).
     * @property documentPageCount its page count, from `PdfRepository.inspect`.
     * @property pageIndices which of its pages, in order; empty means all.
     */
    data class InsertFrom(
        val at: Int,
        val document: PdfDocumentRef,
        val documentPageCount: Int,
        val pageIndices: List<Int> = emptyList()
    ) : PageOp

    /** Keeps only these pages, in this order (Extract pages, "odd/even" selections). */
    data class Keep(val positions: List<Int>) : PageOp

    /** Reverses the page order. */
    data object Reverse : PageOp
}

/** Where a page of the result comes from. */
sealed interface PageSource {

    /** Page [pageIndex] of the document being edited. */
    data class Original(val pageIndex: Int) : PageSource

    /** A new empty page of [size]. */
    data class Blank(val size: PageSize) : PageSource

    /** Page [pageIndex] of `PagePlan.imports[documentIndex]`. */
    data class Imported(val documentIndex: Int, val pageIndex: Int) : PageSource
}

/**
 * One page of the result.
 *
 * @property source where it comes from.
 * @property rotationDelta extra clockwise rotation on top of the page's own, normalised to
 *   0, 90, 180 or 270.
 */
data class PlannedPage(val source: PageSource, val rotationDelta: Int = 0)

/**
 * The complete result of a list of [PageOp]s: what the saved file will contain, page by page.
 *
 * @property originalPageCount page count of the edited document when planning started; the writer
 *   refuses a plan whose count no longer matches the file (it changed on disk meanwhile).
 * @property pages the result, in order; never empty.
 * @property imports other documents referenced by [PageSource.Imported], by index.
 */
data class PagePlan(
    val originalPageCount: Int,
    val pages: List<PlannedPage>,
    val imports: List<PdfDocumentRef> = emptyList()
) {
    /** True if saving would produce exactly the original document (nothing to do). */
    val isUnchanged: Boolean
        get() = imports.isEmpty() &&
            pages.size == originalPageCount &&
            pages.withIndex().all { (i, page) -> page.source == PageSource.Original(i) && page.rotationDelta == 0 }
}

/**
 * What the writer produced.
 *
 * @property output the new file (a `file://` ref inside the caller's temp job).
 * @property pageCount pages in the output.
 */
data class PageOpsResult(val output: PdfDocumentRef, val pageCount: Int)
