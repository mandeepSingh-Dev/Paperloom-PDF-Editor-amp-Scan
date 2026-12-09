/**
 * Fixed lists the Home tab shows (`feature:home`, P5.4): the greeting by time of day, the four
 * quick actions, the popular tool chips and the Create sheet options.
 *
 * Popular tools are a static list until the tool registry exists (Phase 7, P7.1); then Home reads
 * the registry instead. Labels and icons are resources so `HomeViewModel` stays free of `Context`.
 */
package com.paperloom.pdf.feature.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.theme.QuickAction
import com.paperloom.pdf.core.ui.theme.ToolCategory
import com.paperloom.pdf.core.ui.R as UiR

/**
 * The greeting above "Your documents".
 *
 * @property label the greeting text.
 */
enum class Greeting(@param:StringRes val label: Int) {
    Morning(R.string.home_greeting_morning),
    Afternoon(R.string.home_greeting_afternoon),
    Evening(R.string.home_greeting_evening);

    /** Picks a greeting for a clock hour. */
    companion object {
        private const val AFTERNOON_FROM = 12
        private const val EVENING_FROM = 17
        private const val MORNING_FROM = 5

        /**
         * @param hour 0–23 in the user's time zone.
         * @return morning 05–11, afternoon 12–16, evening 17–04.
         */
        fun forHour(hour: Int): Greeting = when (hour) {
            in MORNING_FROM until AFTERNOON_FROM -> Morning
            in AFTERNOON_FROM until EVENING_FROM -> Afternoon
            else -> Evening
        }
    }
}

/** Label of a Home quick action (the tile gradient comes from `PaperloomTheme.gradients`). */
@get:StringRes
internal val QuickAction.label: Int
    get() = when (this) {
        QuickAction.Scan -> R.string.home_quick_scan
        QuickAction.Images -> R.string.home_quick_images
        QuickAction.Merge -> R.string.home_quick_merge
        QuickAction.Compress -> R.string.home_quick_compress
    }

/** Stroke icon of a Home quick action (canvas `Main`). */
@get:DrawableRes
internal val QuickAction.icon: Int
    get() = when (this) {
        QuickAction.Scan -> R.drawable.ic_home_scan
        QuickAction.Images -> R.drawable.ic_home_images
        QuickAction.Merge -> R.drawable.ic_home_merge
        QuickAction.Compress -> R.drawable.ic_home_compress
    }

/**
 * A popular-tool chip under the Recent card (canvas `Main`).
 *
 * @property label chip text.
 * @property category tool group; its colour fills the chip's dot (the canvas uses one-off dot
 *   colours; the group colours keep Home in step with the Tools hub).
 * @property toolId the registry tool opened from a Home chip or tile.
 */
enum class HomeTool(@param:StringRes val label: Int, val category: ToolCategory, val toolId: ToolId) {
    Sign(R.string.home_tool_sign, ToolCategory.Edit, ToolId.FillSign),
    Protect(R.string.home_tool_protect, ToolCategory.SecurityOptimize, ToolId.Protect),
    Split(R.string.home_tool_split, ToolCategory.MergeSplit, ToolId.Split),
    Ocr(R.string.home_tool_ocr, ToolCategory.CreateConvert, ToolId.Ocr),
    Rotate(R.string.home_tool_rotate, ToolCategory.Organize, ToolId.Rotate),
    Organize(UiR.string.tool_organize, ToolCategory.Organize, ToolId.Organize),
    ExtractPages(R.string.home_tool_extract_pages, ToolCategory.MergeSplit, ToolId.ExtractPages),
    Annotate(UiR.string.tool_annotate, ToolCategory.Edit, ToolId.Annotate)
}

/** Additional Home tiles for common editing workflows. */
internal val homeEditingTools = listOf(HomeTool.Sign, HomeTool.Split, HomeTool.Organize)

/** Secondary Home shortcuts shown below Recent. */
internal val homeChipTools = listOf(HomeTool.Protect, HomeTool.Ocr, HomeTool.ExtractPages, HomeTool.Annotate)

/**
 * A row in the Create sheet the FAB opens (P10.2, canvas `CreateSheet` "Create PDF").
 *
 * @property label row title.
 * @property subtitle the grey line under it ("Use your camera").
 * @property icon white stroke icon on the gradient square.
 * @property toolId the registry tool the row opens, or null for Import (opens a PDF in the viewer).
 * @property quickAction gradient source when the canvas reuses a Home quick-action colour, else null.
 * @property category gradient source otherwise (the canvas colours match the tool groups).
 */
enum class CreateOption(
    @param:StringRes val label: Int,
    @param:StringRes val subtitle: Int,
    @param:DrawableRes val icon: Int,
    val toolId: ToolId?,
    val quickAction: QuickAction? = null,
    val category: ToolCategory = ToolCategory.CreateConvert
) {
    Scan(
        R.string.home_create_scan,
        R.string.home_create_scan_subtitle,
        R.drawable.ic_home_scan,
        ToolId.Scan,
        quickAction = QuickAction.Scan
    ),
    Images(
        R.string.home_create_images,
        R.string.home_create_images_subtitle,
        R.drawable.ic_home_images,
        ToolId.ImagesToPdf,
        category = ToolCategory.CreateConvert
    ),

    /** Phase 18: the row shows "coming soon" until Text to PDF is built. */
    Text(
        R.string.home_create_text,
        R.string.home_create_text_subtitle,
        UiR.drawable.ic_tool_text,
        ToolId.TextToPdf,
        category = ToolCategory.MergeSplit
    ),
    Blank(
        R.string.home_create_blank,
        R.string.home_create_blank_subtitle,
        R.drawable.ic_home_blank,
        ToolId.BlankPdf,
        category = ToolCategory.Edit
    ),
    Import(
        R.string.home_create_import,
        R.string.home_create_import_subtitle,
        UiR.drawable.ic_folder,
        toolId = null,
        category = ToolCategory.SecurityOptimize
    )
}

/** The registry tool a Home quick action opens (P10: Scan and Images to PDF are built). */
internal val QuickAction.toolId: ToolId
    get() = when (this) {
        QuickAction.Scan -> ToolId.Scan
        QuickAction.Images -> ToolId.ImagesToPdf
        QuickAction.Merge -> ToolId.Merge
        QuickAction.Compress -> ToolId.Compress
    }
