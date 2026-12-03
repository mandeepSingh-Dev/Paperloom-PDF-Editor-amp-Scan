/**
 * The Files tab's filter chips (`feature:files`, P5.1, canvas `Files`).
 *
 * Chips are matched against what the file layer reports: the favourites table, and the folder
 * path (`RELATIVE_PATH` / parent folder name from `FileEntry.folder`). Pure logic, used by
 * `FilesViewModel`.
 */
package com.paperloom.pdf.feature.files

import androidx.annotation.StringRes
import com.paperloom.pdf.core.model.file.FileEntry

/**
 * One chip, in canvas order.
 *
 * @property label chip text.
 */
enum class LibraryFilter(@param:StringRes val label: Int) {
    /** Every PDF. */
    All(R.string.files_filter_all),

    /** Starred files (favourites table, P4.5). */
    Favourites(R.string.files_filter_favourites),

    /**
     * Scans: a folder or file name containing "scan" (Paperloom's own scans from P10.3, most
     * phone scanner apps, "Scanned" folders). A heuristic; there is no scan flag in MediaStore.
     */
    Scans(R.string.files_filter_scans),

    /** Anything under a `Download` folder (MediaStore `Download/`, browser downloads). */
    Downloads(R.string.files_filter_downloads),

    /**
     * WhatsApp documents: `Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Documents` on
     * Android 11+, `WhatsApp/Media/...` before. Both contain "WhatsApp".
     */
    WhatsApp(R.string.files_filter_whatsapp);

    /**
     * True if [entry] belongs under this chip.
     *
     * @param isFavourite whether [entry] is starred.
     */
    fun matches(entry: FileEntry, isFavourite: Boolean): Boolean {
        val folder = entry.folder.orEmpty()
        return when (this) {
            All -> true
            Favourites -> isFavourite
            Scans -> folder.contains(SCAN, ignoreCase = true) || entry.displayName.contains(SCAN, ignoreCase = true)
            Downloads -> folder.contains(DOWNLOAD, ignoreCase = true)
            WhatsApp -> folder.contains(WHATSAPP, ignoreCase = true)
        }
    }

    private companion object {
        const val SCAN = "scan"
        const val DOWNLOAD = "download"
        const val WHATSAPP = "whatsapp"
    }
}
