/**
 * Events for Files selection, browsing and metadata (feature:files, P15.8).
 */
package com.paperloom.pdf.feature.files

import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Additional Files interactions. */
sealed interface LibraryEvent : FilesEvent {
    data object StartSelection : LibraryEvent
    data object LeaveSelection : LibraryEvent
    data object SelectAll : LibraryEvent
    data class Toggle(val ref: PdfDocumentRef) : LibraryEvent
    data object OpenSort : LibraryEvent
    data class Draft(val options: LibraryOptions) : LibraryEvent
    data object ApplySort : LibraryEvent
    class Folder(val path: String?) : LibraryEvent
    data object Parent : LibraryEvent
    data class Panel(val panel: BulkPanel) : LibraryEvent
    data object Dismiss : LibraryEvent
    data object Share : LibraryEvent
    data object Merge : LibraryEvent
    data object PickDestination : LibraryEvent
    data class Destination(val folder: MoveDestination) : LibraryEvent
    data object ConfirmMove : LibraryEvent
    data object ConfirmDelete : LibraryEvent
    data object AddFavorites : LibraryEvent
    data object EditInfo : LibraryEvent
}

/** Android or app navigation actions for the library. */
sealed interface LibraryEffect : FilesEffect {
    data object PickDestination : LibraryEffect
    data class OpenMerge(val documents: List<PdfDocumentRef>) : LibraryEffect
    class ShareMany(val uris: List<String>) : LibraryEffect
}
