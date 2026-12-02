/**
 * Folds [PageOp]s into a [PagePlan] (`core:domain`, P4.6).
 *
 * Pure Kotlin and fast (no file access), so screens can re-plan on every change: undo = re-plan
 * the op list without its last op. Validation happens here, before any heavy work, so the writer
 * only ever sees valid plans.
 */
package com.paperloom.pdf.core.domain.pages

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pages.PageOp
import com.paperloom.pdf.core.model.pages.PagePlan
import com.paperloom.pdf.core.model.pages.PageSource
import com.paperloom.pdf.core.model.pages.PlannedPage

/** Page planning. All functions are pure. */
object PagePlanner {

    private const val QUARTER_TURN = 90
    private const val FULL_TURN = 360

    /** The identity plan for a document with [pageCount] pages. */
    fun initial(pageCount: Int): PagePlan =
        PagePlan(pageCount, List(pageCount) { PlannedPage(PageSource.Original(it)) })

    /**
     * Applies [ops] in order to the identity plan.
     *
     * @return the plan, or the first op's error (see [apply]).
     */
    fun plan(pageCount: Int, ops: List<PageOp>): AppResult<PagePlan> =
        ops.fold<PageOp, AppResult<PagePlan>>(AppResult.Success(initial(pageCount))) { acc, op ->
            when (acc) {
                is AppResult.Success -> apply(acc.value, op)
                is AppResult.Failure -> acc
            }
        }

    /**
     * Applies one op.
     *
     * @return the new plan, or E43 `InvalidRange` (a position/page index out of range, a rotation
     *   that isn't a multiple of 90, a blank-page count below 1, or an op that would leave no pages).
     *   `maxPage` in the error is the current page count (positions shown to users are 1-based).
     */
    fun apply(plan: PagePlan, op: PageOp): AppResult<PagePlan> {
        val pages = plan.pages
        val invalid = AppResult.Failure(AppError.InvalidRange(maxPage = pages.size))
        if (!isValid(op, pages.size)) return invalid
        val result = when (op) {
            is PageOp.Rotate -> plan.copy(pages = rotate(pages, op))

            is PageOp.Delete -> op.positions.toSet().let { drop ->
                plan.copy(
                    pages = pages.filterIndexed { i, _ ->
                        i !in
                            drop
                    }
                )
            }

            is PageOp.Move -> plan.copy(pages = pages.toMutableList().apply { add(op.to, removeAt(op.from)) })

            is PageOp.Duplicate -> plan.copy(pages = duplicate(pages, op.positions.toSet()))

            is PageOp.InsertBlank -> plan.copy(
                pages = pages.toMutableList().apply {
                    addAll(op.at, List(op.count) { PlannedPage(PageSource.Blank(op.size)) })
                }
            )

            is PageOp.InsertFrom -> insertFrom(plan, op)

            is PageOp.Keep -> plan.copy(pages = op.positions.map { pages[it] })

            PageOp.Reverse -> plan.copy(pages = pages.asReversed().toList())
        }
        return if (result.pages.isEmpty()) invalid else AppResult.Success(result)
    }

    /** Range checks for every op against the current page count [size]. */
    private fun isValid(op: PageOp, size: Int): Boolean {
        fun inRange(position: Int) = position in 0 until size
        return when (op) {
            is PageOp.Rotate -> op.positions.all(::inRange) && op.degrees % QUARTER_TURN == 0
            is PageOp.Delete -> op.positions.all(::inRange)
            is PageOp.Move -> inRange(op.from) && inRange(op.to)
            is PageOp.Duplicate -> op.positions.all(::inRange)
            is PageOp.InsertBlank -> op.at in 0..size && op.count >= 1
            is PageOp.InsertFrom -> isValidInsert(op, size)
            is PageOp.Keep -> op.positions.isNotEmpty() && op.positions.all(::inRange)
            PageOp.Reverse -> true
        }
    }

    private fun isValidInsert(op: PageOp.InsertFrom, size: Int): Boolean =
        op.at in 0..size && op.documentPageCount >= 1 && op.pageIndices.all { it in 0 until op.documentPageCount }

    private fun rotate(pages: List<PlannedPage>, op: PageOp.Rotate): List<PlannedPage> {
        val targets = op.positions.toSet()
        return pages.mapIndexed { i, page ->
            if (i in targets) page.copy(rotationDelta = normalize(page.rotationDelta + op.degrees)) else page
        }
    }

    private fun duplicate(pages: List<PlannedPage>, targets: Set<Int>): List<PlannedPage> =
        pages.flatMapIndexed { i, page -> if (i in targets) listOf(page, page) else listOf(page) }

    /** Registers the other document once (same ref → same import index) and inserts its pages. */
    private fun insertFrom(plan: PagePlan, op: PageOp.InsertFrom): PagePlan {
        val existing = plan.imports.indexOf(op.document)
        val imports = if (existing >= 0) plan.imports else plan.imports + op.document
        val documentIndex = if (existing >= 0) existing else imports.lastIndex
        val indices = op.pageIndices.ifEmpty { List(op.documentPageCount) { it } }
        val inserted = indices.map { PlannedPage(PageSource.Imported(documentIndex, it)) }
        return plan.copy(pages = plan.pages.toMutableList().apply { addAll(op.at, inserted) }, imports = imports)
    }

    /** Maps any multiple of 90 (including negatives) to 0, 90, 180 or 270. */
    private fun normalize(degrees: Int): Int = ((degrees % FULL_TURN) + FULL_TURN) % FULL_TURN
}
