/** Read-only PDF inspection contracts for the Phase 18 document tools. */
package com.paperloom.pdf.core.domain.tool

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef

/**
 * One drawn embedded image, numbered in document order.
 *
 * @property preview optional bounded PNG used only by the active chooser.
 */
data class EmbeddedImage(
    val number: Int,
    val page: Int,
    val width: Int,
    val height: Int,
    val preview: ByteArray? = null
) {
    override fun toString(): String = "EmbeddedImage(number=$number, preview=<redacted>)"
}

/** Bounded image inventory with the document's page count. */
data class EmbeddedImages(val pages: Int, val images: List<EmbeddedImage>)

/** Text statistics for the selected page scope. */
data class WordStatistics(
    val words: Long,
    val characters: Long,
    val nonWhitespace: Long,
    val pages: Int,
    val pagesWithoutText: Int
)

/** Read-only counts for document resources and interactive content. */
data class DocumentContent(
    val fonts: Int,
    val embeddedFonts: Int,
    val images: Int,
    val annotations: Int,
    val formFields: Int
)

/** PDFBox-backed reads for Batch B. */
interface BatchPdfInspection {
    /** Finds drawn images and makes bounded previews where available. */
    suspend fun images(ref: PdfDocumentRef): AppResult<EmbeddedImages>

    /** Counts words and characters in the requested 1-based [range], or all pages when null. */
    suspend fun words(ref: PdfDocumentRef, range: String?): AppResult<WordStatistics>

    /** Counts document resources without modifying the file. */
    suspend fun content(ref: PdfDocumentRef): AppResult<DocumentContent>
}
