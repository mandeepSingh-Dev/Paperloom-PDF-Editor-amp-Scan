/**
 * Screen state of the Files tab (`feature:files`, P5.1; actions sheet P5.2; rename/delete P5.3).
 *
 * Built only by `FilesViewModel`; `FilesScreen` renders it as is. Texts are [UiText] so the
 * ViewModel stays free of `Context`.
 */
package com.paperloom.pdf.feature.files

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.file.FileAccessMode
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.settings.LibraryLayout
import com.paperloom.pdf.core.ui.error.UiMessage

/**
 * Everything the Files screen shows.
 *
 * @property isLoading first load with nothing to show yet → skeleton rows.
 * @property isRefreshing pull-to-refresh in progress → indicator over the list.
 * @property filter selected chip.
 * @property layout list or grid (saved in settings).
 * @property accessMode ADR-002 strategy; [FileAccessMode.SCOPED] shows the access prompt.
 * @property items files matching [filter], newest first.
 * @property summary "148 PDFs · 1.2 GB" for [items]; null while there are none.
 * @property error full-screen error when the listing failed and nothing is cached.
 * @property actions file whose actions sheet is open (P5.2), or null.
 * @property rename the open rename dialog (P5.3), or null.
 * @property deleteConfirm file the delete confirmation asks about (P5.3), or null.
 */
data class FilesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val filter: LibraryFilter = LibraryFilter.All,
    val layout: LibraryLayout = LibraryLayout.LIST,
    val accessMode: FileAccessMode = FileAccessMode.ALL_FILES,
    val items: List<FileItem> = emptyList(),
    val summary: UiText? = null,
    val error: UiMessage? = null,
    val actions: FileItem? = null,
    val rename: RenameState? = null,
    val deleteConfirm: FileItem? = null,
    val library: LibraryState = LibraryState()
) {
    /** Which empty state to show, or null when there is something (or loading/error) to show. */
    val empty: FilesEmpty?
        get() = when {
            isLoading || error != null || items.isNotEmpty() || library.folders.isNotEmpty() -> null
            filter != LibraryFilter.All -> FilesEmpty.NoMatches
            accessMode == FileAccessMode.SCOPED -> FilesEmpty.NeedsAccess
            else -> FilesEmpty.NoFiles
        }

    /** True when the slim "only files you picked" banner should sit above a non-empty list. */
    val showAccessBanner: Boolean get() = accessMode == FileAccessMode.SCOPED && items.isNotEmpty()
}

/**
 * One file row / card.
 *
 * @property ref the document (list key, and what row taps act on).
 * @property name display name (the user's own text, shown as is).
 * @property details "2.4 MB · Today".
 * @property thumbnail image model for `PdfThumbnail`.
 * @property isFavourite in the favourites table (actions sheet star, P5.2).
 */
data class FileItem(
    val ref: PdfDocumentRef,
    val name: String,
    val details: UiText,
    val thumbnail: PdfThumbnailRequest,
    val isFavourite: Boolean = false
) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "FileItem(<redacted>)"
}

/**
 * The rename dialog (P5.3, canvas `RenameDialog`).
 *
 * @property ref the file being renamed.
 * @property text the new name as typed, without `.pdf`.
 * @property error E06 / E07 body under the field, or null.
 * @property shakeTrigger bumped on every rejected name, to shake the field.
 * @property isSaving the rename is running; the dialog is disabled.
 */
data class RenameState(
    val ref: PdfDocumentRef,
    val text: String,
    val error: UiText? = null,
    val shakeTrigger: Int = 0,
    val isSaving: Boolean = false
) {
    /** Hides the typed name (ADR-007). */
    override fun toString(): String = "RenameState(<redacted>, isSaving=$isSaving)"
}

/** The empty states of the Files tab. */
enum class FilesEmpty {
    /** All files access granted, but the phone has no PDFs. */
    NoFiles,

    /** Scoped mode with nothing picked yet: offer All files access or the picker. */
    NeedsAccess,

    /** A chip other than All has no matches (canvas `EmptyState`). */
    NoMatches
}
