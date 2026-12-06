/**
 * How Annotate's P11.4 objects are painted (`feature:annotate`).
 *
 * `DrawScope` helpers used by `AnnotationLayer`, whose canvas is scaled so one unit is one page
 * point: every value here is page space as stored (P11.2 `Annotation`). Text is measured with a
 * density of 1, so a 14 pt font is 14 units tall whatever the phone's density and font scale (it is
 * page content, like ink). What the P11.5 writer must match:
 * - **Highlight:** each line rectangle filled with the colour at `PaperloomInks.HIGHLIGHTER_OPACITY`.
 * - **Underline / strikethrough:** a line [MarkupLook.LINE_PER_HEIGHT] of the line height thick
 *   (at least [MarkupLook.MIN_LINE_PT]) along the bottom / through the middle.
 * - **Text box:** text inset by `ObjectLayout.TEXT_PADDING_PT`, line height
 *   `ObjectLayout.TEXT_LINE_HEIGHT`, no border.
 * - **Note:** a rounded square icon in the colour with a folded corner and three lines.
 * - **Stamp:** rounded outline and bold upper-case label in the colour, label fitted to the box.
 *
 * The selection box (dashed, with corner handles) is UI, not page content: it uses theme colours
 * and keeps its on-screen size at every zoom.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.paperloom.pdf.core.domain.annotation.snapToTextLines
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.MarkupKind
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.geometry.PageRect
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * What painting P11.4 objects needs from the composition.
 *
 * @property textMeasurer measures text boxes and stamp labels.
 * @property stampLabels each stamp's printed label, from `strings.xml`.
 * @property paper the light colour of a note's fold and lines (the page's paper colour).
 */
internal class ObjectPainter(
    val textMeasurer: TextMeasurer,
    val stampLabels: Map<StampKind, String>,
    val paper: Color
)

/** Paints a text markup, text box, note or stamp; other kinds are drawn elsewhere. */
internal fun DrawScope.drawObject(annotation: Annotation, painter: ObjectPainter) {
    when (annotation) {
        is Annotation.TextMarkup -> drawMarkup(annotation.kind, annotation.lines, Color(annotation.colorArgb))
        is Annotation.FreeText -> drawFreeText(annotation, painter.textMeasurer)
        is Annotation.StickyNote -> drawNote(annotation.bounds, Color(annotation.colorArgb), painter.paper)
        is Annotation.Stamp -> drawStamp(annotation, painter)
        else -> Unit
    }
}

/**
 * Paints [kind] over [lines] (see the file header for the look).
 *
 * @param color the markup colour, opaque (highlights get their opacity here).
 */
internal fun DrawScope.drawMarkup(kind: MarkupKind, lines: List<PageRect>, color: Color) {
    for (line in lines) {
        val thickness = max(line.height * MarkupLook.LINE_PER_HEIGHT, MarkupLook.MIN_LINE_PT)
        when (kind) {
            MarkupKind.Highlight -> drawRect(
                color = color.copy(alpha = PaperloomInks.HIGHLIGHTER_OPACITY),
                topLeft = Offset(line.left, line.top),
                size = Size(line.width, line.height)
            )
            MarkupKind.Underline -> {
                val y = line.bottom - thickness / 2f
                drawLine(color, Offset(line.left, y), Offset(line.right, y), thickness, StrokeCap.Butt)
            }
            MarkupKind.StrikeOut -> {
                val y = (line.top + line.bottom) / 2f
                drawLine(color, Offset(line.left, y), Offset(line.right, y), thickness, StrokeCap.Butt)
            }
        }
    }
}

/**
 * The preview of a text markup drag: snapped to [glyphs] once they are loaded, a faint guide line
 * from start to finger until then.
 *
 * @param glyphs the page's character boxes in page points, or null while loading.
 * @param kind the markup being made.
 * @param color the active colour, opaque.
 */
