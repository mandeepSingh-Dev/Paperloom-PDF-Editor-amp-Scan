/**
 * One way of listing PDFs (`core:data`, P4.4, ADR-002).
 *
 * ADR-002 asks for one interface with two implementations chosen at runtime:
 * [MediaStorePdfSource] (All files access) and [ScopedPdfSource] (persisted system-picker grants).
 * `ContentFileRepository` picks one per call from `AccessModeChecker`.
 */
package com.paperloom.pdf.core.data.file

import com.paperloom.pdf.core.model.file.FileEntry

/** Lists PDFs. Blocking: call on the IO dispatcher inside `runCatchingApp`. */
internal interface FileSource {

    /**
     * @return every visible PDF, newest first. Unreadable single entries are skipped.
     * @throws SecurityException if the whole listing is refused (E02).
     */
    fun listPdfs(): List<FileEntry>
}
