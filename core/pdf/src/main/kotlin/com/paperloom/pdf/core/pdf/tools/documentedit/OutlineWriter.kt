/**
 * Writes the edited PDF outline while reusing unmodified destination and action dictionaries.
 */
package com.paperloom.pdf.core.pdf.tools.documentedit

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.tool.DocumentEdits
import com.paperloom.pdf.core.model.tool.OutlineDraftRow
import com.paperloom.pdf.core.pdf.outline.outlineNodes
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDDocumentOutline
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode

/**
 * Applies [edit] to this scratch document.
 *
 * @return success or E41 if the source outline changed or the proposed order is invalid.
 */
internal suspend fun PDDocument.writeBookmarks(edit: DocumentEdits.Bookmarks): AppResult<Unit> {
    val nodes = outlineNodes(strict = true)
    if (nodes == null || nodes.map { it.row } != edit.original || numberOfPages != edit.pageCount ||
        !edit.edited.validRows(edit.original, numberOfPages)
    ) return AppResult.Failure(AppError.ToolFailed())
    val root = PDDocumentOutline()
    val parents = mutableListOf<PDOutlineNode>(root)
    val rebuilt = mutableListOf<Pair<PDOutlineItem, Boolean>>()
    edit.edited.forEach { row ->
        val original = nodes.getOrNull(row.id)
        val item = original?.item ?: PDOutlineItem()
        val wasOpen = original?.item?.isNodeOpen ?: true
        TREE_ENTRIES.forEach { item.cosObject.removeItem(it) }
        if (row.title != original?.row?.title) item.title = row.title
        if (row.page != original?.row?.page) {
            item.setAction(null)
            item.cosObject.removeItem(COSName.DEST)
            row.page?.let { item.setDestination(getPage(it)) }
        }
        while (parents.size > row.depth + 1) parents.removeAt(parents.lastIndex)
        parents.last().addLast(item)
        parents += item
        rebuilt += item to wasOpen
    }
    rebuilt.asReversed().forEach { (item, open) ->
        if (open && item.hasChildren()) item.openNode()
    }
    if (root.hasChildren()) root.openNode()
    documentCatalog.documentOutline = root.takeIf { it.hasChildren() }
    return AppResult.Success(Unit)
}

/** Rejects duplicate source identities, impossible nesting and invalid new destinations. */
private fun List<OutlineDraftRow>.validRows(original: List<OutlineDraftRow>, pageCount: Int): Boolean {
    if (size > MAX_OUTLINE_ROWS || map { it.id }.toSet().size != size) return false
    var lastDepth = -1
    return all { row ->
        val old = original.getOrNull(row.id)
        val valid = row.depth in 0..minOf(lastDepth + 1, MAX_DEPTH) &&
            (row.id < 0 || old != null) &&
            (row.title.isNotBlank() || row.title == old?.title) &&
            (row.page?.let { it in 0 until pageCount } ?: (old != null))
        lastDepth = row.depth
        valid
    }
}

/** Structural links are re-created, while all other node data stays intact. */
private val TREE_ENTRIES = listOf(
    COSName.PARENT, COSName.PREV, COSName.NEXT, COSName.FIRST, COSName.LAST, COSName.COUNT
)
private const val MAX_OUTLINE_ROWS = 4096
private const val MAX_DEPTH = 64
