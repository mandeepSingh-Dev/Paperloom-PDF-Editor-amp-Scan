/**
 * User actions and one-off effects of the Files tab (`feature:files`, P5.1–P5.3).
 *
 * Events go from `FilesScreen` to `FilesViewModel.onEvent`; effects come back once through
 * `CollectEffects` (system screens, the picker, snackbars, share/print, system confirmations).
 * Actions-sheet and rename/delete events are grouped in [FileSheetEvent] and [FileChangeEvent]
 * so the ViewModel can dispatch them in small functions.
 */
package com.paperloom.pdf.feature.files

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.UiAction
import java.io.OutputStream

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

/** Actions sheet (P5.2). */
sealed interface FileSheetEvent : FilesEvent {
    /** A file's ⋮ button was tapped. */
    data class OpenActions(val ref: PdfDocumentRef) : FileSheetEvent

    /** The sheet was swiped away, its scrim tapped or back pressed. */
    data object DismissActions : FileSheetEvent

    /** A tile or row in the sheet was tapped. */
    data class ActionSelected(val action: FileAction) : FileSheetEvent
}

/** Rename and delete (P5.3). */
sealed interface FileChangeEvent : FilesEvent {
    /** The rename field changed. */
    data class RenameTextChanged(val text: String) : FileChangeEvent {
        /** Hides the typed name (ADR-007). */
        override fun toString(): String = "RenameTextChanged(<redacted>)"
    }

    /** "Rename" in the dialog or the keyboard's Done key. */
    data object ConfirmRename : FileChangeEvent

    /** The rename dialog was cancelled. */
    data object DismissRename : FileChangeEvent

    /** "Delete" in the confirmation. */
    data object ConfirmDelete : FileChangeEvent

    /** The delete confirmation was cancelled. */
    data object DismissDelete : FileChangeEvent

    /** "Undo" on the snackbar after a delete. */
    data class UndoDelete(val ref: PdfDocumentRef) : FileChangeEvent

    /** The system confirmation (scoped storage, §9.2) came back. */
    data class ConsentResult(val granted: Boolean) : FileChangeEvent
}

/** One-off things the screen does for the ViewModel. */
sealed interface FilesEffect {
    /** Open the system All files access page (Android 11+) or ask for the storage permission (9–10). */
    data object RequestAllFilesAccess : FilesEffect

    /** Open the system picker for PDFs (multiple). */
    data object PickFiles : FilesEffect

    /** Show [message] in a snackbar. */
    data class ShowMessage(val message: UiText) : FilesEffect

    /**
     * Open [ref] in the viewer (P6.1), or in Annotate when [annotate] is true (P11.3, the actions
     * sheet's Annotate row).
     */
    data class OpenViewer(val ref: PdfDocumentRef, val annotate: Boolean = false) : FilesEffect

    /** Open [ref] in Fill & Sign to place a signature (P12.2, the actions sheet's "Fill & sign" row). */
    data class OpenFillSign(val ref: PdfDocumentRef) : FilesEffect

    /** Opens the authenticated Vault import flow. */
    data class OpenVault(val ref: PdfDocumentRef) : FilesEffect {
        override fun toString(): String = "OpenVault(<redacted>)"
    }

    /** Open the system share sheet for [uri] (a PDF other apps may read). */
    data class Share(val uri: String) : FilesEffect

    /**
     * Start a print job named [jobName]; [write] streams the PDF into the print spooler's
     * destination (runs on IO inside the repository).
     */
    data class Print(val jobName: String, val write: suspend (OutputStream) -> AppResult<Unit>) : FilesEffect {
        /** Hides the file name (ADR-007). */
        override fun toString(): String = "Print(<redacted>)"
    }

    /** Show the "File deleted · Undo" snackbar for [ref] until [HideUndo] or Undo. */
    data class ShowUndo(val ref: PdfDocumentRef, val message: UiText) : FilesEffect

    /** The undo window for [ref] is over: hide its snackbar if it's still showing. */
    data class HideUndo(val ref: PdfDocumentRef) : FilesEffect

    /** Launch a system confirmation; [request] is an `IntentSender` (see `SystemConsent`). */
    data class RequestConsent(val request: Any) : FilesEffect
}
