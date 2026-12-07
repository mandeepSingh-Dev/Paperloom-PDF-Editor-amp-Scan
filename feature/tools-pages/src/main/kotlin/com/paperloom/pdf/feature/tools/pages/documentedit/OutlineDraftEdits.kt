/**
 * Pure flat-tree edits for the Bookmarks editor. Moves operate on subtrees.
 */
package com.paperloom.pdf.feature.tools.pages.documentedit

import com.paperloom.pdf.core.model.tool.OutlineDraftRow

/** Repositioning actions available for a selected node. */
internal enum class OutlineMove { Up, Down, Indent, Outdent }

/** Maximum editable depth matching the complete-tree PDF reader. */
private const val MAX_DEPTH = 64

/**
 * Returns a revised list for [move] at [index], or this list when the move is unavailable.
 */
internal fun List<OutlineDraftRow>.moveBranch(index: Int, move: OutlineMove): List<OutlineDraftRow> {
    val node = getOrNull(index) ?: return this
    val plan = planMove(index, node.depth, move) ?: return this
    val end = branchEnd(index)
    val branch = subList(index, end).map { it.copy(depth = it.depth + plan.depthShift) }
    return toMutableList().apply {
        subList(index, end).clear()
        addAll(if (plan.target > index) plan.target - branch.size else plan.target, branch)
    }
}

/** Whether [move] can be made at the selected flat [index]. */
internal fun List<OutlineDraftRow>.canMove(index: Int, move: OutlineMove): Boolean =
    getOrNull(index)?.let { planMove(index, it.depth, move) != null } == true

/** Removes [index] while promoting its descendants, so a delete never hides other bookmarks. */
internal fun List<OutlineDraftRow>.removeRow(index: Int): List<OutlineDraftRow> {
    val end = branchEnd(index)
    return take(index) + subList(index + 1, end).map { it.copy(depth = it.depth - 1) } + drop(end)
}

/** Insertion index before removing the branch and its change in nesting. */
private data class BranchMove(val target: Int, val depthShift: Int = 0)

/** Computes the target respecting sibling and parent boundaries. */
private fun List<OutlineDraftRow>.planMove(index: Int, depth: Int, move: OutlineMove): BranchMove? {
    val end = branchEnd(index)
    val prior = (index - 1 downTo 0).firstOrNull { this[it].depth <= depth }
    return when (move) {
        OutlineMove.Up -> prior?.takeIf { this[it].depth == depth }?.let { BranchMove(it) }
        OutlineMove.Down -> end.takeIf { getOrNull(it)?.depth == depth }?.let { BranchMove(branchEnd(it)) }
        OutlineMove.Indent -> prior?.takeIf {
            this[it].depth == depth && subList(index, end).none { row -> row.depth >= MAX_DEPTH }
        }?.let { BranchMove(index, 1) }

        OutlineMove.Outdent -> prior?.let { siblingOrParent ->
            val parent = (siblingOrParent downTo 0).firstOrNull { this[it].depth < depth }
            parent?.let { BranchMove(branchEnd(it), -1) }
        }
    }
}

/** Exclusive end of the subtree rooted at [index]. */
private fun List<OutlineDraftRow>.branchEnd(index: Int): Int {
    val depth = this[index].depth
    return (index + 1 until size).firstOrNull { this[it].depth <= depth } ?: size
}
