/**
 * Records the app keeps about the user's documents (`core:model`, P4.5).
 *
 * Stored in Room by `core:data` and read by Home (continue reading, recents, P5.4), Files
 * (favourites, P5.1), the viewer (last page and zoom, P6.1), Fill & Sign (saved signatures,
 * P12.1) and the Tools hub ("recently used", P7.2). All of it stays on the device (ADR-007).
 */
package com.paperloom.pdf.core.model.library

import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/**
 * A document the user opened recently.
 *
 * @property ref the document.
 * @property displayName name at the time it was opened; user data, hidden from [toString].
 * @property sizeBytes size when opened, or -1 if unknown.
 * @property pageCount page count once known, else null.
 * @property lastOpenedMillis when it was last opened (epoch ms); recents are sorted by this.
 */
data class RecentFile(
    val ref: PdfDocumentRef,
    val displayName: String,
    val sizeBytes: Long,
    val pageCount: Int?,
    val lastOpenedMillis: Long
) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "RecentFile(<redacted>, pages=$pageCount, opened=$lastOpenedMillis)"
}

/**
 * Where the user left a document in the viewer.
 *
 * @property pageIndex zero-based page that was on screen.
 * @property zoom zoom factor (1.0 = fit width).
 */
data class ReadingPosition(val pageIndex: Int, val zoom: Float)

/**
 * One entry of the saved-signature index. The image and strokes live in app-private storage
 * (P12.1); this record only points at them.
 *
 * @property id database id.
 * @property fileName file name inside the app's private signatures folder (never user data).
 * @property createdMillis when it was saved.
 * @property isDefault true for the signature offered first; at most one is default.
 */
data class SavedSignature(val id: Long, val fileName: String, val createdMillis: Long, val isDefault: Boolean)

/**
 * One finished tool run, for "recently used" and support statistics.
 *
 * @property toolId stable tool id from the registry (P7.1), e.g. `merge`.
 * @property finishedMillis when the run ended.
 * @property succeeded true if it produced an output.
 * @property errorCode catalogue code id (e.g. `E41`) for failed runs, else null.
 */
data class ToolUsage(val toolId: String, val finishedMillis: Long, val succeeded: Boolean, val errorCode: String?)
