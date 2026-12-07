/** Writes an independent PDF copy after applying selected cleanup operations. */
package com.paperloom.pdf.core.pdf.tools.batch

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.domain.tool.ToolProcessor
import com.paperloom.pdf.core.domain.tool.ToolRunInput
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.tools.ToolDocuments
import com.paperloom.pdf.core.pdf.tools.runPageTool
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSObject
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationPopup
import java.util.IdentityHashMap
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Cleans one local PDF using PDFBox and the normal worker's save and cancellation flow. */
internal class CleanPdfProcessor @Inject constructor(
    private val files: FileRepository,
    private val loader: PdfBoxDocumentLoader,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : ToolProcessor {
    override val tools = setOf(ToolId.CleanUp)

    override suspend fun process(
        input: ToolRunInput,
        onProgress: suspend (ToolProgress) -> Unit
    ): AppResult<List<ProcessedFile>> {
        val ref = input.inputs.singleOrNull()
        val options = input.options as? ToolOptions.CleanUp
        if (ref == null || options == null || !options.hasSelection) return AppResult.Failure(AppError.ToolFailed())
        onProgress(ToolProgress(ToolStep.Reading, null))
        return files.describe(ref).flatMap { info ->
            runPageTool(input.tool, dispatchers, logger) {
                loader.headerError(ref)?.let { return@runPageTool AppResult.Failure(it) }
                loader.load(ref, null, PdfMemory.heavy(input.job.directory)).use { pdf ->
                    loader.structureError(pdf)?.let { return@use AppResult.Failure(it) }
                    if (pdf.isEncrypted || pdf.signatureDictionaries.isNotEmpty()) {
                        return@use AppResult.Failure(AppError.UnsupportedRestricted())
                    }
                    onProgress(ToolProgress(ToolStep.Processing, null))
                    pdf.clean(options)
                    onProgress(ToolProgress(ToolStep.Saving, null))
                    val output = input.job.file("clean.pdf")
                    pdf.save(output)
                    val name = ToolDocuments.outputName(ToolDocuments.baseName(info.displayName), "clean")
                    AppResult.Success(listOf(ProcessedFile(output, name)))
                }
            }
        }
    }
}

private suspend fun PDDocument.clean(options: ToolOptions.CleanUp) {
    val catalog = documentCatalog.cosObject
    if (options.metadata) document.trailer.removeItem(COSName.INFO)
    if (options.bookmarks) catalog.removeItem(COSName.OUTLINES)
    if (options.metadata || options.scripts) cleanObjectGraph(catalog, options)
    for (page in pages) {
        currentCoroutineContext().ensureActive()
        if (options.thumbnails) page.cosObject.removeItem(COSName.THUMB)
        if (options.annotations) {
            page.annotations = page.annotations.filterNot { it is PDAnnotationMarkup || it is PDAnnotationPopup }
        }
    }
    // A full rewrite emits objects reachable from the trailer rather than copying the old cross-reference table.
}

private suspend fun cleanObjectGraph(root: COSDictionary, options: ToolOptions.CleanUp) {
    val seen = IdentityHashMap<COSBase, Unit>()
    val pending = ArrayDeque<COSBase>()
    pending.add(root)
    while (pending.isNotEmpty()) {
        currentCoroutineContext().ensureActive()
        val node = pending.removeLast()
        if (seen.put(node, Unit) != null) continue
        when (node) {
            is COSObject -> node.`object`?.let(pending::add)
            is COSDictionary -> {
                if (options.metadata) node.removeItem(COSName.METADATA)
                if (options.scripts) node.removeItem(JAVA_SCRIPT)
                for (key in node.keySet().toList()) {
                    val value = node.getItem(key) ?: continue
                    if (options.scripts && value.isScriptAction()) node.removeItem(key) else pending.add(value)
                }
            }
            is COSArray -> for (i in node.size() - 1 downTo 0) {
                val item = node.get(i) ?: continue
                if (options.scripts && item.isScriptAction()) node.remove(i) else pending.add(item)
            }
        }
    }
}

private fun COSBase.isScriptAction(): Boolean {
    val target = if (this is COSObject) `object` else this
    return (target as? COSDictionary)?.getDictionaryObject(COSName.S) == JAVA_SCRIPT
}

private val JAVA_SCRIPT = COSName.getPDFName("JavaScript")
