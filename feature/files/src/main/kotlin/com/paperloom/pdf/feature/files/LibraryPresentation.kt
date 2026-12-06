/**
 * Sorting and folder projection for the Files library (feature:files, P15.8).
 */
package com.paperloom.pdf.feature.files

import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.library.RecentFile
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** Cached one-file PDF metadata, including password-required opens. */
internal data class InspectedFile(val entry: FileEntry, val pdf: PdfDocumentInfo?, val locked: Boolean)

/** @return entries matching the visibility settings. */
internal fun visibleLibrary(
    entries: List<FileEntry>,
    options: LibraryOptions,
    inspected: Map<PdfDocumentRef, InspectedFile>
): List<FileEntry> = entries.filter { entry ->
    val listed = entry.folder.orEmpty()
    val hidden = entry.displayName.startsWith('.') || listed.split('/').any { it.startsWith('.') }
    val protected = inspected[entry.ref]?.let { it.locked || it.pdf?.isEncrypted == true } ?: false
    (options.showHidden || !hidden) && (options.showProtected || !protected)
}

/** @return immediate child folders and total visible PDF counts below [parent]. */
internal fun folderRows(entries: List<FileEntry>, parent: String?): List<LibraryFolder> {
    val prefix = parent?.let { "$it/" }.orEmpty()
    return entries.mapNotNull { entry ->
        entry.folder?.trim('/')?.takeIf { it.startsWith(prefix) }?.removePrefix(prefix)
            ?.substringBefore('/')?.takeIf(String::isNotBlank)
    }.groupingBy { it }.eachCount().map { (name, count) -> LibraryFolder(prefix + name, count) }
        .sortedBy { it.path.lowercase() }
}

/** @return entries ordered by [options], with unknown dates, sizes or page counts last. */
internal fun sortLibrary(
    entries: List<FileEntry>,
    options: LibraryOptions,
    recents: Map<PdfDocumentRef, RecentFile>,
    inspected: Map<PdfDocumentRef, InspectedFile>
): List<FileEntry> {
    val nameOrder = compareBy<FileEntry> { it.displayName.lowercase() }
    val metric: (FileEntry) -> Long? = { entry ->
        when (options.sort) {
            LibrarySort.LastOpened -> recents[entry.ref]?.lastOpenedMillis
            LibrarySort.Modified -> entry.lastModifiedMillis.takeIf { it >= 0 }
            LibrarySort.Size -> entry.sizeBytes.takeIf { it >= 0 }
            LibrarySort.Pages -> (inspected[entry.ref]?.pdf?.pageCount ?: recents[entry.ref]?.pageCount)?.toLong()
            LibrarySort.Name -> null
        }
    }
    if (options.sort == LibrarySort.Name) {
        return entries.sortedWith(if (options.reversed) nameOrder.reversed() else nameOrder)
    }
    val order = if (options.reversed) naturalOrder<Long>() else reverseOrder<Long>()
    return entries.sortedWith(compareBy<FileEntry, Long?>(nullsLast(order), metric).then(nameOrder))
}
