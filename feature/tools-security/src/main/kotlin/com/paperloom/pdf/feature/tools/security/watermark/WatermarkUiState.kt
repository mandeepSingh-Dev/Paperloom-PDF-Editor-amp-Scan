/**
 * State, events and effects of the Watermark screen (`feature:tools-security`, P12.4, session 12D, canvas
 * `Watermark`).
 *
 * The user picks Text (a preset chip — Confidential / Draft / Copy / Sample — or their own words) or Image (a
 * picture from the Photo Picker), then opacity, angle, position, "Repeat across page" and "Behind page content".
 * The live preview at the top draws exactly these choices on the file's pages with `core:model` `WatermarkLayout`,
 * the same placement `core:pdf` `WatermarkProcessor` uses. Everything the composables show is derived here.
 */
package com.paperloom.pdf.feature.tools.security.watermark

import androidx.annotation.StringRes
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.WatermarkLayout
import com.paperloom.pdf.core.model.tool.WatermarkPosition
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.common.SecurityToolFile
import kotlin.math.roundToInt

/** Text or picture (the canvas's Text / Image switch). */
enum class WatermarkKind {
    /** Words: a preset or the user's own. */
    Text,

    /** A picture from the Photo Picker. */
    Image
}

/**
 * The canvas's text chips.
 *
 * @property labelRes the chip label ("Confidential").
 * @property stampRes the words written on the page ("CONFIDENTIAL").
 */
enum class WatermarkPreset(@param:StringRes val labelRes: Int, @param:StringRes val stampRes: Int) {
    /** The default. */
    Confidential(R.string.watermark_preset_confidential, R.string.watermark_stamp_confidential),

    /** "DRAFT". */
    Draft(R.string.watermark_preset_draft, R.string.watermark_stamp_draft),

    /** "COPY". */
    Copy(R.string.watermark_preset_copy, R.string.watermark_stamp_copy),

    /** "SAMPLE". */
    Sample(R.string.watermark_preset_sample, R.string.watermark_stamp_sample)
}

/**
 * Everything the Watermark screen shows.
 *
 * @property tool the Watermark tool (group gradient).
 * @property ref the picked file. Never logged.
 * @property file name and size once read; null while loading or after a failure.
 * @property pageSizes every page's shown size (empty until read); the preview pages and the button's count.
 * @property loadError why the file can't be used (catalogue message with actions), or null.
 * @property kind Text or Image.
 * @property preset the chosen text chip, or null when the user's own words ([customText]) are used.
 * @property customText the user's own words (blank until typed). User content: never logged.
 * @property customDraft the text in the "Your own text" dialog while it is open, or null when closed.
 * @property imageUri the picked picture, or null. Never logged.
 * @property opacity 0.1–1 (canvas: 32 %).
 * @property angle degrees clockwise, one of [WatermarkLayout.ANGLES].
 * @property position where a single copy goes.
 * @property tile "Repeat across page".
 * @property behind "Behind page content".
 * @property validationError a problem shown above the button (e.g. no picture yet), or null.
 * @property shakeTrigger bumped on every failed Start.
 * @property isStarting the file is being checked before Processing.
 */
