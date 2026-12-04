/**
 * The Protect tool's work (`core:pdf`, P9.2, Phase 9).
 *
 * Saves a copy of an unprotected PDF that asks for the user's password when opened, in every PDF
 * reader (Chrome, Acrobat …): standard security handler, AES-256 by default (AES-128 on request),
 * no print or copy limits. The password is both the open and the owner password, so the person
 * who set it can also change or remove it later. It arrives through the in-memory
 * `ToolSecretStore` (ADR-010), never in the job's stored options, and is dropped after a
 * successful run; never logged. Output `{name}_protected.pdf` in the run's temp job; the input is
 * never changed. Bound into the worker's processor set in `di/SecurityToolsModule`.
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.onSuccess
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import javax.inject.Inject

/** Encrypts one PDF with a password. */
internal class ProtectProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val secrets: ToolSecretStore,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.Protect)

    /**
     * Protects the first input with the password behind `input.options` ([ToolOptions.Protect]).
     *
     * @return one output, or E41 (no input or options, empty password), E21 (the password is no
     *   longer in memory, e.g. after the app was closed: type it again), E01/E02, E10/E20/E27,
     *   E25 (the file is already encrypted; the picker normally prevents this), E03, E40.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.firstOrNull()
        val options = input.options as? ToolOptions.Protect
        if (ref == null || options == null) return AppResult.Failure(AppError.ToolFailed())
        val password = secrets.get(options.secretId) ?: return AppResult.Failure(AppError.PasswordRequired())
        if (password.isEmpty()) return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val base = when (val described = files.describeAll(listOf(ref))) {
            is AppResult.Success -> ToolDocuments.baseName(described.value.first().displayName)
            is AppResult.Failure -> return described
        }
        return runPageTool<List<ProcessedFile>>(input.tool, dispatchers, logger) {
            loader.headerError(ref)?.let { return@runPageTool AppResult.Failure(it) }
            loader.load(ref, null, PdfMemory.heavy(input.job.directory)).use { document ->
                val error = loader.structureError(document)
                    ?: AppError.UnsupportedRestricted().takeIf { document.isEncrypted }
                if (error != null) return@use AppResult.Failure(error)
                onProgress(ToolProgress(ToolStep.Processing, fraction = null))
                val keyBits = if (options.aes128) PdfProtection.AES_128_BITS else PdfProtection.AES_256_BITS
                PdfProtection.protect(document, userPassword = password, ownerPassword = password, keyBits = keyBits)
                onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                val output = input.job.file(OUTPUT_NAME)
                document.save(output)
                AppResult.Success(listOf(ProcessedFile(output, ToolDocuments.outputName(base, OUTPUT_SUFFIX))))
            }
        }.onSuccess { secrets.remove(options.secretId) }
    }

    /** Constants. */
    private companion object {
        /** Neutral name inside the job folder (ADR-007). */
        const val OUTPUT_NAME = "protected.pdf"
        const val OUTPUT_SUFFIX = "protected"
    }
}
