/**
 * State, events and effects of the Compress screen (`feature:tools-security`, P9.1, canvas
 * `Compress`).
 *
 * The user picks a strength (Light / Balanced / Extreme, each with an estimated size) or an upload
 * limit ("Under 2 MB"). Estimates come from `CompressRepository` after the screen opens and may be
 * missing (the screen still works without them). Everything the composables show is derived here.
 */
package com.paperloom.pdf.feature.tools.security.compress

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.CompressEstimate
import com.paperloom.pdf.core.model.tool.CompressLevel
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.common.SecurityToolFile

/**
 * Everything the Compress screen shows.
 *
 * @property tool the Compress tool (group gradient).
 * @property ref the picked file. Never logged.
 * @property file name and size once read; null while loading or after a failure.
 * @property pageCount pages (0 until read).
 * @property loadError why the file can't be used (catalogue message with actions), or null.
 * @property estimate size estimates per level, or null (still estimating, or it failed).
 * @property isEstimating estimates are being worked out (sizes shimmer).
 * @property level the chosen strength (Balanced by default, as the canvas recommends).
 * @property targetMb the chosen upload limit in MB, or 0 for none.
 * @property validationError a problem shown above the button (catalogue title), or null.
 * @property shakeTrigger bumped on every failed Start.
 * @property isStarting the file is being checked before Processing.
 */
data class CompressUiState(
    val tool: Tool,
    val ref: PdfDocumentRef,
    val file: SecurityToolFile? = null,
    val pageCount: Int = 0,
    val loadError: UiMessage? = null,
    val estimate: CompressEstimate? = null,
    val isEstimating: Boolean = false,
    val level: CompressLevel = CompressLevel.Balanced,
    val targetMb: Int = 0,
    val validationError: UiText? = null,
    val shakeTrigger: Int = 0,
    val isStarting: Boolean = false
) {
    /** Name, size and page count are still being read. */
    val isLoading: Boolean get() = file == null && loadError == null

    /** True when the button may be pressed. */
    val canStart: Boolean get() = file != null && !isStarting

    /** "24 pages" on the file card. */
    val cardDetails: UiText?
        get() = if (pageCount > 0) UiText.Plural(R.plurals.security_tool_pages, pageCount, listOf(pageCount)) else null

    /** The upload limits worth offering: only those below the file's size (all if it's unknown). */
    val targets: List<Int>
        get() {
            val size = file?.sizeBytes ?: return emptyList()
            return TARGETS_MB.filter { size < 0 || it * BYTES_PER_MB < size }
        }

    /** Whether [level]'s card is drawn selected (none while an upload limit is chosen). */
    fun isSelected(level: CompressLevel): Boolean = targetMb == 0 && this.level == level

    /** "~8.4 MB", "Little saving", or null while estimating / without an estimate. */
    fun estimateText(level: CompressLevel): UiText? {
        val estimate = estimate ?: return null
        return if (estimate.isLittleSaving(level)) {
            UiText.Resource(R.string.compress_little_saving)
        } else {
            UiText.Resource(R.string.compress_estimate, listOf(UiText.FileSize(estimate.estimatedBytes(level))))
        }
    }

    /** "Compress to under 2 MB", "Compress to ~ 8.4 MB" or "Compress PDF". */
    val ctaText: UiText
        get() {
            val estimate = estimate
            return when {
                targetMb > 0 -> UiText.Resource(R.string.compress_cta_target, listOf(targetMb))

                estimate != null && !estimate.isLittleSaving(level) -> UiText.Resource(
                    R.string.compress_cta_estimate,
                    listOf(UiText.FileSize(estimate.estimatedBytes(level)))
                )

                else -> UiText.Resource(R.string.compress_cta)
            }
        }

    /**
     * The options handed to `core:pdf` CompressProcessor. With an upload limit, the level is the
     * gentlest one the estimate expects to fit (Extreme without an estimate); the processor goes
     * stronger on its own if that isn't enough.
     */
    val options: ToolOptions.Compress
        get() = if (targetMb > 0) {
            val target = targetMb * BYTES_PER_MB
            ToolOptions.Compress(level = estimate?.levelFor(target) ?: CompressLevel.Extreme, targetBytes = target)
        } else {
            ToolOptions.Compress(level = level)
        }

    /** Hides the file (ADR-007). */
    override fun toString(): String =
        "CompressUiState(pages=$pageCount, level=$level, target=$targetMb, error=${loadError?.code})"

    /** The upload-limit chips. */
    companion object {
        /** Canvas: Under 1 MB · Under 2 MB · Under 5 MB. */
        val TARGETS_MB = listOf(1, 2, 5)

        /** Decimal megabytes, like upload forms and Android's file sizes count them. */
        const val BYTES_PER_MB = 1_000_000L
    }
}

/** User actions on the Compress screen. */
sealed interface CompressEvent {
    /** A strength card (clears an upload limit). */
    data class SelectLevel(val level: CompressLevel) : CompressEvent

    /** An upload-limit chip; tapping the chosen one again clears it. */
    data class SelectTarget(val megabytes: Int) : CompressEvent

    /** A button on the load error (Retry reads the file again; the others go back to the picker). */
    data class ErrorAction(val action: UiAction) : CompressEvent

    /** The bottom button. */
    data object Start : CompressEvent
}

/** One-off effects of the Compress screen. */
sealed interface CompressEffect {
    /** Hand the job to Processing. */
    data class Start(val file: PdfDocumentRef, val options: ToolOptions.Compress) : CompressEffect {
        /** Hides the ref (ADR-007). */
        override fun toString(): String = "Start($options)"
    }

    /** Leave the screen (back to the picker) after a load error. */
    data object Back : CompressEffect
}
