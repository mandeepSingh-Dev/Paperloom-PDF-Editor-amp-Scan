/**
 * What the file picker screen sends to its ViewModel, and the one-off effects it gets back
 * (`feature:tools`, P7.3).
 */
package com.paperloom.pdf.feature.tools.picker

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.UiAction

/** User actions on the picker. */
sealed interface FilePickerEvent {
    /** A tab of the segmented control was chosen. */
    data class TabSelected(val tab: PickerTab) : FilePickerEvent

    /** A file row was tapped: opens the tool (single select) or toggles it (multi select). */
    data class RowTapped(val ref: PdfDocumentRef) : FilePickerEvent

    /** A Browse folder was tapped. */
    data class FolderOpened(val folder: PickerFolder) : FilePickerEvent

    /** Back from an open Browse folder to the folder list. */
    data object FolderClosed : FilePickerEvent

    /** "Phone storage & other apps" row: open the system picker. */
    data object BrowseStorage : FilePickerEvent

    /** The system picker returned these `content://` URIs (empty when cancelled). */
    data class StorageFilesPicked(val uris: List<String>) : FilePickerEvent

    /** "Next · N selected". */
    data object Next : FilePickerEvent

    /** A button of the list error view (Retry etc.). */
    data class ErrorAction(val action: UiAction) : FilePickerEvent
}

/** One-off effects for the picker screen. */
sealed interface FilePickerEffect {
    /** Files are chosen; leave the picker for the tool's next step. */
    data class FilesPicked(val tool: ToolId, val files: List<PdfDocumentRef>) : FilePickerEffect

    /** Open the system document picker (`ACTION_OPEN_DOCUMENT`, PDFs only). */
    data class LaunchStoragePicker(val multiple: Boolean) : FilePickerEffect

    /** Show a snackbar. */
    data class ShowMessage(val message: UiText) : FilePickerEffect
}
