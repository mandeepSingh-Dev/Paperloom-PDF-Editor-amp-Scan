/**
 * Files selection, browsing, filter and details state (feature:files, P15.8).
 */
package com.paperloom.pdf.feature.files

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Supported library sort keys. */
enum class LibrarySort { LastOpened, Modified, Name, Size, Pages }

/**
 * A library sort and filter configuration.
 * @property sort selected comparison key.
 * @property reversed flips the default order for the key.
 * @property showProtected includes password-protected documents.
 * @property showHidden includes entries under dot-prefixed paths when exposed by Android.
 */
@Immutable
data class LibraryOptions(
    val sort: LibrarySort = LibrarySort.Modified,
    val reversed: Boolean = false,
    val showProtected: Boolean = true,
    val showHidden: Boolean = false
)

/** A browsable subfolder with an app-visible PDF count. */
data class LibraryFolder(val path: String, val count: Int) {
    /** Hides the directory name. */
    override fun toString(): String = "LibraryFolder(<redacted>, count=$count)"
}

/** More, Move, and Delete overlays for a multiple-file selection. */
enum class BulkPanel { More, Move, Delete }

/** Details for one [entry] with its available [pdf] metadata and [locked] state. */
data class LibraryInfo(val entry: FileEntry, val pdf: PdfDocumentInfo?, val locked: Boolean)

/**
 * UI state for library actions and browsing.
 * @property selecting whether list rows change selection instead of opening PDFs.
 * @property selected document references in selection order.
 * @property options active sort and filter choices.
 * @property draft pending choices in the Sort & filter sheet.
 * @property scanning whether metadata is loading for the active filter or sort.
 * @property folder the current relative folder, or null for the library root.
 * @property folders immediate child folders visible in the library.
 * @property panel the active bulk sheet.
 * @property destination chosen target URI and label for Move.
 * @property busy whether a batch mutation is running.
 * @property info details of the open file information sheet.
 */
@Immutable
data class LibraryState(
    val selecting: Boolean = false,
    val selected: Set<PdfDocumentRef> = emptySet(),
    val options: LibraryOptions = LibraryOptions(),
    val draft: LibraryOptions? = null,
    val scanning: Boolean = false,
    val folder: String? = null,
    val folders: List<LibraryFolder> = emptyList(),
    val panel: BulkPanel? = null,
    val destination: MoveDestination? = null,
    val busy: Boolean = false,
    val info: LibraryInfo? = null
) {
    /** Redacts the open folder and selected destination. */
    override fun toString(): String = "LibraryState(selecting=$selecting, count=${selected.size})"
}

/** Directory granted by Android's picker. Only [label] is shown in the app sheet. */
class MoveDestination(val uri: String, val label: String)
