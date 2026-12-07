/**
 * Immutable configure state and actions for the three document edit tools.
 */
package com.paperloom.pdf.feature.tools.pages.documentedit

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.DetailField
import com.paperloom.pdf.core.model.tool.DocumentDetailsDraft
import com.paperloom.pdf.core.model.tool.DocumentEdits
import com.paperloom.pdf.core.model.tool.OutlineDraftRow
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

/** A bookmark form with optional existing row and one-based page entry. */
@Immutable
internal data class BookmarkForm(val id: Int? = null, val name: String = "", val page: String = "1") {
    /** Hides entered text. */
    override fun toString(): String = "BookmarkForm(<redacted>)"
}

/**
 * Current edit session loaded from one PDF.
 *
 * @property tool active editor.
 * @property ref the picked PDF.
 * @property file readable file and page count.
 * @property error catalogue load failure.
 * @property bands six header/footer slots.
 * @property activeBand last selected input for adding a token.
 * @property details read-only metadata snapshot.
 * @property fields the editable metadata draft.
 * @property clearConfirm show confirmation for removing document details.
 * @property originalRows original embedded outline.
 * @property rows in-memory proposed outline.
 * @property selectedId bookmark selected for row actions.
 * @property bookmarkForm the open Add or Edit bookmark form.
 */
@Immutable
internal data class DocumentEditState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: PagesToolFile? = null,
    val error: UiMessage? = null,
    val bands: List<String> = List(BAND_SLOTS) { "" },
    val activeBand: Int = 0,
    val details: DocumentDetailsDraft? = null,
    val fields: Map<DetailField, String> = emptyMap(),
    val clearConfirm: Boolean = false,
    val originalRows: List<OutlineDraftRow> = emptyList(),
    val rows: List<OutlineDraftRow> = emptyList(),
    val selectedId: Int? = null,
    val bookmarkForm: BookmarkForm? = null
) {
    /** Loaded page count. */
    val pages: Int get() = file?.pageCount ?: 0

    /** Sensitive draft to save, or null until an actual edit exists. */
    val edit: DocumentEdits?
        get() = when {
            file == null -> null
            tool.id == ToolId.HeaderFooter && bands.any(String::isNotBlank) ->
                DocumentEdits.Bands(bands.take(BAND_COLUMNS), bands.drop(BAND_COLUMNS), pages)

            tool.id == ToolId.Metadata -> fields.filter { (key, value) -> value != details?.fields?.get(key).orEmpty() }
                .takeIf { it.isNotEmpty() }?.let { DocumentEdits.Details(it) }

            tool.id == ToolId.Bookmarks && rows != originalRows -> DocumentEdits.Bookmarks(originalRows, rows, pages)
            else -> null
        }

    /** Keeps bands, document details and outline text out of diagnostics. */
    override fun toString(): String = "DocumentEditState(tool=${tool.id}, pages=$pages)"
}

/** Actions from the document editor. */
internal sealed interface DocumentEditEvent {
    /** Select slot [index] for token insertion. */
    data class Focus(val index: Int) : DocumentEditEvent

    /** Changes slot [index] to [text]. */
    data class Band(val index: Int, val text: String) : DocumentEditEvent {
        override fun toString(): String = "Band($index, <redacted>)"
    }

    /** Inserts [token] into the last focused field. */
    data class Token(val token: String) : DocumentEditEvent

    /** Edits metadata [key] to [text]. */
    data class Field(val key: DetailField, val text: String) : DocumentEditEvent {
        override fun toString(): String = "Field($key, <redacted>)"
    }

    /** Opens or dismisses the metadata removal confirmation. */
    data class ConfirmClear(val show: Boolean) : DocumentEditEvent

    /** Produces a copy with document-level details removed. */
    data object Clear : DocumentEditEvent

    /** Selects the row with [id]. */
    data class Select(val id: Int) : DocumentEditEvent

    /** Runs [move] on the selected branch. */
    data class Move(val move: OutlineMove) : DocumentEditEvent

    /** Opens Add, or edits an existing row when [id] is present. */
    data class OpenBookmark(val id: Int? = null) : DocumentEditEvent

    /** Dismisses the bookmark form. */
    data object CloseBookmark : DocumentEditEvent

    /** Updates the bookmark form to [name] and [page]. */
    data class BookmarkInput(val name: String, val page: String) : DocumentEditEvent {
        override fun toString(): String = "BookmarkInput(<redacted>)"
    }

    /** Commits the open form to the outline draft. */
    data object SaveBookmark : DocumentEditEvent

    /** Removes the selected bookmark and promotes any children. */
    data object DeleteBookmark : DocumentEditEvent

    /** Handles the catalogue error [action]. */
    data class Error(val action: UiAction) : DocumentEditEvent

    /** Saves the current edit through Processing. */
    data object Save : DocumentEditEvent
}

/** Navigation effects for document edits. */
internal sealed interface DocumentEditEffect {
    /** Return to the picker. */
    data object Back : DocumentEditEffect

    /** Start Processing with [options]. */
    data class Run(val options: ToolOptions.DocumentEdit) : DocumentEditEffect
}

/** Number of slots in either band. */
internal const val BAND_COLUMNS = 3

/** Maximum editable outline rows, matching the PDF writer. */
internal const val MAX_BOOKMARKS = 4096

private const val BAND_SLOTS = BAND_COLUMNS * 2
