/**
 * PdfBox implementation of [FormRepository] (`core:pdf`, P12.3 form fill).
 *
 * Bound by Hilt in `di/FormModule`. Both operations run on IO inside a temp job (PdfBox scratch files, ended right
 * after, also when cancelled) and inside `pdfCatching`, so failures come back as catalogue errors (ADR-006):
 * - **Read:** header check, load (`PdfMemory.light`), structure check (before anything touches the catalog, see
 *   `PdfBoxDocumentLoader`), then the AcroForm. No form → no fields. A **dynamic XFA** form (an XFA packet and no
 *   AcroForm fields, `PDAcroForm.xfaIsDynamic`) is E23 `UnsupportedXfa` (plan: "XFA detected → Unsupported").
 *   A static XFA form (AcroForm fields plus an XFA copy, common on government forms) is read like any AcroForm.
 * - **Fill:** load with file-backed scratch memory (`PdfMemory.heavy`), check the file may be filled in (E25), drop
 *   a static form's XFA copy (Acrobat prefers XFA and would show the old values), write the values
 *   (`FormFieldWriter`), flatten when asked, protect again when the original was encrypted (same rule as
 *   `PdfBoxAnnotationWriterRepository`) and save to the output file. The original is never changed.
 *
 * File names, URIs, field names, values and passwords are never logged (ADR-007): failures log the catalogue code
 * and exception type, successes counts only.
 */
package com.paperloom.pdf.core.pdf.form

import android.net.Uri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.form.FormFillRequest
import com.paperloom.pdf.core.domain.form.FormFillResult
import com.paperloom.pdf.core.domain.form.FormRepository
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Reads and fills AcroForm fields with PdfBox. */
internal class PdfBoxFormRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : FormRepository {

    override suspend fun readFields(document: PdfDocumentRef, password: String?): AppResult<List<FormField>> =
        withContext(dispatchers.io) {
            val result = inTempJob(OP_READ, !password.isNullOrEmpty()) { job -> read(document, password, job) }
            if (result is AppResult.Success) logger.i(TAG) { "read ${result.value.size} fields" }
            result
        }

    override suspend fun fill(request: FormFillRequest, output: File): AppResult<FormFillResult> =
        withContext(dispatchers.io) {
            val result = inTempJob(OP_FILL, !request.password.isNullOrEmpty()) { job ->
                fillDocument(request, output, job)
            }
            // Counts only (ADR-007).
            if (result is AppResult.Success) {
                logger.i(TAG) { "filled ${result.value.written} fields, skipped ${result.value.skipped}" }
            }
            result
        }

    /**
     * Runs [block] inside `pdfCatching` with a temp job that ends afterwards, and logs a failure.
     *
     * @param operation "read" or "fill", for the log line.
     * @param passwordSupplied a password was typed (E22 instead of E21 for a wrong one).
     */
    private suspend fun <T> inTempJob(
        operation: String,
        passwordSupplied: Boolean,
        block: suspend (TempJob) -> AppResult<T>
    ): AppResult<T> {
        val job = when (val created = tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return created
        }
        val result = try {
            pdfCatching(passwordSupplied) { block(job) }.flatten()
        } finally {
            // Runs even when the screen closes mid-read, so scratch files never outlive the work.
            withContext(NonCancellable) { tempFiles.endJob(job) }
        }
        if (result is AppResult.Failure) {
            // Code and exception type only: messages can contain paths (ADR-007).
            val type = result.error.cause?.javaClass?.simpleName
            logger.w(TAG) { "$operation failed: ${result.error.code} ($type)" }
        }
        return result
    }

    /** Loads the document and reads its fields (see the file header). Blocking. */
    private fun read(document: PdfDocumentRef, password: String?, job: TempJob): AppResult<List<FormField>> {
        loader.headerError(document)?.let { return AppResult.Failure(it) }
        return loader.load(document, password, PdfMemory.light(job.directory)).use { pdf ->
            // Must run before anything touches the catalog (see PdfBoxDocumentLoader).
            val structure = loader.structureError(pdf)
            val form = if (structure == null) pdf.documentCatalog.acroForm else null
            when {
                structure != null -> AppResult.Failure(structure)
                form == null -> AppResult.Success(emptyList())
                form.xfaIsDynamic() -> AppResult.Failure(AppError.UnsupportedXfa())
                else -> AppResult.Success(FormFieldReader.read(pdf, form))
            }
        }
    }

    /** Loads, checks, writes and saves (see the file header). Blocking. */
    private fun fillDocument(request: FormFillRequest, output: File, job: TempJob): AppResult<FormFillResult> {
        loader.headerError(request.document)?.let { return AppResult.Failure(it) }
        return loader.load(request.document, request.password, PdfMemory.heavy(job.directory)).use { pdf ->
            val error = loader.structureError(pdf) ?: permissionError(pdf)
            val form = if (error == null) pdf.documentCatalog.acroForm else null
            if (form == null) {
                // No form any more: the file changed on disk since the screen read it.
                AppResult.Failure(error ?: AppError.ToolFailed())
            } else {
                AppResult.Success(writeForm(pdf, form, request, output))
            }
        }
    }

    /** E25 when the file is protected and forbids filling in forms; else null. */
    private fun permissionError(pdf: PDDocument): AppError? =
        if (pdf.isEncrypted && !pdf.currentAccessPermission.canFillInForm()) AppError.UnsupportedRestricted() else null

    /** Writes the values into the open document and saves it to [output]. */
    private fun writeForm(pdf: PDDocument, form: PDAcroForm, request: FormFillRequest, output: File): FormFillResult {
        // A static XFA copy of the fields would show the old values in Acrobat (see the file header).
        if (form.hasXFA()) form.setXFA(null)
        val counts = FormFieldWriter.write(form, request.values)
        if (request.flatten) FormFieldWriter.flatten(form)
        if (pdf.isEncrypted) reprotect(pdf, request.password)
        pdf.save(output)
        return FormFillResult(PdfDocumentRef(Uri.fromFile(output).toString()), counts.written, counts.skipped)
    }

    /**
     * PdfBox can't save a loaded encrypted document without a protection policy, so protection is applied again,
     * like `PdfBoxAnnotationWriterRepository`: the user password stays what the user typed (empty for
     * owner-password-only files), permissions stay the same, AES-256, and a random owner password (the original one
     * is unknown).
     */
    private fun reprotect(pdf: PDDocument, password: String?) {
        val userPassword = password.orEmpty()
        val ownerPassword = userPassword.ifEmpty { UUID.randomUUID().toString() }
        val policy = StandardProtectionPolicy(ownerPassword, userPassword, pdf.currentAccessPermission)
        policy.encryptionKeyLength = AES_256_BITS
        pdf.protect(policy)
    }

    private companion object {
        const val TAG = "FormRepository"
        const val OP_READ = "read"
        const val OP_FILL = "fill"
        const val AES_256_BITS = 256
    }
}

/** Unwraps a result that holds a result (the inner one decides). */
private fun <T> AppResult<AppResult<T>>.flatten(): AppResult<T> = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> this
}
