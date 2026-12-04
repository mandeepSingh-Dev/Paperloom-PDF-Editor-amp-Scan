/**
 * A page's display rotation (`core:model`, P11.1 CoordinateMapper).
 *
 * PDF pages carry a `/Rotate` entry: how many degrees the page is turned **clockwise** when shown
 * (PDF 1.7 §7.7.3.3, "Rotate"). Only multiples of 90 are legal; PdfBox and some writers still hand
 * out values such as -90 or 450, so [PageRotation.of] folds any integer into one of the four
 * legal turns. Used by [PageGeometry] and, through it, by [CoordinateMapper]. Pure Kotlin.
 */
package com.paperloom.pdf.core.model.geometry

/**
 * One of the four legal page rotations.
 *
 * @property degrees clockwise turn when displayed: 0, 90, 180 or 270.
 */
enum class PageRotation(val degrees: Int) {
    /** Shown as stored. */
    None(degrees = 0),

    /** Turned a quarter clockwise: the stored top edge is on the right. */
    Clockwise90(degrees = 90),

    /** Upside down. */
    Half180(degrees = 180),

    /** Turned a quarter counter-clockwise: the stored top edge is on the left. */
    Clockwise270(degrees = 270);

    /** True at 90° and 270°: the displayed width is the stored height and vice versa. */
    val isSideways: Boolean get() = this == Clockwise90 || this == Clockwise270

    /** Companion: parsing of raw `/Rotate` values. */
    companion object {
        private const val FULL_TURN = 360
        private const val QUARTER_TURN = 90

        /**
         * The rotation for a raw `/Rotate` value.
         *
         * Negative and over-360 values are folded first (-90 → 270, 450 → 90). A value that isn't a
         * multiple of 90 is illegal in PDF; viewers (Chrome, Adobe) round it down to the previous
         * quarter turn, so this does the same rather than failing.
         *
         * @param degrees the page's `/Rotate` value as stored.
         * @return the matching rotation; never fails.
         */
        fun of(degrees: Int): PageRotation {
            val folded = (degrees % FULL_TURN + FULL_TURN) % FULL_TURN
            return entries[folded / QUARTER_TURN]
        }
    }
}
