/**
 * State, events and effects of the Blank PDF screen (`feature:tools-create`, P10.2, opened from the
 * Home Create sheet).
 *
 * Three choices — page size (A4 / Letter), orientation (Portrait / Landscape) and how many pages
 * (1–50) — and the "Create 3 blank pages" button, which hands Processing a `ToolOptions.BlankPdf`.
 * The canvas has no screen of its own for it; it reuses the tool layout (kit `ToolScaffold`).
 */
package com.paperloom.pdf.feature.tools.create.blank

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.feature.tools.create.R

/**
 * Everything the Blank PDF screen shows.
 *
 * @property tool the Blank PDF tool (group gradient).
 * @property pageSize A4 or Letter (Fit image isn't offered: there's no picture to fit).
 * @property landscape wide pages.
 * @property pageCount pages, 1–`ToolOptions.BLANK_MAX_PAGES`.
 */
@Immutable
data class BlankPdfUiState(
    val tool: Tool,
    val pageSize: PdfPageSize = PdfPageSize.A4,
    val landscape: Boolean = false,
    val pageCount: Int = 1
) {
    /** "Create 1 blank page" / "Create 12 blank pages". */
    val ctaText: UiText get() = UiText.Plural(R.plurals.blank_cta, pageCount, listOf(pageCount))

    /** What Processing gets. */
    val options: ToolOptions.BlankPdf
        get() = ToolOptions.BlankPdf(pageCount = pageCount, pageSize = pageSize, landscape = landscape)
}

/** User actions on the Blank PDF screen. */
sealed interface BlankPdfEvent {
    /** Page size segment (A4 / Letter). */
    data class SetPageSize(val size: PdfPageSize) : BlankPdfEvent

    /** Orientation segment. */
    data class SetLandscape(val landscape: Boolean) : BlankPdfEvent

    /** Page-count slider. */
    data class SetPageCount(val count: Int) : BlankPdfEvent

    /** The button. */
    data object Start : BlankPdfEvent
}

/** One-off effects of the Blank PDF screen. */
sealed interface BlankPdfEffect {
    /** Hand over to Processing. */
    data class Start(val options: ToolOptions) : BlankPdfEffect
}