internal fun DrawScope.drawMarkupPreview(
    gesture: LiveGesture.Markup,
    glyphs: List<PageRect>?,
    kind: MarkupKind,
    color: Color
) {
    if (glyphs == null) {
        val guide = color.copy(alpha = PaperloomInks.HIGHLIGHTER_OPACITY)
        drawInk(listOf(gesture.start, gesture.end), guide, MarkupLook.GUIDE_WIDTH_PT)
    } else {
        drawMarkup(kind, snapToTextLines(glyphs, gesture.start, gesture.end, gesture.reachPt), color)
    }
}

/**
 * The dashed box around each selected annotation and, when [handles], round handles at the
 * corners of the single selection. Sizes are given in screen pixels and divided by [pxPerUnit]
 * so the box looks the same at every zoom.
 *
 * @param selected the selected annotations (as previewed during a drag).
 * @param pxPerUnit screen pixels per page point (layout scale × zoom).
 * @param look stroke, dash and handle sizes in screen pixels and the theme colours.
 */
internal fun DrawScope.drawSelection(
    selected: List<Annotation>,
    handles: Boolean,
    pxPerUnit: Float,
    look: SelectionLook
) {
    val stroke = look.strokePx / pxPerUnit
    val dash = look.dashPx / pxPerUnit
    val dashed = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
    for (annotation in selected) {
        val box = annotation.bounds
        drawRect(
            color = look.color,
            topLeft = Offset(box.left - stroke, box.top - stroke),
            size = Size(box.width + 2 * stroke, box.height + 2 * stroke),
            style = dashed
        )
    }
    val only = selected.singleOrNull()?.bounds
    if (!handles || only == null) return
    val radius = look.handlePx / 2f / pxPerUnit
    for (corner in Corner.entries) {
        val point = only.pointAt(corner)
        val center = Offset(point.x, point.y)
        drawCircle(look.handleFill, radius, center)
        drawCircle(look.color, radius, center, style = Stroke(width = stroke))
    }
}

/**
 * The selection box's look, in screen pixels and theme colours (read in the composition).
 *
 * @property strokePx line width.
 * @property dashPx dash and gap length.
 * @property handlePx handle diameter.
 * @property color line and handle ring colour (the theme's primary).
 * @property handleFill handle fill (the theme's surface).
 */
internal data class SelectionLook(
    val strokePx: Float,
    val dashPx: Float,
    val handlePx: Float,
    val color: Color,
    val handleFill: Color
)

/** A text box: its text inset by the padding, wrapped to the box, clipped to it. */
private fun DrawScope.drawFreeText(annotation: Annotation.FreeText, measurer: TextMeasurer) {
    val rect = annotation.rect
    val pad = ObjectLayout.TEXT_PADDING_PT
    val inner = (rect.width - 2f * pad).roundToInt().coerceAtLeast(1)
    val style = TextStyle(
        color = Color(annotation.colorArgb),
        fontSize = annotation.fontSizePt.sp,
        lineHeight = (annotation.fontSizePt * ObjectLayout.TEXT_LINE_HEIGHT).sp
    )
    val layout = measurer.measure(
        text = annotation.text,
        style = style,
        constraints = Constraints(maxWidth = inner),
        density = POINTS
    )
    clipRect(rect.left, rect.top, rect.right, rect.bottom) {
        drawText(layout, topLeft = Offset(rect.left + pad, rect.top + pad))
    }
}

/** A note icon in [bounds]: rounded square in [color], a folded top-right corner and three lines. */
private fun DrawScope.drawNote(bounds: PageRect, color: Color, paper: Color) {
    val side = bounds.width
    val corner = side * NoteLook.CORNER_SHARE
    val fold = side * NoteLook.FOLD_SHARE
    drawRoundRect(color, Offset(bounds.left, bounds.top), Size(side, bounds.height), CornerRadius(corner))
    val foldPath = Path().apply {
        moveTo(bounds.right - fold, bounds.top)
        lineTo(bounds.right, bounds.top + fold)
        lineTo(bounds.right - fold, bounds.top + fold)
        close()
    }
    drawPath(foldPath, paper.copy(alpha = NoteLook.FOLD_OPACITY))
    val lineWidth = side * NoteLook.LINE_SHARE
    for (row in 1..NoteLook.LINES) {
        val y = bounds.top + side * (NoteLook.FIRST_LINE_SHARE + (row - 1) * NoteLook.LINE_GAP_SHARE)
        val end = bounds.right - side * NoteLook.INSET_SHARE - if (row == NoteLook.LINES) fold else 0f
        val start = Offset(bounds.left + side * NoteLook.INSET_SHARE, y)
        drawLine(paper, start, Offset(end, y), lineWidth, StrokeCap.Round)
    }
}

