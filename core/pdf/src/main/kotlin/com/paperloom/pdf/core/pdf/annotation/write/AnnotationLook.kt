/**
 * The look of each annotation kind in the saved PDF (`core:pdf`, P11.5 annotation writer).
 *
 * These numbers copy what Annotate draws on screen, so a saved file looks the way it looked while editing. The
 * screen side lives in `feature:annotate` (`AnnotationDrawing.kt` `ArrowHead`, `ObjectDrawing.kt` `MarkupLook`,
 * `NoteLook`, `StampLook`, `AnnotateObjects.kt` `ObjectLayout`) and `core:ui` (`PaperloomInks.HIGHLIGHTER_OPACITY`,
 * `PaperloomInks.paper`). `core:pdf` may not depend on those modules (ADR-005), so the values are repeated here:
 * **change both sides together.** Also holds the arrow-head geometry, shared by the appearance and the bounds.
 */
package com.paperloom.pdf.core.pdf.annotation.write

import com.paperloom.pdf.core.model.geometry.PagePoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Proportions and colours of written annotations (see the file header for where each one comes from). */
internal object AnnotationLook {
    /** Text markup highlights are filled at this opacity (`PaperloomInks.HIGHLIGHTER_OPACITY`). */
    const val HIGHLIGHT_OPACITY = 0.4f

    /** Underline / strikethrough thickness as a share of the text line height… */
    const val MARKUP_LINE_PER_HEIGHT = 0.08f

    /** …but at least this, in points. */
    const val MARKUP_MIN_LINE_PT = 1f

    /** Each arrow wing is this far off the shaft. */
    const val ARROW_ANGLE_DEGREES = 28.0

    /** Arrow wing length per point of line width… */
    const val ARROW_LENGTH_PER_WIDTH = 4f

    /** …but never shorter than this, in points. */
    const val ARROW_MIN_LENGTH_PT = 8f

    /** Text box inset on every side, in points (`ObjectLayout.TEXT_PADDING_PT`). */
    const val TEXT_PADDING_PT = 4f

    /** Text box line height as a multiple of the font size (`ObjectLayout.TEXT_LINE_HEIGHT`). */
    const val TEXT_LINE_HEIGHT = 1.25f

    /**
     * Font ascent and descent as shares of the font size, as Compose lays text out on screen (Roboto's: 1900 / 2048
     * and 500 / 2048 units). Used to put PDF baselines where the screen put them: Compose centres the glyphs'
     * ascent + descent inside each line box.
     */
    const val FONT_ASCENT = 0.93f

    /** See [FONT_ASCENT]. */
    const val FONT_DESCENT = 0.24f

    /** The paper colour of a note's fold and lines (`PaperloomInks.paper`: white). */
    const val PAPER_ARGB = 0xFFFFFFFF.toInt()

    /** Note icon: corner radius as a share of its side. */
    const val NOTE_CORNER_SHARE = 0.18f

    /** Note icon: folded corner size as a share of its side. */
    const val NOTE_FOLD_SHARE = 0.3f

    /** Note icon: the fold is paper at this opacity. */
    const val NOTE_FOLD_OPACITY = 0.6f

    /** Note icon: line width as a share of its side. */
    const val NOTE_LINE_SHARE = 0.07f

    /** Note icon: number of text lines drawn. */
    const val NOTE_LINES = 3

    /** Note icon: first line's y as a share of the side. */
    const val NOTE_FIRST_LINE_SHARE = 0.35f

    /** Note icon: gap between lines as a share of the side. */
    const val NOTE_LINE_GAP_SHARE = 0.18f

    /** Note icon: line inset from the left and right as a share of the side. */
    const val NOTE_INSET_SHARE = 0.2f

    /** Stamp: outline width as a share of its height… */
    const val STAMP_OUTLINE_SHARE = 0.06f

    /** …but at least this, in points. */
    const val STAMP_MIN_OUTLINE_PT = 1.5f

    /** Stamp: corner radius as a share of its height. */
    const val STAMP_CORNER_SHARE = 0.18f

    /** Stamp: faint fill opacity. */
    const val STAMP_FILL_OPACITY = 0.08f

    /** Stamp: label size as a share of its height (shrunk further when the label is too wide). */
    const val STAMP_TEXT_SHARE = 0.45f

    /** Stamp: label padding left and right as a share of its height. */
    const val STAMP_PADDING_SHARE = 0.25f

    /**
     * Stroke width of a "bold" label written with a regular TrueType font (the bundled font has no bold face), as a
     * share of the font size: filling and stroking the glyph outline thickens it about like a bold face.
     */
    const val FAKE_BOLD_STROKE_SHARE = 0.03f
}

/**
 * The two wing ends of an arrow head at [end], matching Annotate's `drawArrowHead`: each wing
 * [AnnotationLook.ARROW_ANGLE_DEGREES] off the shaft, [arrowWingLength] long. Page space (y down), like the screen.
 *
 * @param start the shaft's start.
 * @param end the tip.
 * @param widthPt the line width.
 * @return the two wing end points.
 */
internal fun arrowWings(start: PagePoint, end: PagePoint, widthPt: Float): List<PagePoint> {
    val angle = atan2(end.y - start.y, end.x - start.x)
    val length = arrowWingLength(widthPt)
    val spread = Math.toRadians(AnnotationLook.ARROW_ANGLE_DEGREES).toFloat()
    return listOf(-spread, spread).map { side ->
        PagePoint(end.x - length * cos(angle + side), end.y - length * sin(angle + side))
    }
}

/**
 * Length of an arrow wing for a line [widthPt] wide.
 *
 * @return the length in points.
 */
internal fun arrowWingLength(widthPt: Float): Float =
    max(widthPt * AnnotationLook.ARROW_LENGTH_PER_WIDTH, AnnotationLook.ARROW_MIN_LENGTH_PT)
