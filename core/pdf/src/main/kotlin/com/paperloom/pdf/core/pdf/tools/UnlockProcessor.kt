/**
 * The Unlock (Remove password) tool's work (`core:pdf`, P9.3, Phase 9).
 *
 * Saves a copy of a protected PDF that opens without a password, for someone who knows the
 * password. What is removed depends on which password was given:
 * - the **owner** password (or a file without limits): all security is removed;
 * - only the **open** (user) password of a file that also has print / copy / edit limits: the open
 *   password is removed but the limits stay (re-protected with a random owner password, AES-256),
 *   so knowing how to open a file never lifts limits its owner set;
 * - a file that opens without a password but has limits needs its owner password; anything else
 *   fails with E22.
 * The password arrives through the in-memory `ToolSecretStore` (ADR-010) and is dropped after a
 * successful run; never logged. Output `{name}_unlocked.pdf` in the run's temp job; the input is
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
import com.tom_roush.pdfbox.pdmodel.PDDocument
import javax.inject.Inject

/** Removes a PDF's open password. */
internal class UnlockProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val secrets: ToolSecretStore,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {

    override val tools: Set<ToolId> = setOf(ToolId.Unlock)

    /**
     * Unlocks the first input with the password behind `input.options` ([ToolOptions.Unlock]).
     *
     * @return one output, or E41 (no input or options, or the file isn't encrypted), E21 (the
     *   password is no longer in memory: type it again), E22 (wrong password, or limits that need
     *   the owner password), E01/E02, E10/E20/E27, E03, E40.
     */
    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.firstOrNull()
        val options = input.options as? ToolOptions.Unlock
        if (ref == null || options == null) return AppResult.Failure(AppError.ToolFailed())
        val password = secrets.get(options.secretId) ?: return AppResult.Failure(AppError.PasswordRequired())
        onProgress(ToolProgress(ToolStep.Reading, fraction = null))
        val base = when (val described = files.describeAll(listOf(ref))) {
            is AppResult.Success -> ToolDocuments.baseName(described.value.first().displayName)
            is AppResult.Failure -> return described
        }
        val typed = password.isNotEmpty()
        return runPageTool<List<ProcessedFile>>(input.tool, dispatchers, logger, passwordSupplied = typed) {
            loader.headerError(ref)?.let { return@runPageTool AppResult.Failure(it) }
            loader.load(ref, password, PdfMemory.heavy(input.job.directory)).use { document ->
                val error = loader.structureError(document) ?: unlock(document, password)
                if (error != null) return@use AppResult.Failure(error)
                onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                val output = input.job.file(OUTPUT_NAME)
                document.save(output)
                AppResult.Success(listOf(ProcessedFile(output, ToolDocuments.outputName(base, OUTPUT_SUFFIX))))
            }
        }.onSuccess { secrets.remove(options.secretId) }
    }

    /**
     * Prepares [document] to be saved without its open password (see the file header).
     *
     * @return null when ready to save, else E41 (not encrypted) or E22 (limits need the owner
     *   password).
     */
    private fun unlock(document: PDDocument, password: String): AppError? {
        val access = document.currentAccessPermission
        return when {
            !document.isEncrypted -> AppError.ToolFailed()

            // Owner password, or encryption without limits: remove everything.
            access.isOwnerPermission -> {
                document.isAllSecurityToBeRemoved = true
                null
            }

            // Opens without a password but has limits: only the owner password may lift them.
            password.isEmpty() -> AppError.WrongPassword()

            // Open password only: drop it, keep the limits.
            else -> {
                PdfProtection.keepLimits(document)
                null
            }
        }
    }

    /** Constants. */
    private companion object {
        /** Neutral name inside the job folder (ADR-007). */
        const val OUTPUT_NAME = "unlocked.pdf"
        const val OUTPUT_SUFFIX = "unlocked"
    }
}
