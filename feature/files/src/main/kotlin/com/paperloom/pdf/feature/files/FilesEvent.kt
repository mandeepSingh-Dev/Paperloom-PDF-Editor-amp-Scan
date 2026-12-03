/**
 * User actions and one-off effects of the Files tab (`feature:files`, P5.1).
 *
 * Events go from `FilesScreen` to `FilesViewModel.onEvent`; effects come back once through
 * `CollectEffects` (system screens, the picker, snackbars).
 */
package com.paperloom.pdf.feature.files

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.UiAction

/** Everything the user can do on the Files screen. */
sealed interface FilesEvent {
    /** Pull to refresh. */
    data object Refresh : FilesEvent

    /** The screen came back to the foreground (e.g. from the All files access settings page). */
    data object Resumed : FilesEvent

    /** A chip was tapped. */
    data class SelectFilter(val filter: LibraryFilter) : FilesEvent

    /** The list/grid button was tapped. */
    data object ToggleLayout : FilesEvent

    /** A file was tapped. */
    data class OpenFile(val ref: PdfDocumentRef) : FilesEvent

    /** "Allow access" on the access prompt. */
    data object AllowAllFilesAccess : FilesEvent

    /** "Choose files" on the access prompt. */
    data object ChooseFiles : FilesEvent

    /** The system picker returned these URIs (possibly none). */
    data class FilesChosen(val uris: List<String>) : FilesEvent

    /** "Browse all files" on a filter's empty state. */
    data object ShowAll : FilesEvent

    /** A button on the error view. */
    data class ErrorAction(val action: UiAction) : FilesEvent
}

/** One-off things the screen does for the ViewModel. */
sealed interface FilesEffect {
    /** Open the system All files access page (Android 11+) or ask for the storage permission (9–10). */
    data object RequestAllFilesAccess : FilesEffect

    /** Open the system picker for PDFs (multiple). */
    data object PickFiles : FilesEffect

    /** Show [message] in a snackbar. */
    data class ShowMessage(val message: UiText) : FilesEffect
}
