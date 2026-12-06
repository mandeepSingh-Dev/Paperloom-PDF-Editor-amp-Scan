/**
 * Configure-screen state and events for Page Numbers in feature:tools-security.
 */
package com.paperloom.pdf.feature.tools.security.pagenumbers

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.PageNumberFormat
import com.paperloom.pdf.core.model.tool.PageNumberPosition
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiMessage

/**
 * Page Numbers screen state.
 *
 * @property ref the selected PDF, redacted from logs.
 * @property pages sizes of the visible pages for live preview.
 * @property options current numbering settings.
 * @property isStarting an access check is in progress.
 * @property loadError failure loading the PDF.
 * @property validationError message from a failed access check.
 * @property shakeTrigger changes when the access check fails.
 */
@Immutable
internal data class PageNumbersUiState(
    val ref: PdfDocumentRef,
    val pages: List<PageSize> = emptyList(),
    val options: ToolOptions.PageNumbers = ToolOptions.PageNumbers(),
    val isStarting: Boolean = false,
    val loadError: UiMessage? = null,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0
) {
    /** True once the preview has opened and Processing can be started. */
    val canStart: Boolean get() = pages.isNotEmpty() && !isStarting

    /** Omits the document URI and all document details. */
    override fun toString(): String = "PageNumbersUiState(<redacted>)"
}

/** User inputs accepted by the Page Numbers configure screen. */
internal sealed interface PageNumbersEvent {
    /** Selects [value] as the numbering format. */
    data class Format(val value: PageNumberFormat) : PageNumbersEvent

    /** Selects [value] as the position on the page. */
    data class Position(val value: PageNumberPosition) : PageNumbersEvent

    /** Moves the first visible number up or down according to [increase]. */
    data class Step(val increase: Boolean) : PageNumbersEvent

    /** Leaves the first page blank if [enabled] and the document has subsequent pages. */
    data class SkipCover(val enabled: Boolean) : PageNumbersEvent

    /** Opens the preview again after a read failure. */
    data object Retry : PageNumbersEvent

    /** Checks file access and starts processing. */
    data object Start : PageNumbersEvent
}