data class WatermarkUiState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: SecurityToolFile? = null,
    val pageSizes: List<PageSize> = emptyList(),
    val loadError: UiMessage? = null,
    val kind: WatermarkKind = WatermarkKind.Text,
    val preset: WatermarkPreset? = WatermarkPreset.Confidential,
    val customText: String = "",
    val customDraft: String? = null,
    val imageUri: String? = null,
    val opacity: Float = WatermarkLayout.DEFAULT_OPACITY,
    val angle: Int = WatermarkLayout.ANGLE_RISING,
    val position: WatermarkPosition = WatermarkPosition.Center,
    val tile: Boolean = false,
    val behind: Boolean = false,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0,
    val isStarting: Boolean = false
) {
    /** The file or its pages are still being read. */
    val isLoading: Boolean get() = (file == null || pageSizes.isEmpty()) && loadError == null

    /** Pages in the file (0 until read). */
    val pageCount: Int get() = pageSizes.size

    /** True when the button may be pressed (a missing picture is reported on press, with a shake). */
    val canStart: Boolean get() = !isLoading && loadError == null && !isStarting

    /** The picture to preview, or null (Text chosen, or nothing picked yet). */
    val previewImage: String? get() = if (kind == WatermarkKind.Image) imageUri else null

    /** "Add to all 8 pages". */
    val ctaText: UiText get() = UiText.Plural(R.plurals.watermark_cta, pageCount, listOf(pageCount))

    /** "32%" next to the Opacity slider. */
    val opacityText: UiText
        get() = UiText.Resource(R.string.watermark_percent, listOf((opacity * PERCENT).roundToInt()))

    /** The Custom chip's label: the user's words once typed, "Custom…" before. */
    val customLabel: UiText
        get() = if (customText.isBlank()) UiText.Resource(R.string.watermark_custom) else UiText.Raw(customText)

    /**
     * The options handed to `core:pdf` WatermarkProcessor.
     *
     * @param presetText the chosen preset's words, resolved from [WatermarkPreset.stampRes] by the screen.
     * @param colorArgb the theme's watermark ink as ARGB.
     */
    fun options(presetText: String, colorArgb: Int): ToolOptions.Watermark = ToolOptions.Watermark(
        text = if (preset == null) customText.trim() else presetText,
        imageUri = previewImage,
        opacity = opacity,
        angle = angle,
        position = position,
        tile = tile,
        behind = behind,
        colorArgb = colorArgb
    )

    /** Hides the file, the text and the picture (ADR-007). */
    override fun toString(): String =
        "WatermarkUiState(pages=$pageCount, kind=$kind, preset=$preset, image=${imageUri != null}, " +
            "opacity=$opacity, angle=$angle, $position, tile=$tile, behind=$behind, error=${loadError?.code})"

    /** Constants. */
    private companion object {
        const val PERCENT = 100
    }
}

/** User actions on the Watermark screen. */
sealed interface WatermarkEvent {

    /** The Text / Image switch (Image with no picture yet opens the Photo Picker). */
    data class SelectKind(val kind: WatermarkKind) : WatermarkEvent

    /** "Choose picture" / "Change picture". */
    data object PickImage : WatermarkEvent

    /**
     * The Photo Picker's answer.
     *
     * @property uri the picture, or null when the user backed out. Never logged.
     */
    data class ImagePicked(val uri: String?) : WatermarkEvent {
        /** Hides the URI (ADR-007). */
        override fun toString(): String = "ImagePicked(${uri != null})"
    }

    /** A button on the load error (Retry reads the file again; the others go back to the picker). */
    data class ErrorAction(val action: UiAction) : WatermarkEvent

    /**
     * The bottom button.
     *
     * @property presetText the chosen preset's words, resolved by the screen (the ViewModel has no resources).
     */
    data class Start(val presetText: String) : WatermarkEvent
}

/** The text chips and the "Your own text" dialog. */
sealed interface WatermarkTextEvent : WatermarkEvent {

    /** A preset chip. */
    data class SelectPreset(val preset: WatermarkPreset) : WatermarkTextEvent

    /** The Custom chip: opens the dialog with the current words. */
    data object OpenCustom : WatermarkTextEvent

    /** Typing in the dialog. */
    data class CustomDraftChange(val text: String) : WatermarkTextEvent {
        /** Hides the text (ADR-007). */
        override fun toString(): String = "CustomDraftChange(${text.length})"
    }

    /** The dialog's "Use text". */
    data object ConfirmCustom : WatermarkTextEvent

    /** The dialog was closed without using the text. */
    data object DismissCustom : WatermarkTextEvent
}

/** The look: opacity, angle, position, tiling and layer. */
sealed interface WatermarkLookEvent : WatermarkEvent {

    /** The Opacity slider. */
    data class SetOpacity(val opacity: Float) : WatermarkLookEvent

    /** An angle chip. */
    data class SelectAngle(val angle: Int) : WatermarkLookEvent

    /** A cell of the position grid. */
    data class SelectPosition(val position: WatermarkPosition) : WatermarkLookEvent

    /** "Repeat across page". */
    data class SetTile(val tile: Boolean) : WatermarkLookEvent

    /** "Behind page content". */
    data class SetBehind(val behind: Boolean) : WatermarkLookEvent
}

/** One-off effects of the Watermark screen. */
sealed interface WatermarkEffect {

    /** Hand the job to Processing. */
    data class Start(val file: PdfDocumentRef, val options: ToolOptions.Watermark) : WatermarkEffect {
        /** Hides the ref (ADR-007). */
        override fun toString(): String = "Start($options)"
    }

    /** Open the Photo Picker (images only). */
    data object PickImage : WatermarkEffect

    /** Leave the screen (back to the picker) after a load error. */
    data object Back : WatermarkEffect
}
