/**
 * The Page organizer's in-memory model (`feature:tools-pages`, P8.2, session 8C).
 *
 * The screen keeps the user's actions as a list of [PageOp]s (the P4.6 design: undo = replay the
 * list without its last op, redo = put it back). [OrganizeEngine.replay] folds that list into the
 * pages the grid shows. The page math itself (rotation normalising, validation) is `core:domain`
 * `PagePlanner`; this engine only adds a stable [OrganizePage.key] per page, because the lazy
 * grid and drag-to-reorder need to follow a page while it moves, and duplicates share their
 * source. Keys are handed out deterministically during the replay, so the same op list always
 * gives the same keys (undo / redo don't make the grid rebuild every tile).
 *
 * Pure Kotlin and fast (no file access): replaying 100 ops on a 1,000-page file is a few
 * hundred thousand list operations, fine on the main thread for a tap.
 */
package com.paperloom.pdf.feature.tools.pages.organize

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.pages.PagePlanner
import com.paperloom.pdf.core.model.pages.PageOp
import com.paperloom.pdf.core.model.pages.PagePlan
import com.paperloom.pdf.core.model.pages.PageSource
import com.paperloom.pdf.core.model.pages.PlannedPage

/**
 * One tile of the organizer grid.
 *
 * @property key stable identity for the grid and the selection (original pages keep their index
 *   as key; copies get new keys).
 * @property planned where the page comes from and its extra rotation.
 */
data class OrganizePage(val key: Long, val planned: PlannedPage) {
    /** Zero-based page of the original file this tile shows (the organizer only has originals). */
    val originalIndex: Int get() = (planned.source as? PageSource.Original)?.pageIndex ?: 0

    /** Extra clockwise rotation: 0, 90, 180 or 270. */
    val rotation: Int get() = planned.rotationDelta
}

/** Folds organizer ops into grid pages. All functions are pure. */
object OrganizeEngine {

    /** The untouched file: every page once, in order, keyed by its index. */
    fun initial(pageCount: Int): List<OrganizePage> =
        List(pageCount) { OrganizePage(it.toLong(), PlannedPage(PageSource.Original(it))) }

    /**
     * Applies [ops] in order to the untouched file of [pageCount] pages.
     *
     * @return the pages, or null if an op is invalid (out of range, would leave no pages) or of a
     *   kind the organizer doesn't make (blank / imported pages).
     */
    fun replay(pageCount: Int, ops: List<PageOp>): List<OrganizePage>? {
        var pages = initial(pageCount)
        // Next key for a copy; starts after the original keys so it never collides with them.
        var nextKey = pageCount.toLong()
        for (op in ops) {
            val planned = PagePlan(pageCount, pages.map { it.planned })
            val result = when (val applied = PagePlanner.apply(planned, op)) {
                is AppResult.Success -> applied.value
                is AppResult.Failure -> return null
            }
            val keys = keysAfter(pages.map { it.key }, op) { nextKey++ } ?: return null
            pages = keys.zip(result.pages) { key, page -> OrganizePage(key, page) }
        }
        return pages
    }

    /** The plan [pages] stand for, as the writer and the "unchanged" check need it. */
    fun planOf(pageCount: Int, pages: List<OrganizePage>): PagePlan = PagePlan(pageCount, pages.map { it.planned })

    /**
     * Moves the keys exactly as `PagePlanner` moves the pages for [op].
     *
     * @param newKey hands out a fresh key for each copy (duplicates, a page kept twice).
     * @return the keys in the new order, or null for ops the organizer doesn't support.
     */
    private fun keysAfter(keys: List<Long>, op: PageOp, newKey: () -> Long): List<Long>? = when (op) {
        is PageOp.Rotate -> keys

        is PageOp.Delete -> op.positions.toSet().let { drop -> keys.filterIndexed { i, _ -> i !in drop } }

        is PageOp.Move -> keys.toMutableList().apply { add(op.to, removeAt(op.from)) }

        is PageOp.Duplicate -> op.positions.toSet().let { targets ->
            keys.flatMapIndexed { i, key -> if (i in targets) listOf(key, newKey()) else listOf(key) }
        }

        // A position listed twice must not give two tiles the same key (the grid would crash).
        is PageOp.Keep -> HashSet<Long>().let { seen ->
            op.positions.map { keys[it].takeIf(seen::add) ?: newKey() }
        }

        PageOp.Reverse -> keys.asReversed().toList()

        is PageOp.InsertBlank, is PageOp.InsertFrom -> null
    }
}
