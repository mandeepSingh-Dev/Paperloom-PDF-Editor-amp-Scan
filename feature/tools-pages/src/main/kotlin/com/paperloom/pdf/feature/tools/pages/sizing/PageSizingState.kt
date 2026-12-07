/**
 * Immutable Crop and Resize configuration state and events.
 */
package com.paperloom.pdf.feature.tools.pages.sizing

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CropPageScope
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ResizeContent
import com.paperloom.pdf.core.model.tool.ResizeSpec
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

/**
 * Preset sizes in millimetres for the Canvas Resize screen.
 *
 * @property width preset width or null for custom input.
 * @property height preset height or null for custom input.
 */
@Suppress("MagicNumber") // Physical dimensions are the paper preset data.
internal enum class ResizePaper(val width: Float?, val height: Float?) {
    A4(210f, 297f),
    Letter(215.9f, 279.4f),
    Legal(215.9f, 355.6f),
    A5(148f, 210f),
    A3(297f, 420f),
    Custom(null, null)
}

/** Which editable Resize dimension changed. */
internal enum class SizingField { Width, Height, Margin }

/**
 * Inputs for Resize.
 *
 * @property paper selected preset or custom.
 * @property width custom width in millimetres.
 * @property height custom height in millimetres.
 * @property margin text of the equal margin in millimetres.
 * @property content how the old content is placed.
 */
@Immutable
internal data class ResizeDraft(
    val paper: ResizePaper = ResizePaper.A4,
    val width: String = "210",
    val height: String = "297",
    val margin: String = "10",
    val content: ResizeContent = ResizeContent.Fit
) {
    /** Returns valid worker settings or null while an input is invalid. */
    fun options(pageCount: Int): ToolOptions.Resize? {
        val widthMm = paper.width ?: width.mm() ?: return null
        val heightMm = paper.height ?: height.mm()
        val marginMm = margin.mm()
        if (heightMm == null || marginMm == null) return null
        val spec = ResizeSpec(widthMm, heightMm, marginMm, content)
        return spec.takeIf { it.isValid }?.let { ToolOptions.Resize(pageCount, it) }
    }
}

/** Parses decimal millimetres with either the dot or a locale decimal comma. */
private fun String.mm(): Float? = trim().replace(',', '.').toFloatOrNull()

/**
 * Inputs for Crop.
 *
 * @property current zero-based preview page.
 * @property scope target pages.
 * @property rect fraction of the page retained.
 * @property auto automatically detects each targeted page on export.
 * @property detecting a preview detection is running.
 */
@Immutable
internal data class CropDraft(
    val current: Int = 0,
    val scope: CropPageScope = CropPageScope.All,
    val rect: CropRect = CropRect.Full,
    val auto: Boolean = false,
    val detecting: Boolean = false
) {
    /** Number of pages selected by this scope. */
    fun count(pages: Int): Int = when (scope) {
        CropPageScope.Current -> pages.coerceAtMost(1)
        CropPageScope.All -> pages
        CropPageScope.Odd -> pages / 2 + pages % 2
        CropPageScope.Even -> pages / 2
    }
}

/**
 * Configure screen state.
 *
 * @property tool active sizing tool.
 * @property ref the private file reference.
 * @property file display information loaded by the repositories.
 * @property geometries page bounds in display order.
 * @property loadError catalogue error for an unreadable document.
 * @property message catalogue or validation message shown below controls.
 * @property crop crop draft.
 * @property resize resize draft.
 */
@Immutable
internal data class PageSizingState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: PagesToolFile? = null,
    val geometries: List<PageGeometry> = emptyList(),
    val loadError: UiMessage? = null,
    val message: UiText? = null,
    val crop: CropDraft = CropDraft(),
    val resize: ResizeDraft = ResizeDraft()
) {
    /** Number of pages in the loaded geometry snapshot. */
    val count: Int get() = geometries.size

    /** Valid options for continuing the current tool. */
    val options: ToolOptions?
        get() = when {
            file == null || count == 0 -> null
            tool.id == ToolId.Resize -> resize.options(count)
            crop.detecting || crop.count(count) == 0 || (!crop.auto && crop.rect.isFull) -> null
            else -> ToolOptions.Crop(count, crop.current, crop.scope, crop.rect, crop.auto)
        }
}

/** All sizing screen interactions. */
internal sealed interface SizingEvent {
    /** Preview page at [index]. */
    data class Page(val index: Int) : SizingEvent

    /** Apply to [scope]. */
    data class Scope(val scope: CropPageScope) : SizingEvent

    /** Drag the frame to [bounds] and switch to manual crop. */
    data class Bounds(val bounds: CropRect) : SizingEvent

    /** Restore the complete CropBox. */
    data object Reset : SizingEvent

    /** Detect the visible content on the preview page. */
    data object Detect : SizingEvent

    /** Resize to [paper]. */
    data class Paper(val paper: ResizePaper) : SizingEvent

    /** Change content layout to [mode]. */
    data class Content(val mode: ResizeContent) : SizingEvent

    /** Change input [field] to [value]. */
    data class Number(val field: SizingField, val value: String) : SizingEvent

    /** Dispatch the catalogue error [action]. */
    data class Error(val action: UiAction) : SizingEvent

    /** Start the validated job. */
    data object Start : SizingEvent
}

/** Navigation effects from sizing screens. */
internal sealed interface SizingEffect {
    /** Return to the picker. */
    data object Back : SizingEffect

    /** Queue [options] for processing. */
    data class Run(val options: ToolOptions) : SizingEffect
}
