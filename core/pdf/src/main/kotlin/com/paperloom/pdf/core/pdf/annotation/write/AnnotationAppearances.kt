/**
 * What each annotation kind looks like inside its appearance stream (`core:pdf`, P11.5 annotation writer).
 *
 * BUILD_PLAN P11.5: annotations are written **with appearance streams**, so Chrome (PDFium), Adobe and the
 * platform renderer draw them exactly as Annotate did instead of inventing their own look. Every function draws in
 * page space as stored (see `AppearanceShapes.kt`) and copies the screen code it names (numbers in
 * [AnnotationLook]):
 * - ink: `AnnotationDrawing.drawInk` (smoothed, round caps; a highlighter at its opacity);
 * - shapes: `AnnotationDrawing.drawShape` (outline only; arrow = line + two wings);
 * - text markup, text box, note, stamp: `ObjectDrawing.kt`;
 * - picture: stretched over its rectangle, like `PhotoView` with the rectangle's own aspect ratio.
 *
 * [appearanceBounds] is the page-space box each appearance needs (the form's `/BBox`, and through the page
 * transform the annotation's `/Rect`). Blocking; call on IO.
 */
package com.paperloom.pdf.core.pdf.annotation.write

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.MarkupKind
import com.paperloom.pdf.core.model.annotation.ShapeKind
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.util.Matrix
import kotlin.math.max

/**
 * The page-space box [annotation]'s appearance draws in: its bounds, plus room for an arrow's wings, never thinner
 * than [MIN_BOX_PT] (a box with no width or height is invalid for viewers).
 *
 * @return the box in page points.
 */
internal fun appearanceBounds(annotation: Annotation): PageRect {
    val bounds = annotation.bounds
    val grow = if (annotation is Annotation.Shape && annotation.kind == ShapeKind.Arrow) {
        arrowWingLength(annotation.widthPt)
    } else {
        0f
    }
    val padX = grow + max(0f, (MIN_BOX_PT - bounds.width) / 2f)
    val padY = grow + max(0f, (MIN_BOX_PT - bounds.height) / 2f)
    return PageRect(bounds.left - padX, bounds.top - padY, bounds.right + padX, bounds.bottom + padY)
}

/**
 * Draws a freehand drawing: each stroke on its own, at the drawing's opacity (so a highlighter stroke crossing
 * another one darkens, as on screen).
 */
internal fun PDPageContentStream.drawInk(ink: Annotation.Ink) {
    setColor(ink.colorArgb)
    if (ink.opacity < 1f) setOpacity(ink.opacity)
    ink.strokes.filter { it.isNotEmpty() }.forEach { stroke -> strokeInk(stroke, ink.widthPt) }
}

/** Draws a rectangle, ellipse, line or arrow outline with round caps and joins. */
internal fun PDPageContentStream.drawShape(shape: Annotation.Shape) {
    setColor(shape.colorArgb)
    roundPen(shape.widthPt)
    val box = PageRect.spanning(shape.start, shape.end)
    when (shape.kind) {
        ShapeKind.Rectangle -> {
            addRect(box.left, box.top, box.width, box.height)
            stroke()
        }

        ShapeKind.Ellipse -> {
            addEllipse(box)
            stroke()
        }

        ShapeKind.Line -> strokeLine(shape.start, shape.end)

        ShapeKind.Arrow -> {
            strokeLine(shape.start, shape.end)
            arrowWings(shape.start, shape.end, shape.widthPt).forEach { wing -> strokeLine(shape.end, wing) }
        }
    }
}

/** Draws a highlight (filled line rectangles, see-through) or an underline / strikethrough (butt-capped lines). */
internal fun PDPageContentStream.drawMarkup(markup: Annotation.TextMarkup) {
    setColor(markup.colorArgb)
    if (markup.kind == MarkupKind.Highlight) {
        setOpacity(AnnotationLook.HIGHLIGHT_OPACITY)
        markup.lines.forEach { line -> addRect(line.left, line.top, line.width, line.height) }
        fill()
        return
    }
    setLineCapStyle(BUTT_CAP)
    for (line in markup.lines) {
        val thickness = max(line.height * AnnotationLook.MARKUP_LINE_PER_HEIGHT, AnnotationLook.MARKUP_MIN_LINE_PT)
        val y = if (markup.kind == MarkupKind.Underline) line.bottom - thickness / 2f else (line.top + line.bottom) / 2f
        setLineWidth(thickness)
        strokeLine(PagePoint(line.left, y), PagePoint(line.right, y))
    }
}

/**
 * Draws a text box: the text wrapped to the box minus its padding, clipped to the box, no border. Baselines sit
 * where Compose puts them (glyph ascent + descent centred in each line box).
 *
 * @param fonts picks a font for every character (embedding non-Latin ones).
 */
