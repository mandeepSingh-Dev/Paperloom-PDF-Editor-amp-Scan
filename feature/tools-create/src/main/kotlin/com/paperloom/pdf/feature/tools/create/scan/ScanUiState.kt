/**
 * State, events and effects of the Scan flow (`feature:tools-create`, P10.3, canvas `Scan` =
 * "Scan review").
 *
 * The flow: Google's ML Kit scanner opens first ([ScanPhase.Scanning]); its pages land on Scan
 * review ([ScanPhase.Review]): the file name (tap to rename), the current page big with its filter,
 * a strip of page thumbnails with "+" (scan more), five filters (Original, Auto, B/W, Gray, Magic),
 * Page size / Quality, and Rotate · Crop · Retake · Reorder · Delete. Done hands Processing a
 * `ToolOptions.Scan`. Without Google Play services the scanner can't start ([ScanPhase.Unavailable],
 * catalogue E60 with "Make a PDF from photos"). Searchable scans use the optional OCR setting from
 * P15.1 (BUILD_PLAN).
 */
package com.paperloom.pdf.feature.tools.create.scan

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.ImageQuality
import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.OcrScript
import com.paperloom.pdf.core.model.tool.ScanFilter
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.create.R
import com.paperloom.pdf.feature.tools.create.common.PictureEdit
import com.paperloom.pdf.feature.tools.create.common.PictureItem
import com.paperloom.pdf.feature.tools.create.common.pages

/** Where the Scan flow is. */
enum class ScanPhase {
    /** Waiting for Google's scanner (nothing scanned yet). */
    Scanning,

    /** Scan review with at least one page. */
    Review,

    /** The scanner can't run on this phone (E60) and nothing was scanned. */
    Unavailable
}

/**
 * The rename dialog's field.
 *
 * @property text what's typed (without ".pdf"). User data: never logged.
 * @property error why it can't be used (catalogue E06), or null.
 * @property shakeTrigger bumped on every rejected confirm.
 */
@Immutable
data class ScanRename(val text: String, val error: UiText? = null, val shakeTrigger: Int = 0) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "ScanRename(error=${error != null})"
}

/**
 * Everything the Scan flow shows.
 *
 * @property tool the Scan tool (group gradient).
 * @property phase scanning / review / unavailable.
 * @property pages the scanned pages in order, with their edits.
 * @property current index of the page shown big.
 * @property name the file name without ".pdf" ("Scan_2026-12-04_18-42"). User data: never logged.
 * @property pageSize Fit image (default: the paper's own shape) / A4 / Letter.
 * @property quality Original / Balanced / Small.
 * @property rename the rename dialog, or null.
 * @property editing the crop / rotate editor, or null.
 * @property reordering the Reorder sheet is open.
 * @property confirmDiscard the "Discard this scan?" dialog is open.
 * @property unavailable the E60 message shown in [ScanPhase.Unavailable].
 * @property searchable whether to add the OCR text layer.
 */
@Immutable
data class ScanUiState(
    val tool: Tool,
    val phase: ScanPhase = ScanPhase.Scanning,
    val pages: List<PictureItem> = emptyList(),
    val current: Int = 0,
    val name: String = "",
    val pageSize: PdfPageSize = PdfPageSize.FitImage,
    val quality: ImageQuality = ImageQuality.Balanced,
    val rename: ScanRename? = null,
    val editing: PictureEdit? = null,
    val reordering: Boolean = false,
    val confirmDiscard: Boolean = false,
    val unavailable: UiMessage? = null,
    val searchable: Boolean = false
) {
    /** The page shown big, or null before the first scan. */
    val currentPage: PictureItem? get() = pages.getOrNull(current)

    /** More pages can still be scanned ("+" in the strip). */
    val canAddMore: Boolean get() = pages.size < ImagePage.MAX_PAGES

    /** Pages that still fit. */
    val remaining: Int get() = (ImagePage.MAX_PAGES - pages.size).coerceAtLeast(0)

    /** Delete is allowed while more than one page is left (the last page is discarded with Back). */
    val canDelete: Boolean get() = pages.size > 1

    /** Done is allowed in review with at least one page. */
    val canFinish: Boolean get() = phase == ScanPhase.Review && pages.isNotEmpty()

    /** "3 pages · tap name to rename". */
    val subtitle: UiText
        get() = UiText.Resource(
            R.string.scan_subtitle,
            listOf(UiText.Plural(R.plurals.scan_pages, pages.size, listOf(pages.size)))
        )

    /** What Processing gets. */
    val options: ToolOptions.Scan
        get() = ToolOptions.Scan(
            name = name,
            pages = pages.pages,
            pageSize = pageSize,
            quality = quality,
            ocrScript = if (searchable) OcrScript.Devanagari else null
        )

    /** Never prints the name or URIs (ADR-007). */
    override fun toString(): String = "ScanUiState($phase, ${pages.size} pages, current=$current)"
}

