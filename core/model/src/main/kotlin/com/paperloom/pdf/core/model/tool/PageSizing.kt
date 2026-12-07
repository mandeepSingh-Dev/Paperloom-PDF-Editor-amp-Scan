/**
 * Serializable page sizing choices shared by the configuration screen and its PDF processors.
 */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.Serializable

/** The pages targeted by one Crop operation. */
@Serializable
enum class CropPageScope {
    /** Only the page currently previewed. */
    Current,

    /** Every page. */
    All,

    /** Odd one-based page numbers. */
    Odd,

    /** Even one-based page numbers. */
    Even;

    /**
     * Whether the zero-based [index] is targeted given the [current] preview page.
     *
     * @return true when that page should be cropped.
     */
    fun includes(index: Int, current: Int): Boolean = when (this) {
        Current -> index == current
        All -> true
        Odd -> index % 2 == 0
        Even -> index % 2 != 0
    }
}

/** The relationship between the resized sheet and existing page content. */
@Serializable
enum class ResizeContent {
    /** Scale proportionally to fit inside the margins. */
    Fit,

    /** Scale both axes independently to fill the area inside the margins. */
    Stretch,

    /** Centre content at its original physical size and clip at the margins. */
    Keep
}

/**
 * Physical output dimensions and content placement.
 *
 * @property widthMm displayed sheet width in millimetres.
 * @property heightMm displayed sheet height in millimetres.
 * @property marginMm equal inset on every side.
 * @property content content placement in the available area.
 */
@Serializable
data class ResizeSpec(val widthMm: Float, val heightMm: Float, val marginMm: Float, val content: ResizeContent) {
    /** True for a bounded sheet with a positive area inside the margins. */
    val isValid: Boolean
        get() = widthMm in MIN_MM..MAX_MM && heightMm in MIN_MM..MAX_MM &&
            marginMm.isFinite() && marginMm >= 0f && marginMm < minOf(widthMm, heightMm) / 2f

    private companion object {
        const val MIN_MM = 10f
        const val MAX_MM = 2000f
    }
}