internal fun PDPageContentStream.drawFreeText(text: Annotation.FreeText, fonts: AnnotationFonts) {
    val rect = text.rect
    val size = text.fontSizePt
    val pad = AnnotationLook.TEXT_PADDING_PT
    val lineHeight = size * AnnotationLook.TEXT_LINE_HEIGHT
    val glyphHeight = size * (AnnotationLook.FONT_ASCENT + AnnotationLook.FONT_DESCENT)
    val lines = wrapText(cleanText(text.text), rect.width - 2f * pad) { fonts.width(fonts.runs(it, false), size) }
    saveGraphicsState()
    addRect(rect.left, rect.top, rect.width, rect.height)
    clip()
    setColor(text.colorArgb)
    var baseline = rect.top + pad + (lineHeight - glyphHeight) / 2f + size * AnnotationLook.FONT_ASCENT
    for (line in lines) {
        // Lines wholly below the box would be clipped anyway; stop writing them.
        if (baseline - size * AnnotationLook.FONT_ASCENT > rect.bottom) break
        showRuns(fonts.runs(line, false), rect.left + pad, baseline, size)
        baseline += lineHeight
    }
    restoreGraphicsState()
}

/** Draws the note icon: a rounded square in the colour, a paper-coloured folded corner and three paper lines. */
internal fun PDPageContentStream.drawNote(note: Annotation.StickyNote) {
    val box = note.bounds
    val side = box.width
    val fold = side * AnnotationLook.NOTE_FOLD_SHARE
    setColor(note.colorArgb)
    addRoundRect(box, side * AnnotationLook.NOTE_CORNER_SHARE)
    fill()
    saveGraphicsState()
    setColor(AnnotationLook.PAPER_ARGB)
    setOpacity(AnnotationLook.NOTE_FOLD_OPACITY)
    moveTo(box.right - fold, box.top)
    lineTo(box.right, box.top + fold)
    lineTo(box.right - fold, box.top + fold)
    closePath()
    fill()
    restoreGraphicsState()
    setColor(AnnotationLook.PAPER_ARGB)
    roundPen(side * AnnotationLook.NOTE_LINE_SHARE)
    for (row in 1..AnnotationLook.NOTE_LINES) {
        val y = box.top + side * (AnnotationLook.NOTE_FIRST_LINE_SHARE + (row - 1) * AnnotationLook.NOTE_LINE_GAP_SHARE)
        val inset = side * AnnotationLook.NOTE_INSET_SHARE
        val end = box.right - inset - if (row == AnnotationLook.NOTE_LINES) fold else 0f
        strokeLine(PagePoint(box.left + inset, y), PagePoint(end, y))
    }
}

/**
 * Draws a stamp: faint fill, rounded outline and its bold upper-case label, shrunk to fit and centred.
 *
 * @param label the stamp's label in the user's language (upper-cased here, like the screen).
 * @param fonts picks the label's font.
 */
internal fun PDPageContentStream.drawStamp(stamp: Annotation.Stamp, label: String, fonts: AnnotationFonts) {
    val rect = stamp.rect
    val outline = max(rect.height * AnnotationLook.STAMP_OUTLINE_SHARE, AnnotationLook.STAMP_MIN_OUTLINE_PT)
    val radius = rect.height * AnnotationLook.STAMP_CORNER_SHARE
    setColor(stamp.colorArgb)
    saveGraphicsState()
    setOpacity(AnnotationLook.STAMP_FILL_OPACITY)
    addRoundRect(rect, radius)
    fill()
    restoreGraphicsState()
    setLineWidth(outline)
    val half = outline / 2f
    addRoundRect(PageRect(rect.left + half, rect.top + half, rect.right - half, rect.bottom - half), radius)
    stroke()
    val wording = if (stamp.label == null) label.uppercase() else label
    val runs = fonts.runs(cleanText(wording).replace('\n', ' '), true)
    val available = rect.width - 2f * rect.height * AnnotationLook.STAMP_PADDING_SHARE
    var size = rect.height * AnnotationLook.STAMP_TEXT_SHARE
    val measured = fonts.width(runs, size)
    if (measured > available && measured > 0f) size *= available / measured
    val x = rect.left + (rect.width - fonts.width(runs, size)) / 2f
    // Centre of the line box (ascent + descent) on the stamp's centre, as Compose centres the measured label.
    val halfLineShift = size * (AnnotationLook.FONT_ASCENT - AnnotationLook.FONT_DESCENT) / 2f
    val baseline = (rect.top + rect.bottom) / 2f + halfLineShift
    showRuns(runs, x, baseline, size)
}

/**
 * Draws a picture over its rectangle. Page space is y-down, so the image's unit square is mapped with a negative
 * height: its top row lands on the rectangle's top edge and the picture stays upright.
 *
 * @param image the embedded picture.
 */
internal fun PDPageContentStream.drawPicture(picture: Annotation.Image, image: PDImageXObject) {
    val rect = picture.rect
    drawImage(image, Matrix(rect.width, 0f, 0f, -rect.height, rect.left, rect.bottom))
}

/** Smallest appearance box side, in points. */
private const val MIN_BOX_PT = 1f

/** Butt line caps (PDF value 0): underlines end exactly at the text's ends, like the screen. */
private const val BUTT_CAP = 0
