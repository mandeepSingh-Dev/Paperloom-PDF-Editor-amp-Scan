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
 * @property toolId the registry tool this chip opens (P7.1; `ToolRegistry.popular` has the same
 *   order), for wiring the chips to the tool flow later.
 */
enum class HomeTool(@param:StringRes val label: Int, val category: ToolCategory, val toolId: ToolId) {
    Sign(R.string.home_tool_sign, ToolCategory.Edit, ToolId.FillSign),
    Protect(R.string.home_tool_protect, ToolCategory.SecurityOptimize, ToolId.Protect),
    Split(R.string.home_tool_split, ToolCategory.MergeSplit, ToolId.Split),
    Ocr(R.string.home_tool_ocr, ToolCategory.CreateConvert, ToolId.Ocr),
    Rotate(R.string.home_tool_rotate, ToolCategory.Organize, ToolId.Rotate)
}

/**
 * A row in the Create sheet the FAB opens (placeholder until Phase 10's create & scan tools).
 *
 * @property label row text.
 * @property icon row icon.
 */
enum class CreateOption(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    Scan(R.string.home_create_scan, R.drawable.ic_home_scan),
    Images(R.string.home_create_images, R.drawable.ic_home_images),
    Blank(R.string.home_create_blank, R.drawable.ic_home_blank)
}
