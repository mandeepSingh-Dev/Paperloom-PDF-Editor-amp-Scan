/**
 * Screen state of the file picker (`feature:tools`, P7.3; canvas `FilePicker`).
 *
 * Built only by `FilePickerViewModel`; `FilePickerScreen` renders it as is (no logic in
 * composables). Rows arrive ready to draw: order badge number, disabled reason and details line
 * are already worked out.
 */
package com.paperloom.pdf.feature.tools.picker

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.FileRejection
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.ui.error.UiMessage

/** The picker's three tabs (canvas segmented control), in display order. */
enum class PickerTab { Recent, AllPdfs, Browse }

/** What the list area shows. */
enum class PickerBody { Loading, Error, Empty, Files, Folders }

/**
 * Everything the picker shows.
 *
 * @property tool the tool being started; its rules drive selection and disabled rows.
 * @property tab the selected tab.
 * @property rows file rows of the current tab (Recent, All PDFs, or the open Browse folder).
 * @property folders Browse tab folders (when no folder is open).
 * @property pickedRows files added from the system picker this time (Browse tab, above folders).
 * @property openFolder the Browse folder being shown, or null for the folder list.
 * @property isLoading the phone's PDFs are still being listed.
 * @property error why listing failed (shown only when the tab has nothing else to show).
 * @property selection picked files in pick order (multi select: order = badge number).
 */
data class FilePickerUiState(
    val tool: Tool,
    val tab: PickerTab = PickerTab.Recent,
    val rows: List<PickerRow> = emptyList(),
    val folders: List<PickerFolder> = emptyList(),
    val pickedRows: List<PickerRow> = emptyList(),
    val openFolder: PickerFolder? = null,
    val isLoading: Boolean = true,
    val error: UiMessage? = null,
    val selection: List<PdfDocumentRef> = emptyList()
) {
    /** Number of picked files (the CTA's "3 selected"). */
    val selectedCount: Int get() = selection.size

    /** True when "Next" may be pressed. */
    val canContinue: Boolean get() = selection.size >= tool.minFiles.coerceAtLeast(1)

    /** Files still needed before "Next" works (for "Select at least 2 files"); 0 when ready. */
    val missingCount: Int get() = (tool.minFiles.coerceAtLeast(1) - selection.size).coerceAtLeast(0)

    /** True on the Browse tab while no folder is open (storage row + folder list). */
    val isFolderList: Boolean get() = tab == PickerTab.Browse && openFolder == null

    /**
     * Which body to draw for the current tab. Recents come from Room and never fail, so the error
     * view only replaces listings (All PDFs, an open folder); the folder list stays usable even
     * when listing failed, because its "Phone storage" row still works.
     */
    val body: PickerBody
        get() = when {
            isFolderList && isLoading -> PickerBody.Loading
            isFolderList -> PickerBody.Folders
            rows.isNotEmpty() -> PickerBody.Files
            isLoading -> PickerBody.Loading
            error != null && tab != PickerTab.Recent -> PickerBody.Error
            else -> PickerBody.Empty
        }
}

/**
 * One file row. User data: never logged (ADR-007).
 *
 * @property ref the file.
 * @property name file name as shown.
 * @property details "2.4 MB · Today".
 * @property thumbnail first-page thumbnail request for Coil.
 * @property order 1-based pick order in multi select (badge), or null when not picked.
 * @property selected true when picked (single or multi select).
 * @property rejection why the tool can't use it (row greyed, reason shown), or null.
 */
data class PickerRow(
    val ref: PdfDocumentRef,
    val name: String,
    val details: UiText,
    val thumbnail: PdfThumbnailRequest,
    val order: Int? = null,
    val selected: Boolean = false,
    val rejection: FileRejection? = null
) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "PickerRow(<redacted>, order=$order, rejection=$rejection)"
}

/**
 * A folder on the Browse tab.
 *
 * @property path folder relative to shared storage (`FileEntry.folder`), e.g. `Download/`.
 * @property name last part of the path, as shown ("Download", "WhatsApp Documents").
 * @property count PDFs inside.
 */
data class PickerFolder(val path: String, val name: String, val count: Int) {
    /** Hides the path (ADR-007). */
    override fun toString(): String = "PickerFolder(<redacted>, count=$count)"
}
