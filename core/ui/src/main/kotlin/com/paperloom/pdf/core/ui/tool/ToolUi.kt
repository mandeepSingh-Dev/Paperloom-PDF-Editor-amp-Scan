/**
 * How tools look (`core:ui`, P7.1): names, icons and colours for the pure-Kotlin tool model.
 *
 * `core:model` knows *what* a tool is ([ToolId], [ToolGroup], `ToolRegistry`); this file says how
 * it is shown, so every screen (Tools hub P7.2, Home, file picker P7.3, `ToolScaffold` P7.4) uses
 * the same words, icons and gradients:
 * - [ToolGroup.category] → the theme's [ToolCategory] (1:1, same names), which owns the section
 *   bar, tile tint and gradient (`PaperloomTheme.gradients.forCategory / tintFor`).
 * - [ToolId.labelRes] / [ToolId.iconRes] → string and stroke icon (canvas `Tools` paths where the
 *   canvas has the tool; a shared icon for related tools otherwise).
 * - [ToolGroup.labelRes] → section title; [FileRejection.labelRes] → the picker's grey reason line.
 * - [stepText] / [ToolStep.labelRes] → Processing texts (P7.5), shared by the Processing screen and
 *   the progress notification (`core:work`).
 *
 * Tables are maps rather than `when` blocks so 40 tools don't make one huge branchy function.
 */
package com.paperloom.pdf.core.ui.tool

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.tool.FileRejection
import com.paperloom.pdf.core.model.tool.ToolGroup
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.model.tool.ToolStep
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory

/** The theme colour family of a tool group. */
val ToolGroup.category: ToolCategory
    get() = when (this) {
        ToolGroup.Organize -> ToolCategory.Organize
        ToolGroup.MergeSplit -> ToolCategory.MergeSplit
        ToolGroup.SecurityOptimize -> ToolCategory.SecurityOptimize
        ToolGroup.CreateConvert -> ToolCategory.CreateConvert
        ToolGroup.Edit -> ToolCategory.Edit
    }

/** Section title of a tool group (Tools hub, canvas `Tools`). */
@get:StringRes
val ToolGroup.labelRes: Int
    get() = when (this) {
        ToolGroup.Organize -> R.string.tool_group_organize
        ToolGroup.MergeSplit -> R.string.tool_group_merge_split
        ToolGroup.SecurityOptimize -> R.string.tool_group_security_optimize
        ToolGroup.CreateConvert -> R.string.tool_group_create_convert
        ToolGroup.Edit -> R.string.tool_group_edit
    }

/** The tool group's gradient from the current theme (header glow, CTA, order badges). */
val ToolGroup.gradient: GradientPair
    @Composable @ReadOnlyComposable
    get() = PaperloomTheme.gradients.forCategory(category)

/** Display name of a tool ("Merge", "Fill & Sign"). */
@get:StringRes
val ToolId.labelRes: Int
    get() = ToolVisuals[this]?.label ?: R.string.tool_organize

/** Stroke icon of a tool; tint it with the group's ink (`tintFor(category).ink`). */
@get:DrawableRes
val ToolId.iconRes: Int
    get() = ToolVisuals[this]?.icon ?: R.drawable.ic_tool_organize

/** The picker's grey reason line for a file the tool can't use. */
@get:StringRes
val FileRejection.labelRes: Int
    get() = when (this) {
        FileRejection.NotProtected -> R.string.tool_reject_not_protected
        FileRejection.AlreadyProtected -> R.string.tool_reject_already_protected
        FileRejection.Unreadable -> R.string.tool_reject_unreadable
    }

/** Name and icon of one tool. */
private data class ToolVisual(@param:StringRes val label: Int, @param:DrawableRes val icon: Int)

