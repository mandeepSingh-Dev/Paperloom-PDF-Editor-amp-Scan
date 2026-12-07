/** Batch C processor for permissions, Bates numbers, N-up, links, and PDF signatures. */
package com.paperloom.pdf.core.pdf.tools.batchc

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.onSuccess
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.tool.BatesNumbering
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.paperloom.pdf.core.pdf.tools.WORK_SHARE
import com.paperloom.pdf.core.pdf.tools.describeAll
import com.paperloom.pdf.core.pdf.tools.runPageTool
import com.paperloom.pdf.core.pdf.tools.stampPageNumber
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Applies locally staged Pro tool settings to independent output copies. */
internal class BatchCProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val drafts: ToolSecretStore,
    private val certificates: Pkcs12Certificates,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {
    override val tools = setOf(ToolId.DigitalSignature, ToolId.Permissions, ToolId.Bates, ToolId.Nup, ToolId.AddLink)

    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        if (input.options.tool() != input.tool || input.inputs.isEmpty()) {
            return AppResult.Failure(AppError.ToolFailed())
        }
        if (input.inputs.size != 1 && input.tool != ToolId.Bates) return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, null))
        return files.describeAll(input.inputs).flatMap { entries ->
            runPageTool(input.tool, dispatchers, logger) {
                val outputs = mutableListOf<ProcessedFile>()
                var numbered = 0L
                for ((index, source) in input.inputs.withIndex()) {
                    currentCoroutineContext().ensureActive()
                    loader.headerError(source)?.let { return@runPageTool AppResult.Failure(it) }
                    val output = input.job.file("batch-c-$index.pdf")
                    val pages = loader.load(source, null, PdfMemory.heavy(input.job.directory)).use { pdf ->
                        pdf.documentError()?.let { return@runPageTool AppResult.Failure(it) }
                        val fraction = WORK_SHARE * index / input.inputs.size
                        onProgress(ToolProgress(ToolStep.Processing, fraction))
                        when (val written = apply(pdf, input, output, numbered)) {
                            is AppResult.Success -> pdf.numberOfPages
                            is AppResult.Failure -> return@runPageTool written
                        }
                    }
                    val base = ToolDocuments.baseName(entries[index].displayName)
                    outputs.add(ProcessedFile(output, ToolDocuments.outputName(base, input.tool.key)))
                    if ((input.options as? ToolOptions.Bates)?.continueAcross == true) numbered += pages
                }
                onProgress(ToolProgress(ToolStep.Saving, WORK_SHARE))
                AppResult.Success(outputs)
            }
        }.onSuccess { input.options.secretIds().forEach(drafts::remove) }
    }

    private fun PDDocument.documentError(): AppError? = loader.structureError(this) ?: when {
        isEncrypted -> AppError.UnsupportedRestricted()
        signatureDictionaries.isNotEmpty() -> AppError.UnsupportedSigned()
        else -> null
    }

    private suspend fun apply(
        pdf: PDDocument,
        input: ToolRunInput,
        output: File,
        numbered: Long
    ): AppResult<Unit> = when (val options = input.options) {
        is ToolOptions.Permissions -> drafts.require(options.ownerId) { owner ->
            pdf.applyPermissionPolicy(options, owner, output)
        }
        is ToolOptions.Bates -> stampBates(pdf, options, numbered).onSuccess { pdf.save(output) }
        is ToolOptions.Nup -> pdf.impose(options, output, input.job.directory)
        is ToolOptions.AddLink -> drafts.require(options.targetId) { target ->
            pdf.addDocumentLink(options, target).onSuccess { pdf.save(output) }
        }
        is ToolOptions.DigitalSignature -> sign(pdf, input, options, output)
        else -> AppResult.Failure(AppError.ToolFailed())
    }

    private suspend fun stampBates(pdf: PDDocument, options: ToolOptions.Bates, numbered: Long): AppResult<Unit> {
        val prefix = drafts.get(options.prefixId) ?: return AppResult.Failure(AppError.ToolFailed())
        val suffix = drafts.get(options.suffixId) ?: return AppResult.Failure(AppError.ToolFailed())
        if (!BatesNumbering.accepts(prefix) || !BatesNumbering.accepts(suffix) || !options.validBates()) {
            return AppResult.Failure(AppError.ToolFailed())
        }
        for ((index, page) in pdf.pages.withIndex()) {
            currentCoroutineContext().ensureActive()
            val label = BatesNumbering.label(prefix, options.start + numbered + index, options.digits, suffix)
            stampPageNumber(pdf, page, label, options.position)
        }
        return AppResult.Success(Unit)
    }

    private fun sign(
        pdf: PDDocument,
        input: ToolRunInput,
        options: ToolOptions.DigitalSignature,
        output: File
    ): AppResult<Unit> {
        val values = options.secretIds().map { drafts.get(it) ?: return AppResult.Failure(AppError.PasswordRequired()) }
        val (uri, password, alias, reason, location) = values
        return certificates.identity(uri, password, alias).flatMap { identity ->
            pdf.signCopy(input.job, output, identity, SignAppearance(options.visible, reason, location))
        }
    }
}

private inline fun ToolSecretStore.require(id: String, use: (String) -> AppResult<Unit>): AppResult<Unit> =
    get(id)?.let(use) ?: AppResult.Failure(AppError.PasswordRequired())

private fun ToolOptions.Bates.validBates(): Boolean =
    start in 0..BatesNumbering.MAX_START && digits in 1..BatesNumbering.MAX_DIGITS

private fun ToolOptions.tool(): ToolId? = when (this) {
    is ToolOptions.DigitalSignature -> ToolId.DigitalSignature
    is ToolOptions.Permissions -> ToolId.Permissions
    is ToolOptions.Bates -> ToolId.Bates
    is ToolOptions.AddLink -> ToolId.AddLink
    is ToolOptions.Nup -> ToolId.Nup
    else -> null
}

private fun ToolOptions.secretIds(): List<String> = when (this) {
    is ToolOptions.DigitalSignature -> listOf(certificateId, passwordId, aliasId, reasonId, locationId)
    is ToolOptions.Permissions -> listOf(ownerId)
    is ToolOptions.Bates -> listOf(prefixId, suffixId)
    is ToolOptions.AddLink -> listOf(targetId)
    else -> emptyList()
}
