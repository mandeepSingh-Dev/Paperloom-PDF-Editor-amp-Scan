/**
 * State reducers for selecting and editing embedded PDF bookmarks.
 */
package com.paperloom.pdf.feature.tools.pages.documentedit

import com.paperloom.pdf.core.model.tool.OutlineDraftRow

/** Applies [event] to the in-memory outline editor. */
internal fun DocumentEditState.editBookmark(event: DocumentEditEvent): DocumentEditState {
    val index = rows.indexOfFirst { it.id == selectedId }
    return when (event) {
        is DocumentEditEvent.Select -> copy(selectedId = event.id)
        is DocumentEditEvent.Move -> copy(rows = rows.moveBranch(index, event.move))
        DocumentEditEvent.DeleteBookmark ->
            if (index >= 0) copy(rows = rows.removeRow(index), selectedId = rows.getOrNull(index - 1)?.id) else this

        is DocumentEditEvent.OpenBookmark -> {
            val row = rows.firstOrNull { it.id == event.id }
            val form = if (row == null) BookmarkForm()
            else BookmarkForm(row.id, row.title, row.page?.plus(1)?.toString().orEmpty())
            copy(bookmarkForm = form)
        }

        DocumentEditEvent.CloseBookmark -> copy(bookmarkForm = null)
        is DocumentEditEvent.BookmarkInput -> copy(
            bookmarkForm = bookmarkForm?.copy(
                name = event.name.take(MAX_TITLE),
                page = event.page.take(MAX_PAGE_DIGITS)
            )
        )

        DocumentEditEvent.SaveBookmark -> saveBookmark()
        else -> this
    }
}

/**
 * Returns whether the proposed bookmark [form] can be saved against [pages] pages.
 * An empty destination retains an existing heading or a nonlocal action.
 */
internal fun BookmarkForm.canSave(pages: Int): Boolean =
    name.isNotBlank() && (page.toIntOrNull()?.let { it in 1..pages } == true || (id != null && page.isBlank()))

/** Applies the form while preserving a destination unless the editor supplies a different page. */
private fun DocumentEditState.saveBookmark(): DocumentEditState {
    val form = bookmarkForm ?: return this
    if (!form.canSave(pages)) return this
    val old = rows.firstOrNull { it.id == form.id }
    val page = form.page.toIntOrNull()?.minus(1) ?: old?.page
    if (old != null) {
        val changed = old.copy(title = form.name.trim(), page = page)
        return copy(rows = rows.map { if (it.id == old.id) changed else it }, selectedId = old.id, bookmarkForm = null)
    }
    if (rows.size >= MAX_BOOKMARKS) return this
    val id = minOf(0, rows.minOfOrNull { it.id } ?: 0) - 1
    val row = OutlineDraftRow(id, form.name.trim(), depth = 0, page = page)
    return copy(rows = rows + row, selectedId = id, bookmarkForm = null)
}

private const val MAX_TITLE = 240
private const val MAX_PAGE_DIGITS = 10
