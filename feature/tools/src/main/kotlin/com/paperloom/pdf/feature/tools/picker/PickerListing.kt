/**
 * Pure list logic of the file picker (`feature:tools`, P7.3): turning recents and library entries
 * into ready-to-draw rows, grouping Browse folders and toggling the multi-select order.
 *
 * Kept out of `FilePickerViewModel` so the ViewModel only sequences work, and so this logic has
 * no Android or coroutine dependencies.
 */
package com.paperloom.pdf.feature.tools.picker

import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.library.RecentFile
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.FileState
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.ui.text.FileDetailsText

/**
 * A file the picker can list, from recents or the library.
 *
 * @property dateMillis last opened (recents) or last modified (library); drives the details line.
 * @property folder shared-storage folder for the Browse tab, or null (recents, system-picked).
 */
internal data class PickerFile(
    val ref: PdfDocumentRef,
    val name: String,
    val sizeBytes: Long,
    val dateMillis: Long,
    val folder: String?
) {
    /** Hides the name and folder (ADR-007). */
    override fun toString(): String = "PickerFile(<redacted>)"
}

/** A recent file as a picker entry. */
internal fun RecentFile.toPickerFile() = PickerFile(ref, displayName, sizeBytes, lastOpenedMillis, folder = null)

/** A library entry as a picker entry. */
internal fun FileEntry.toPickerFile() = PickerFile(ref, displayName, sizeBytes, lastModifiedMillis, folder)

/**
 * Builds the rows to draw.
 *
 * @param tool decides single vs multi select and which files are rejected.
 * @param selection picked files in order; multi select shows 1-based badges from it.
 * @param stateOf what a file check found (null = not checked = allowed).
 * @param nowMillis for "Today" / "Yesterday".
 */
internal fun List<PickerFile>.toRows(
    tool: Tool,
    selection: List<PdfDocumentRef>,
    stateOf: (PdfDocumentRef) -> FileState?,
    nowMillis: Long
): List<PickerRow> = map { file ->
    val index = selection.indexOf(file.ref)
    PickerRow(
        ref = file.ref,
        name = file.name,
        details = FileDetailsText.details(file.sizeBytes, file.dateMillis, nowMillis),
        thumbnail = PdfThumbnailRequest(file.ref),
        order = if (tool.isMultiSelect && index >= 0) index + 1 else null,
        selected = index >= 0,
        rejection = tool.rejectionFor(stateOf(file.ref))
    )
}

/**
 * Groups library files by their shared-storage folder for the Browse tab, A → Z. Files without a
 * known folder (system-picker grants) are left out; they are reachable from "All PDFs".
 */
internal fun List<PickerFile>.toFolders(): List<PickerFolder> =
    mapNotNull { it.folder }
        .groupingBy { it }
        .eachCount()
        .map { (path, count) -> PickerFolder(path = path, name = folderName(path), count = count) }
        .sortedBy { it.name.lowercase() }

/** "Android/media/…/WhatsApp Documents/" → "WhatsApp Documents"; "Download/" → "Download". */
internal fun folderName(path: String): String = path.trimEnd('/').substringAfterLast('/').ifEmpty { path }

/** Result of tapping a row in multi select. */
internal sealed interface Toggle {
    /** The new selection in order. */
    data class Changed(val selection: List<PdfDocumentRef>) : Toggle

    /** Already at the tool's maximum; nothing changed. */
    data object Full : Toggle
}

/**
 * Adds [ref] at the end, or removes it (later badges move up by one, so numbers stay 1…n).
 *
 * @param max the tool's `maxFiles`.
 */
internal fun List<PdfDocumentRef>.toggled(ref: PdfDocumentRef, max: Int): Toggle = when {
    ref in this -> Toggle.Changed(this - ref)
    size >= max -> Toggle.Full
    else -> Toggle.Changed(this + ref)
}