/** User actions in the Scan flow. */
sealed interface ScanEvent {
    /** The scanner returned pages. */
    data class ScannerPages(val uris: List<String>) : ScanEvent {
        /** Hides the URIs. */
        override fun toString(): String = "ScannerPages(${uris.size})"
    }

    /** The scanner was closed without pages. */
    data object ScannerCancelled : ScanEvent

    /** The scanner couldn't start. */
    data object ScannerUnavailable : ScanEvent

    /** A thumbnail was tapped. */
    data class SelectPage(val index: Int) : ScanEvent

    /** A filter was tapped (applies to the current page). */
    data class SetFilter(val filter: ScanFilter) : ScanEvent

    /** Rotate (current page, a quarter clockwise). */
    data object Rotate : ScanEvent

    /** Crop: open the editor for the current page. */
    data object Crop : ScanEvent

    /** Retake: scan the current page again. */
    data object Retake : ScanEvent

    /** "+" in the strip: scan more pages. */
    data object AddPages : ScanEvent

    /** Delete the current page. */
    data object Delete : ScanEvent

    /** Reorder: open the reorder sheet. */
    data object OpenReorder : ScanEvent

    /** The reorder sheet was closed. */
    data object CloseReorder : ScanEvent

    /** A drag or TalkBack action moved a page. */
    data class Move(val from: Int, val to: Int) : ScanEvent

    /** Tap on the name. */
    data object StartRename : ScanEvent

    /** Typing in the rename field. */
    data class RenameChanged(val text: String) : ScanEvent {
        /** Hides the name. */
        override fun toString(): String = "RenameChanged"
    }

    /** Rename dialog: Save. */
    data object RenameConfirm : ScanEvent

    /** Rename dialog dismissed. */
    data object RenameDismiss : ScanEvent

    /** Page size segment. */
    data class SetPageSize(val size: PdfPageSize) : ScanEvent

    /** Quality segment. */
    data class SetQuality(val quality: ImageQuality) : ScanEvent

    /** Enables or disables the searchable output setting. */
    data class SetSearchable(val enabled: Boolean) : ScanEvent

    /** Editor: quarter turn counter-clockwise. */
    data object EditRotateLeft : ScanEvent

    /** Editor: quarter turn clockwise. */
    data object EditRotateRight : ScanEvent

    /** Editor: the crop frame moved. */
    data class EditCrop(val crop: CropRect) : ScanEvent

    /** Editor: "Reset crop". */
    data object EditResetCrop : ScanEvent

    /** Editor: Done. */
    data object EditDone : ScanEvent

    /** Editor: ✕ / back. */
    data object EditCancel : ScanEvent

    /** Back arrow / system back on Scan review. */
    data object Back : ScanEvent

    /** "Discard" in the confirmation. */
    data object DiscardConfirm : ScanEvent

    /** The confirmation was dismissed (keep scanning). */
    data object DiscardDismiss : ScanEvent

    /** A button on the E60 view. */
    data class ErrorAction(val action: UiAction) : ScanEvent

    /** Done. */
    data object Done : ScanEvent
}

/** One-off effects of the Scan flow. */
sealed interface ScanEffect {
    /** Opens Pro plans while keeping the scan in review. */
    data object OcrLocked : ScanEffect
    /** Open Google's scanner for up to [pageLimit] pages. */
    data class LaunchScanner(val pageLimit: Int) : ScanEffect

    /** Leave the flow. */
    data object Leave : ScanEffect

    /** Replace the flow with Images to PDF (E60 fallback). */
    data object OpenImagesToPdf : ScanEffect

    /** Show [message] in a snackbar. */
    data class ShowMessage(val message: UiText) : ScanEffect

    /** Hand over to Processing. */
    data class Start(val options: ToolOptions) : ScanEffect {
        /** Hides the name and URIs. */
        override fun toString(): String = "Start"
    }
}
