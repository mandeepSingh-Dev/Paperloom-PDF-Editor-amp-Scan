/**
 * Page-number formats and placement shared by the configure screen and PDF writer in core:model (P12.5).
 */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.Serializable

/**
 * Formats persisted in Page Numbers jobs. Text-bearing formats use the fixed English PDF stamps
 * from the canvas, with ASCII digits and letters supported by the standard font.
 */
@Serializable
enum class PageNumberFormat {
    Number,
    Page,
    OfTotal,
    PageOfTotal,
    Dashes,
    Roman;

    /**
     * Formats a visible page label using standard PDF font characters.
     *
     * @param number the displayed number, starting at one or higher.
     * @param lastNumber the final displayed number for the “of” formats.
     * @return the text to show in preview and stamp in the PDF.
     */
    fun label(number: Long, lastNumber: Long): String = when (this) {
        Number -> number.toString()
        Page -> "Page $number"
        OfTotal -> "$number of $lastNumber"
        PageOfTotal -> "Page $number of $lastNumber"
        Dashes -> "- $number -"
        Roman -> roman(number)
    }
}

/**
 * Positions in the visible page, measured from its left edge.
 *
 * @property horizontal alignment fraction: left, centre or right.
 * @property top whether the number belongs at the top edge.
 */
@Serializable
enum class PageNumberPosition(val horizontal: Float, val top: Boolean) {
    TopLeft(0f, true),
    TopCentre(0.5f, true),
    TopRight(1f, true),
    BottomLeft(0f, false),
    BottomCentre(0.5f, false),
    BottomRight(1f, false)
}

/** Numbering limits and proportions used in both page coordinate spaces. */
object PageNumbering {
    /** Opaque canvas emerald (#047857), shared by the live preview and PDF stamp. */
    const val INK_ARGB = -16484265

    /** Highest selectable starting number. */
    const val MAX_START = 9999

    /** Inset from the visible page edges, relative to its short side. */
    const val INSET = 0.06f

    /** Font size relative to the visible page's short side. */
    const val TEXT_SIZE = 0.045f

    /** Maximum width of the label relative to the visible page. */
    const val MAX_LABEL_WIDTH = 0.8f
}

private val romanValues = listOf(
    1000 to "m", 900 to "cm", 500 to "d", 400 to "cd", 100 to "c", 90 to "xc", 50 to "l",
    40 to "xl", 10 to "x", 9 to "ix", 5 to "v", 4 to "iv", 1 to "i"
)

private const val MAX_ROMAN = 3999L

/** Uses decimal beyond the conventional Roman range to keep labels compact and legible. */
private fun roman(number: Long): String = if (number > MAX_ROMAN) {
    number.toString()
} else {
    buildString {
        var remaining = number
        romanValues.forEach { (value, letters) ->
            repeat((remaining / value).toInt()) { append(letters) }
            remaining %= value
        }
    }
}
