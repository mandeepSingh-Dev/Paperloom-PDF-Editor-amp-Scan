/**
 * Reading text results and publishing an image archive through Android storage.
 */
package com.paperloom.pdf.core.domain.file

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/** A bounded view of the UTF-8 text file. */
data class ConversionText(val text: String, val truncated: Boolean) {
    /** Hides extracted document text. */
    override fun toString(): String = "ConversionText(<redacted>, truncated=$truncated)"
}

/** Main-safe IO for conversion Result. */
interface PdfConversionFiles {
    /** Reads at most [limit] characters from [ref] and reports whether any remain. */
    suspend fun readText(ref: PdfDocumentRef, limit: Int): AppResult<ConversionText>

    /**
     * Copies the generated page archive's images into [tree] or the public Gallery when null.
     *
     * @return the number of images saved, or a catalogue error.
     */
    suspend fun publishImages(archive: PdfDocumentRef, tree: String?): AppResult<Int>
}