/** A stamp: rounded outline, faint fill and its bold upper-case label fitted inside. */
private fun DrawScope.drawStamp(annotation: Annotation.Stamp, painter: ObjectPainter) {
    val rect = annotation.rect
    val color = Color(annotation.colorArgb)
    val outline = max(rect.height * StampLook.OUTLINE_SHARE, StampLook.MIN_OUTLINE_PT)
    val radius = CornerRadius(rect.height * StampLook.CORNER_SHARE)
    drawRoundRect(
        color = color.copy(alpha = StampLook.FILL_OPACITY),
        topLeft = Offset(rect.left, rect.top),
        size = Size(rect.width, rect.height),
        cornerRadius = radius
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(rect.left + outline / 2f, rect.top + outline / 2f),
        size = Size(rect.width - outline, rect.height - outline),
        cornerRadius = radius,
        style = Stroke(width = outline)
    )
    val label = annotation.label ?: painter.stampLabels[annotation.kind].orEmpty().uppercase()
    val layout = fittedLabel(painter.textMeasurer, label, color, rect)
    drawText(
        layout,
        topLeft = Offset(
            rect.left + (rect.width - layout.size.width) / 2f,
            rect.top + (rect.height - layout.size.height) / 2f
        )
    )
}

/**
 * [label] measured at [StampLook.TEXT_SHARE] of the stamp's height, then shrunk in proportion
 * when that is wider than the stamp (minus its padding), so long labels like "CONFIDENTIAL" fit.
 */
private fun fittedLabel(measurer: TextMeasurer, label: String, color: Color, rect: PageRect): TextLayoutResult {
    val available = rect.width - 2f * rect.height * StampLook.PADDING_SHARE
    val size = (rect.height * StampLook.TEXT_SHARE).sp
    val style = TextStyle(color = color, fontWeight = FontWeight.Bold, fontSize = size)
    val first = measurer.measure(label, style, maxLines = 1, softWrap = false, density = POINTS)
    if (first.size.width <= available || first.size.width == 0) return first
    val shrunk = style.copy(fontSize = (style.fontSize.value * available / first.size.width).sp)
    return measurer.measure(label, shrunk, maxLines = 1, softWrap = false, density = POINTS)
}

/** One text unit per canvas unit (one page point): page text ignores the phone's density and font scale. */
private val POINTS = Density(density = 1f, fontScale = 1f)

/** Underline and strikethrough proportions. */
private object MarkupLook {
    /** Line thickness as a share of the text line's height… */
    const val LINE_PER_HEIGHT = 0.08f

    /** …but at least this, in points. */
    const val MIN_LINE_PT = 1f

    /** Width of the guide line drawn while the page text loads. */
    const val GUIDE_WIDTH_PT = 10f
}

/** Note icon proportions (shares of its side). */
private object NoteLook {
    const val CORNER_SHARE = 0.18f
    const val FOLD_SHARE = 0.3f
    const val FOLD_OPACITY = 0.6f
    const val LINE_SHARE = 0.07f
    const val LINES = 3
    const val FIRST_LINE_SHARE = 0.35f
    const val LINE_GAP_SHARE = 0.18f
    const val INSET_SHARE = 0.2f
}

/** Stamp proportions (shares of its height). */
private object StampLook {
    const val OUTLINE_SHARE = 0.06f
    const val MIN_OUTLINE_PT = 1.5f
    const val CORNER_SHARE = 0.18f
    const val FILL_OPACITY = 0.08f
    const val TEXT_SHARE = 0.45f
    const val PADDING_SHARE = 0.25f
}
