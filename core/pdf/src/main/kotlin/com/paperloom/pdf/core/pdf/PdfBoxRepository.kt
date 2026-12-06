/**
 * PdfBox-Android implementation of [PdfRepository] (`core:pdf`, P4.1, ADR-004).
 *
 * Bound by Hilt in `di/PdfModule`. Every call switches to the IO dispatcher, uses a temp job folder
 * for PdfBox scratch files (ended when the call finishes) and returns `AppResult`; nothing throws
 * except cancellation. Tool operations are added here in later phases.
 */
package com.paperloom.pdf.core.pdf

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPermissions
import com.paperloom.pdf.core.pdf.annotation.toGeometry
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Reads PDF structure with PdfBox. */
internal class PdfBoxRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : PdfRepository {

    override suspend fun inspect(document: PdfDocumentRef, password: String?): AppResult<PdfDocumentInfo> =
        withContext(dispatchers.io) {
            val job = when (val created = tempFiles.createJob()) {
                is AppResult.Success -> created.value
                is AppResult.Failure -> return@withContext created
            }
            try {
                val passwordSupplied = !password.isNullOrEmpty()
                pdfCatching(passwordSupplied) {
                    loader.headerError(document)?.let { return@pdfCatching AppResult.Failure(it) }
                    loader.load(document, password, PdfMemory.light(job.directory)).use { pdf ->
                        // structureError must run before readInfo touches the catalog (see its KDoc).
                        loader.structureError(pdf)?.let { AppResult.Failure(it) }
                            ?: AppResult.Success(readInfo(pdf, passwordSupplied))
                    }
                }.flatMap { it }
            } finally {
                // Runs even when the caller is cancelled, so scratch files never outlive the call.
                withContext(NonCancellable) { tempFiles.endJob(job) }
            }
        }.onFailure { error ->
            // Code and exception type only: messages can contain paths (ADR-007).
            logger.w(TAG) { "inspect failed: ${error.code} (${error.cause?.javaClass?.simpleName})" }
        }

    private fun readInfo(pdf: PDDocument, passwordSupplied: Boolean): PdfDocumentInfo {
        val access = pdf.currentAccessPermission
        val acroForm = pdf.documentCatalog.acroForm
        return PdfDocumentInfo(
            pageCount = pdf.numberOfPages,
            isEncrypted = pdf.isEncrypted,
            needsPassword = pdf.isEncrypted && passwordSupplied,
            permissions = PdfPermissions(
                canPrint = access.canPrint(),
                canModify = access.canModify(),
                canExtractContent = access.canExtractContent(),
                canAssemble = access.canAssembleDocument(),
                canFillForms = access.canFillInForm(),
                canModifyAnnotations = access.canModifyAnnotations()
            ),
            hasXfa = acroForm?.hasXFA() == true,
            isSigned = pdf.signatureDictionaries.isNotEmpty(),
            version = pdf.version,
            firstPageSize = pdf.getPage(0).toGeometry().let { PageSize(it.displayedWidth, it.displayedHeight) },
            hasForm = acroForm?.fields?.isNotEmpty() == true
        )
    }

    private companion object {
        const val TAG = "PdfBoxRepository"
    }
}
