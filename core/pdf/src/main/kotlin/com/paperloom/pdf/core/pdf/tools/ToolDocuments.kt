/**
 * Opening inputs and naming outputs for the page tools (`core:pdf`, session 8A, Phase 8).
 *
 * Merge, Split and Extract (and later the organizer) all open their inputs the same way: header
 * sniff, PdfBox load with file-backed scratch memory inside the run's temp job (plan §9.9), page
 * check, and a permission check for protected files. Files protected with only an owner password
 * (they open without a password but carry restrictions) are saved once without their encryption
 * into the job folder and opened again, because PdfBox refuses to copy pages out of an encrypted
 * document (`PDFMergerUtility`) and a copied page must not carry the source's encryption. A file
 * that needs a password to open fails with E21 (the picker has no password prompt in v1).
 *
 * All functions block: call them on the IO dispatcher inside `pdfCatching`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.pagerange.PageRangeParser
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import javax.inject.Inject

/** Opens tool inputs; the caller closes every document it gets back. */
internal class ToolDocuments @Inject constructor(private val loader: PdfBoxDocumentLoader) {

    /**
     * Opens [ref] for copying pages out of it.
     *
     * @param job the run's temp job: PdfBox scratch files and decrypted copies go there.
     * @param name a neutral file name for a decrypted copy (e.g. `input_3.pdf`, ADR-007).
     * @param opened every document opened here is added to this list (also on failure), so the
     *   caller can close them all in one place.
     * @param permits additional access check for protected inputs, before making a plain scratch copy.
     * @return the document, or E10/E20 (not a PDF / damaged), E27 (no pages), E25
     *   `UnsupportedRestricted` (the file forbids page assembly).
     * @throws java.io.IOException etc.; map them with `pdfCatching` (E21 for a password-protected
     *   file, E04 unreadable, E20 damaged …).
     */
    fun open(
        ref: PdfDocumentRef,
        job: TempJob,
        name: String,
        opened: MutableList<PDDocument>,
        permits: (AccessPermission) -> Boolean = { true }
    ): AppResult<PDDocument> {
        loader.headerError(ref)?.let { return AppResult.Failure(it) }
        val document = loader.load(ref, null, PdfMemory.heavy(job.directory)).also { opened += it }
        val error = loader.structureError(document)
            ?: AppError.UnsupportedRestricted().takeIf {
                val access = document.currentAccessPermission
                document.isEncrypted && (!access.canAssembleDocument() || !permits(access))
            }
        return when {
            error != null -> AppResult.Failure(error)
            document.isEncrypted -> AppResult.Success(plainCopy(document, job, name, opened))
            else -> AppResult.Success(document)
        }
    }

    /**
     * Saves an owner-password-only [document] without its encryption as [name] in [job], closes it
     * and opens the plain copy instead (tracked in [opened]).
     */
    private fun plainCopy(
        document: PDDocument,
        job: TempJob,
        name: String,
        opened: MutableList<PDDocument>
    ): PDDocument {
        val plain = job.file(name)
        document.isAllSecurityToBeRemoved = true
        document.save(plain)
        document.close()
        opened -= document
        return PDDocument.load(plain, PdfMemory.heavy(job.directory)).also { opened += it }
    }

    /** Constants and pure helpers shared by the page tools. */
    companion object {

        /** "Report.pdf" → "Report" (any case of the extension). */
        fun baseName(displayName: String): String =
            if (displayName.endsWith(FileNameValidator.PDF_EXTENSION, ignoreCase = true)) {
                displayName.dropLast(FileNameValidator.PDF_EXTENSION.length)
            } else {
                displayName
            }

        /** "Report" + "merged" → "Report_merged.pdf"; `ToolOutputStore` cleans and de-duplicates it. */
        fun outputName(base: String, suffix: String): String = "${base}_$suffix${FileNameValidator.PDF_EXTENSION}"

        /**
         * Turns 1-based range text into 0-based page indices for a document of [pageCount] pages.
         *
         * @param text `PageRangeParser` syntax; blank means every page.
         * @return ascending indices, or E43 `InvalidRange` (screens validate first, so this only
         *   happens when the file changed since it was configured).
         */
        fun pageIndices(text: String, pageCount: Int): AppResult<List<Int>> {
            if (text.isBlank()) return AppResult.Success(List(pageCount) { it })
            return when (val parsed = PageRangeParser.parse(text, pageCount)) {
                is AppResult.Success -> AppResult.Success(parsed.value.map { it - 1 })
                is AppResult.Failure -> parsed
            }
        }
    }
}