/** Every tool's name and icon. A missing entry falls back to Organize's (never expected). */
private val ToolVisuals: Map<ToolId, ToolVisual> = mapOf(
    ToolId.Organize to ToolVisual(R.string.tool_organize, R.drawable.ic_tool_organize),
    ToolId.Rotate to ToolVisual(R.string.tool_rotate, R.drawable.ic_tool_rotate),
    ToolId.Crop to ToolVisual(R.string.tool_crop, R.drawable.ic_tool_crop),
    ToolId.Resize to ToolVisual(R.string.tool_resize, R.drawable.ic_tool_resize),
    ToolId.Nup to ToolVisual(R.string.tool_nup, R.drawable.ic_tool_nup),
    ToolId.InsertPages to ToolVisual(R.string.tool_insert_pages, R.drawable.ic_tool_add_page),
    ToolId.Merge to ToolVisual(R.string.tool_merge, R.drawable.ic_tool_merge),
    ToolId.Split to ToolVisual(R.string.tool_split, R.drawable.ic_tool_split),
    ToolId.ExtractPages to ToolVisual(R.string.tool_extract_pages, R.drawable.ic_tool_extract),
    ToolId.OddEven to ToolVisual(R.string.tool_odd_even, R.drawable.ic_tool_odd_even),
    ToolId.Protect to ToolVisual(R.string.tool_protect, R.drawable.ic_tool_protect),
    ToolId.Unlock to ToolVisual(R.string.tool_unlock, R.drawable.ic_tool_unlock),
    ToolId.Compress to ToolVisual(R.string.tool_compress, R.drawable.ic_tool_compress),
    ToolId.DigitalSignature to ToolVisual(R.string.tool_digital_signature, R.drawable.ic_tool_digital_id),
    ToolId.Permissions to ToolVisual(R.string.tool_permissions, R.drawable.ic_tool_protect),
    ToolId.Grayscale to ToolVisual(R.string.tool_grayscale, R.drawable.ic_tool_grayscale),
    ToolId.CleanUp to ToolVisual(R.string.tool_clean_up, R.drawable.ic_tool_clean),
    ToolId.Scan to ToolVisual(R.string.tool_scan, R.drawable.ic_tool_scan),
    ToolId.Ocr to ToolVisual(R.string.tool_ocr, R.drawable.ic_tool_ocr),
    ToolId.ImagesToPdf to ToolVisual(R.string.tool_images_to_pdf, R.drawable.ic_tool_image),
    ToolId.TextToPdf to ToolVisual(R.string.tool_text_to_pdf, R.drawable.ic_tool_text),
    ToolId.BlankPdf to ToolVisual(R.string.tool_blank_pdf, R.drawable.ic_tool_add_page),
    ToolId.PdfToImages to ToolVisual(R.string.tool_pdf_to_images, R.drawable.ic_tool_image),
    ToolId.PdfToText to ToolVisual(R.string.tool_pdf_to_text, R.drawable.ic_tool_text),
    ToolId.Translate to ToolVisual(R.string.tool_translate, R.drawable.ic_tool_translate),
    ToolId.Watermark to ToolVisual(R.string.tool_watermark, R.drawable.ic_tool_watermark),
    ToolId.ExtractImages to ToolVisual(R.string.tool_extract_images, R.drawable.ic_tool_image),
    ToolId.Annotate to ToolVisual(R.string.tool_annotate, R.drawable.ic_tool_edit),
    ToolId.FillSign to ToolVisual(R.string.tool_fill_sign, R.drawable.ic_tool_sign),
    ToolId.FormFill to ToolVisual(R.string.tool_form_fill, R.drawable.ic_tool_form),
    ToolId.PageNumbers to ToolVisual(R.string.tool_page_numbers, R.drawable.ic_tool_number),
    ToolId.HeaderFooter to ToolVisual(R.string.tool_header_footer, R.drawable.ic_tool_text),
    ToolId.Bates to ToolVisual(R.string.tool_bates, R.drawable.ic_tool_number),
    ToolId.AddLink to ToolVisual(R.string.tool_add_link, R.drawable.ic_tool_link),
    ToolId.Metadata to ToolVisual(R.string.tool_metadata, R.drawable.ic_tool_info),
    ToolId.Bookmarks to ToolVisual(R.string.tool_bookmarks, R.drawable.ic_tool_bookmark),
    ToolId.WordCount to ToolVisual(R.string.tool_word_count, R.drawable.ic_tool_text),
    ToolId.DocumentInfo to ToolVisual(R.string.tool_document_info, R.drawable.ic_tool_info),
    // Developer tools (session 7B, debug menu only).
    ToolId.CopyPdf to ToolVisual(R.string.tool_copy_pdf, R.drawable.ic_tool_extract),
    ToolId.CopyPdfFails to ToolVisual(R.string.tool_copy_pdf_fails, R.drawable.ic_tool_extract)
)

/**
 * The line under the Processing title and the progress notification's text (P7.5):
 * "Waiting to start…" (null = not started yet), "Reading your file…", "Working on page 7 of 24"
 * (or "Working on it…" when pages aren't counted), "Saving file…".
 */
val ToolProgress?.stepText: UiText
    get() = when {
        this == null -> UiText.Resource(R.string.tool_step_queued)
        step == ToolStep.Reading -> UiText.Resource(R.string.tool_step_reading)
        step == ToolStep.Saving -> UiText.Resource(R.string.tool_step_saving)
        pageCount > 0 && page > 0 -> UiText.Resource(R.string.tool_step_processing_page, listOf(page, pageCount))
        else -> UiText.Resource(R.string.tool_step_processing)
    }

/** Label of a step in the Processing screen's step list ("Read file", "Work on pages", "Save file"). */
@get:StringRes
val ToolStep.labelRes: Int
    get() = when (this) {
        ToolStep.Reading -> R.string.tool_step_label_read
        ToolStep.Processing -> R.string.tool_step_label_process
        ToolStep.Saving -> R.string.tool_step_label_save
    }
