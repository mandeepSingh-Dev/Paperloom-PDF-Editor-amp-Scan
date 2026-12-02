/**
 * Shared PdfBox open logic for the repository and the renderer (`core:pdf`, P4.1).
 *
 * Holds the three checks every "open this PDF" path needs, in order: header sniff (E10 / E20 for
 * empty files), PdfBox load with a [MemoryUsageSetting] whose scratch files live in a temp job
 * folder, and the zero-page check (E20 vs E27). All functions block: call them on IO inside
 * `pdfCatching`.
 */
package com.paperloom.pdf.core.pdf

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.source.DocumentSourceResolver
import com.paperloom.pdf.core.pdf.source.PdfHeaderSniffer
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import javax.inject.Inject

/** Opens documents with PdfBox. */
internal class PdfBoxDocumentLoader @Inject constructor(private val sources: DocumentSourceResolver) {

    /**
     * Reads the first bytes of [ref] and rejects files that can't be PDFs.
     *
     * @return E20 `Corrupt` for an empty file, E10 `NotAPdf` for a missing header, null if the
     *   file looks like a PDF.
     * @throws java.io.IOException / SecurityException if the file can't be read.
     */
    fun headerError(ref: PdfDocumentRef): AppError? = sources.openInputStream(ref).use { input ->
        when (PdfHeaderSniffer.sniff(input)) {
            PdfHeaderSniffer.Kind.Empty -> AppError.Corrupt()
            PdfHeaderSniffer.Kind.NotPdf -> AppError.NotAPdf()
            PdfHeaderSniffer.Kind.Pdf -> null
        }
    }

    /**
     * Loads [ref] with PdfBox. The caller closes the document.
     *
     * Local files are loaded directly (PdfBox reads them with random access); content URIs are
     * streamed, which makes PdfBox copy the bytes into scratch storage described by [memory].
     *
     * @param password user or owner password; null/empty tries the empty user password.
     * @param memory where PdfBox keeps scratch data; see [PdfMemory].
     * @throws com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException for E21/E22.
     * @throws java.io.IOException for unreadable or unparseable files.
     */
    fun load(ref: PdfDocumentRef, password: String?, memory: MemoryUsageSetting): PDDocument {
        val file = sources.localFile(ref)
        return if (file != null) {
            PDDocument.load(file, password.orEmpty(), memory)
        } else {
            sources.openInputStream(ref).use { PDDocument.load(it, password.orEmpty(), memory) }
        }
    }

    /**
     * Checks a freshly loaded document has pages, telling a damaged file from a valid empty one.
     *
     * PdfBox's lenient parser opens damaged files (even "header + garbage") as a 0-page document
     * instead of throwing (found in P2.5). Such a file has no real page tree in its trailer, while
     * a valid empty PDF has `/Root → /Pages` with an empty `/Kids` array.
     *
     * **Call before anything reads `document.documentCatalog` or `numberOfPages` the first
     * time**: when the trailer has no `/Root`, PdfBox's `getDocumentCatalog()` creates a fresh
     * empty catalog and stores it in the trailer, which would make a damaged file look valid.
     *
     * @return E20 `Corrupt` (no page tree, no pages), E27 `EmptyDocument` (valid page tree, no
     *   pages), or null if the document has at least one page.
     */
    fun structureError(document: PDDocument): AppError? {
        val hasPageTree = hasPageTree(document)
        return when {
            document.numberOfPages > 0 -> null
            hasPageTree -> AppError.EmptyDocument()
            else -> AppError.Corrupt()
        }
    }

    private fun hasPageTree(document: PDDocument): Boolean {
        val root = document.document.trailer?.getDictionaryObject(COSName.ROOT) as? COSDictionary
        val pages = root?.getDictionaryObject(COSName.PAGES) as? COSDictionary
        return pages?.getDictionaryObject(COSName.KIDS) is COSArray
    }
}

/**
 * PdfBox memory settings (ADR-004, plan §9.9). Scratch files always go into a temp job folder so
 * ending the job removes them (P4.3), instead of PdfBox's default `java.io.tmpdir`.
 */
internal object PdfMemory {

    /** Main-memory budget for light work (opening, inspecting) before PdfBox spills to disk. */
    private const val LIGHT_MAIN_MEMORY_BYTES = 8L * 1024 * 1024

    /** Light work: small documents stay in RAM, big streamed ones spill into [scratchDir]. */
    fun light(scratchDir: File): MemoryUsageSetting =
        MemoryUsageSetting.setupMixed(LIGHT_MAIN_MEMORY_BYTES).setTempDir(scratchDir)

    /** Heavy work (saving, decrypting, tools): everything in scratch files in [scratchDir]. */
    fun heavy(scratchDir: File): MemoryUsageSetting = MemoryUsageSetting.setupTempFileOnly().setTempDir(scratchDir)
}
