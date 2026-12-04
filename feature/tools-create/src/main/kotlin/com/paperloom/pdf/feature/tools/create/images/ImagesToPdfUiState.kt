/**
 * State, events and effects of the Images to PDF screen (`feature:tools-create`, P10.1, canvas
 * `ImagesToPdf`).
 *
 * A grid of picked pictures in page order (drag to reorder, ✕ to remove, tap to crop / rotate),
 * three settings (Page size, Margin, Quality) and the "Create PDF" button with a summary line
 * ("5 images · 5 pages · about 3.4 MB"). The pictures come from the Android Photo Picker (no
 * storage permission); their URIs and edits become a `ToolOptions.ImagesToPdf`.
 */
package com.paperloom.pdf.feature.tools.create.images

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.ImageQuality
import com.paperloom.pdf.core.model.tool.PageMargin
import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.feature.tools.create.R
import com.paperloom.pdf.feature.tools.create.common.PictureEdit
import com.paperloom.pdf.feature.tools.create.common.PictureItem
import com.paperloom.pdf.feature.tools.create.common.pages

/**
 * Everything the Images to PDF screen shows.
 *
 * @property tool the Images to PDF tool (group gradient).
 * @property pictures the pictures in page order.
 * @property sizes known sizes in bytes by picture key (for the estimate); missing = not read yet.
 * @property pageSize Fit image / A4 / Letter (canvas default: A4).
 * @property margin None / Small / Large (canvas default: Small; not used for Fit image).
 * @property quality Original / Balanced / Small (canvas default: Balanced).
 * @property editing the picture open in the crop / rotate editor, or null.
 * @property isStarting "Create PDF" was pressed and the hand-over is in progress.
 */
@Immutable
data class ImagesToPdfUiState(
    val tool: Tool,
    val pictures: List<PictureItem> = emptyList(),
    val sizes: Map<Long, Long> = emptyMap(),
    val pageSize: PdfPageSize = PdfPageSize.A4,
    val margin: PageMargin = PageMargin.Small,
    val quality: ImageQuality = ImageQuality.Balanced,
    val editing: PictureEdit? = null,
    val isStarting: Boolean = false
) {
    /** True while more pictures may be added. */
    val canAddMore: Boolean get() = pictures.size < ImagePage.MAX_PAGES

    /** How many more pictures fit. */
    val remaining: Int get() = (ImagePage.MAX_PAGES - pictures.size).coerceAtLeast(0)

    /** Margins only apply to A4 / Letter pages. */
    val marginEnabled: Boolean get() = pageSize != PdfPageSize.FitImage

    /** True when the button may be pressed. */
    val canStart: Boolean get() = pictures.isNotEmpty() && !isStarting

    /** Why the button is off. */
    val disabledReason: UiText?
        get() = if (pictures.isEmpty()) UiText.Resource(R.string.images_add_first) else null

    /** The button text: "Create PDF". */
    val ctaText: UiText get() = UiText.Resource(R.string.images_cta)

    /**
     * "5 images · 5 pages · about 3.4 MB" (the size once every picture's size is known); null with
     * no pictures.
     */
    val summary: UiText?
        get() {
            if (pictures.isEmpty()) return null
            val count = UiText.Plural(R.plurals.images_count, pictures.size, listOf(pictures.size))
            val pagesText = UiText.Plural(R.plurals.images_pages, pictures.size, listOf(pictures.size))
            val estimate = estimatedBytes
                ?: return UiText.Resource(R.string.images_summary_two, listOf(count, pagesText))
            return UiText.Resource(R.string.images_summary, listOf(count, pagesText, UiText.FileSize(estimate)))
        }

    /**
     * A rough output size: each picture's file size times a factor for the chosen quality (the
     * processor re-encodes at a capped size; typical phone photos shrink to about these shares).
     * Null until every size is known.
     */
    private val estimatedBytes: Long?
        get() {
            if (pictures.any { it.key !in sizes }) return null
            val factor = when (quality) {
                ImageQuality.Original -> ORIGINAL_SHARE
                ImageQuality.Balanced -> BALANCED_SHARE
                ImageQuality.Small -> SMALL_SHARE
            }
            return (pictures.sumOf { sizes[it.key] ?: 0L } * factor).toLong()
        }

    /** What Processing gets. */
    val options: ToolOptions.ImagesToPdf
        get() = ToolOptions.ImagesToPdf(
            images = pictures.pages,
            pageSize = pageSize,
            margin = margin,
            quality = quality
        )

    /** Never prints URIs (ADR-007). */
    override fun toString(): String =
        "ImagesToPdfUiState(${pictures.size} pictures, $pageSize, $margin, $quality, editing=${editing != null})"

    private companion object {
        const val ORIGINAL_SHARE = 0.9
        const val BALANCED_SHARE = 0.35
        const val SMALL_SHARE = 0.15
    }
}

/** User actions on the Images to PDF screen. */
sealed interface ImagesToPdfEvent {
    /** The Photo Picker returned [uris] (possibly empty when cancelled). */
    data class PicturesPicked(val uris: List<String>) : ImagesToPdfEvent {
        /** Hides the URIs. */
        override fun toString(): String = "PicturesPicked(${uris.size})"
    }

    /** The "Add" tile. */
    data object AddPictures : ImagesToPdfEvent

    /** ✕ on a tile. */
    data class Remove(val key: Long) : ImagesToPdfEvent

    /** A drag (or a TalkBack "Move earlier / later") moved a picture. */
    data class Move(val from: Int, val to: Int) : ImagesToPdfEvent

    /** A tile was tapped: open the editor. */
    data class Edit(val key: Long) : ImagesToPdfEvent

    /** Editor: quarter turn counter-clockwise. */
    data object EditRotateLeft : ImagesToPdfEvent

    /** Editor: quarter turn clockwise. */
    data object EditRotateRight : ImagesToPdfEvent

    /** Editor: the crop frame moved. */
    data class EditCrop(val crop: CropRect) : ImagesToPdfEvent

    /** Editor: "Reset crop". */
    data object EditResetCrop : ImagesToPdfEvent

    /** Editor: Done (keep). */
    data object EditDone : ImagesToPdfEvent

    /** Editor: ✕ / back (drop). */
    data object EditCancel : ImagesToPdfEvent

    /** Page size segment. */
    data class SetPageSize(val size: PdfPageSize) : ImagesToPdfEvent

    /** Margin segment. */
    data class SetMargin(val margin: PageMargin) : ImagesToPdfEvent

    /** Quality segment. */
    data class SetQuality(val quality: ImageQuality) : ImagesToPdfEvent

    /** "Create PDF". */
    data object Start : ImagesToPdfEvent
}

/** One-off effects of the Images to PDF screen. */
sealed interface ImagesToPdfEffect {
    /**
     * Open the Photo Picker (images only, multi-select up to `ImagePage.MAX_PAGES`; the ViewModel
     * drops whatever no longer fits and says so).
     */
    data object OpenPhotoPicker : ImagesToPdfEffect

    /** Show [message] in a snackbar. */
    data class ShowMessage(val message: UiText) : ImagesToPdfEffect

    /** Hand over to Processing. */
    data class Start(val options: ToolOptions) : ImagesToPdfEffect {
        /** Hides the URIs. */
        override fun toString(): String = "Start"
    }
}
