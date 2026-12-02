/**
 * PdfBox implementation of [PageOpsRepository] (`core:pdf`, P4.6).
 *
 * Loads the original with file-backed scratch memory (`PdfMemory.heavy`, plan §9.9), opens any
 * imported documents, rebuilds the page tree ([PageTreeRebuilder]) and saves once to the output.
 * Bound by Hilt in `di/PdfModule`.
 */
package com.paperloom.pdf.core.pdf.pages

import android.net.Uri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.pages.PageOpsRepository
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pages.PageOpsResult
import com.paperloom.pdf.core.model.pages.PagePlan
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Writes page plans with PdfBox. */
internal class PdfBoxPageOpsRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : PageOpsRepository {

    override suspend fun write(
        document: PdfDocumentRef,
        password: String?,
        plan: PagePlan,
        output: File
    ): AppResult<PageOpsResult> = withContext(dispatchers.io) {
        val job = when (val created = tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return@withContext created
        }
        try {
            pdfCatching(passwordSupplied = !password.isNullOrEmpty()) {
                writeBlocking(document, password, plan, output, job)
            }
                .flatMap { it }
        } finally {
            withContext(NonCancellable) { tempFiles.endJob(job) }
        }
    }.onFailure { error ->
        logger.w(TAG) { "write failed: ${error.code} (${error.cause?.javaClass?.simpleName})" }
    }

    private fun writeBlocking(
        document: PdfDocumentRef,
        password: String?,
        plan: PagePlan,
        output: File,
        job: TempJob
    ): AppResult<PageOpsResult> {
        loader.headerError(document)?.let { return AppResult.Failure(it) }
        return loader.load(document, password, PdfMemory.heavy(job.directory)).use { pdf ->
            precheck(pdf, plan)?.let { return@use AppResult.Failure(it) }
            withImports(plan, job) { imports ->
                PageTreeRebuilder.rebuild(pdf, plan, imports)
                if (pdf.isEncrypted) reprotect(pdf, password)
                pdf.save(output)
                AppResult.Success(PageOpsResult(PdfDocumentRef(Uri.fromFile(output).toString()), plan.pages.size))
            }
        }
    }

    /** Structure, permission and staleness checks before any change. */
    private fun precheck(pdf: PDDocument, plan: PagePlan): AppError? = loader.structureError(pdf)
        ?: when {
            pdf.isEncrypted && !pdf.currentAccessPermission.canAssembleDocument() -> AppError.UnsupportedRestricted()

            // The file changed on disk since the screen planned against it.
            pdf.numberOfPages != plan.originalPageCount -> AppError.ToolFailed()

            else -> null
        }

    /**
     * Opens every imported document, runs [block] and closes them afterwards (they must stay open
     * until the main document is saved). The first import that fails to open ends the operation
     * with its error.
     */
    private fun <T> withImports(plan: PagePlan, job: TempJob, block: (List<PDDocument>) -> AppResult<T>): AppResult<T> {
        val opened = ArrayList<PDDocument>(plan.imports.size)
        try {
            // firstNotNullOfOrNull stops at the first import that fails to open.
            val error = plan.imports.firstNotNullOfOrNull { ref -> openImport(ref, job, opened) }
            return if (error != null) AppResult.Failure(error) else block(opened)
        } finally {
            opened.forEach(PDDocument::close)
        }
    }

    /** Opens one import into [opened] (so it's closed later); returns its error, or null if usable. */
    private fun openImport(ref: PdfDocumentRef, job: TempJob, opened: MutableList<PDDocument>): AppError? =
        loader.headerError(ref) ?: loader.load(ref, null, PdfMemory.heavy(job.directory))
            .also { opened += it }
            .let(loader::structureError)

    /**
     * PdfBox can't save a loaded encrypted document without a protection policy, so protection is
     * applied again: the user password stays what the user typed (empty for "owner password
     * only" files), permissions stay the same, and the encryption is upgraded to AES-256. The
     * original owner password is unknown, so a random one is used — nobody can lift the
     * restrictions with the old owner password afterwards.
     */
    private fun reprotect(pdf: PDDocument, password: String?) {
        val userPassword = password.orEmpty()
        val ownerPassword = userPassword.ifEmpty { UUID.randomUUID().toString() }
        val policy = StandardProtectionPolicy(ownerPassword, userPassword, pdf.currentAccessPermission)
        policy.encryptionKeyLength = AES_256_BITS
        pdf.protect(policy)
    }

    private companion object {
        const val TAG = "PageOps"
        const val AES_256_BITS = 256
    }
}
