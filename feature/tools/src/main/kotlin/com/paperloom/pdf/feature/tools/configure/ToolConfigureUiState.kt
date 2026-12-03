/**
 * State, events and effects of the generic configure screen (`feature:tools`, P7.4).
 *
 * The generic screen serves tools without options (the dummy "Copy PDF" tool in 7B) and stands in
 * for tools whose own screen isn't built yet. Tool screens with options build their own state but
 * render through the same `ToolScaffold`.
 */
package com.paperloom.pdf.feature.tools.configure

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Everything the configure screen shows.
 *
 * @property tool the tool.
 * @property files the picked PDFs, in order.
 * @property isLoading names, sizes and page counts are being read.
 * @property singleName the file name when exactly one file was picked (user data), else null.
 * @property totalBytes size of all files, or -1 if unknown.
 * @property totalPages page count of all files, or null if any is unknown (e.g. protected).
 * @property validationError a problem with the input (catalogue title, e.g. "File not found"),
 *   shown inline above the button; null when fine.
 * @property shakeTrigger bumped on every failed Start so the error line shakes again.
 * @property isStarting the job is being handed to Processing.
 */
data class ToolConfigureUiState(
    val tool: Tool,
    val files: List<PdfDocumentRef>,
    val isLoading: Boolean = true,
    val singleName: String? = null,
    val totalBytes: Long = -1,
    val totalPages: Int? = null,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0,
    val isStarting: Boolean = false
) {
    /** Card title: the file name, or "3 files". */
    val cardTitle: UiText
        get() = singleName?.let { UiText.Raw(it) }
            ?: UiText.Plural(R.plurals.configure_files, files.size, listOf(files.size))

    /** Card details: "2.4 MB · 24 pages", or whichever part is known. */
    val cardDetails: UiText
        get() {
            val size = totalBytes.takeIf { it >= 0 }?.let { UiText.FileSize(it) }
            val pages = totalPages?.let { UiText.Plural(R.plurals.configure_pages, it, listOf(it)) }
            return when {
                size != null && pages != null -> UiText.Resource(UiR.string.file_details, listOf(size, pages))
                else -> size ?: pages ?: UiText.Raw("")
            }
        }

    /** First page of the first file, for the card thumbnail. */
    val thumbnail: PdfThumbnailRequest? get() = files.firstOrNull()?.let { PdfThumbnailRequest(it) }

    /** True when the button may be pressed. */
    val canStart: Boolean get() = tool.isAvailable && !isLoading && files.size >= tool.minFiles

    /** Why the button is disabled ("Merge comes in a later update."), or null. */
    val disabledReason: UiText?
        get() = if (tool.isAvailable) {
            null
        } else {
            UiText.Resource(UiR.string.tool_coming_soon_message, listOf(UiText.Resource(tool.id.labelRes)))
        }

    /** Hides file names and URIs (ADR-007). */
    override fun toString(): String = "ToolConfigureUiState(${tool.id}, ${files.size} files, loading=$isLoading)"
}

/** User actions on the configure screen. */
sealed interface ToolConfigureEvent {
    /** The bottom button. */
    data object Start : ToolConfigureEvent

    /** "Change" on the file card. */
    data object ChangeFiles : ToolConfigureEvent
}

/** One-off effects of the configure screen. */
sealed interface ToolConfigureEffect {
    /** Hand the job to Processing (P7.5). */
    data class Start(val tool: ToolId, val files: List<PdfDocumentRef>) : ToolConfigureEffect

    /** Go back to the picker with the current files. */
    data class ChangeFiles(val tool: ToolId, val files: List<PdfDocumentRef>) : ToolConfigureEffect
}
