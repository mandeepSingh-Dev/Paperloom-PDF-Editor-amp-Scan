/**
 * The PDF annotation dictionary for each annotation kind (`core:pdf`, P11.5 annotation writer).
 *
 * The appearance stream decides what viewers draw; the dictionary says what the annotation *is*, so other apps
 * list, edit and print it correctly: `/Subtype` (Ink, Square, Circle, Line, Highlight, Underline, StrikeOut,
 * FreeText, Text, Stamp — the mapping in `core:model` `AnnotationStyle.kt`), the colour, the geometry other apps use
 * to regenerate or edit it (`/InkList`, `/L`, `/QuadPoints`, all in PDF space via the page's `PageGeometry`), the
 * text as `/Contents`, and the Print flag so annotations print like they show. `/NM` is `paperloom-<id>` so a later
 * version can recognise its own annotations.
 *
 * Used by `PdfBoxAnnotationWriterRepository`, which then sets `/Rect` and the appearance. Pure building, no I/O.
 */
package com.paperloom.pdf.core.pdf.annotation.write

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.MarkupKind
import com.paperloom.pdf.core.model.annotation.ShapeKind
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDDeviceRGB
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLine
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationRubberStamp
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationSquareCircle
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationTextMarkup
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDBorderStyleDictionary
import java.util.Calendar
import java.util.Locale

/**
 * A new annotation dictionary for [annotation] (no `/Rect` or appearance yet).
 *
 * @param geometry the page's crop box and rotation, for PDF-space geometry.
 * @param stampLabel the label of a stamp (its `/Contents`); ignored for other kinds.
 * @param namePrefix start of its `/NM` name (P11.6: [annotationNamePrefix] of the editing session); the
 *   annotation's id follows it.
 * @return the dictionary.
 */
internal fun newPdfAnnotation(
    annotation: Annotation,
    geometry: PageGeometry,
    stampLabel: String,
    namePrefix: String = annotationNamePrefix(null)
): PDAnnotation {
    val pdf = when (annotation) {
        is Annotation.Ink -> inkAnnotation(annotation, geometry)

        is Annotation.Shape -> shapeAnnotation(annotation, geometry)

        is Annotation.TextMarkup -> markupAnnotation(annotation, geometry)

        is Annotation.FreeText -> freeTextAnnotation(annotation)

        is Annotation.StickyNote -> PDAnnotationText().apply {
            name = PDAnnotationText.NAME_NOTE
            contents = annotation.text
        }

        is Annotation.Stamp -> PDAnnotationRubberStamp().apply {
            name = stampName(annotation.kind)
            contents = stampLabel
        }

        is Annotation.Image -> PDAnnotationRubberStamp().apply { name = PICTURE_STAMP_NAME }
    }
    pdf.color = rgb(annotation.colorArgb)
    pdf.isPrinted = true
    pdf.annotationName = namePrefix + annotation.id.value
    pdf.setModifiedDate(Calendar.getInstance())
    (pdf as? PDAnnotationMarkup)?.creationDate = Calendar.getInstance()
    return pdf
}

/** `/Ink` with `/InkList` (one PDF-space polyline per stroke) and `/BS` width. */
private fun inkAnnotation(ink: Annotation.Ink, geometry: PageGeometry): PDAnnotationMarkup =
    PDAnnotationMarkup().apply {
        cosObject.setName(COSName.SUBTYPE, PDAnnotationMarkup.SUB_TYPE_INK)
        setInkList(ink.strokes.map { stroke -> pdfCoordinates(stroke, geometry) }.toTypedArray())
        borderStyle = border(ink.widthPt)
        // No /CA: the opacity is inside the appearance (an ExtGState). Some viewers apply /CA on top of the
        // appearance and others don't, so setting both would make highlighter ink lighter in some viewers.
    }

/** `/Square`, `/Circle` or `/Line` (an arrow is a line with an open arrow at its end). */
private fun shapeAnnotation(shape: Annotation.Shape, geometry: PageGeometry): PDAnnotationMarkup = when (shape.kind) {
    ShapeKind.Rectangle, ShapeKind.Ellipse -> {
        val subtype = if (shape.kind == ShapeKind.Rectangle) {
            PDAnnotationSquareCircle.SUB_TYPE_SQUARE
        } else {
            PDAnnotationSquareCircle.SUB_TYPE_CIRCLE
        }
        PDAnnotationSquareCircle(subtype).apply { borderStyle = border(shape.widthPt) }
    }

    ShapeKind.Line, ShapeKind.Arrow -> PDAnnotationLine().apply {
        line = pdfCoordinates(listOf(shape.start, shape.end), geometry)
        if (shape.kind == ShapeKind.Arrow) endPointEndingStyle = PDAnnotationLine.LE_OPEN_ARROW
        borderStyle = border(shape.widthPt)
    }
}

/**
 * `/Highlight`, `/Underline` or `/StrikeOut` with one quadrilateral per line. Corners go in the order viewers expect
 * (upper-left, upper-right, lower-left, lower-right **as the text reads**), so they are taken on the displayed page
 * and then mapped: on a rotated page the quad turns with the text.
 */
private fun markupAnnotation(markup: Annotation.TextMarkup, geometry: PageGeometry): PDAnnotationTextMarkup {
    val subtype = when (markup.kind) {
        MarkupKind.Highlight -> PDAnnotationTextMarkup.SUB_TYPE_HIGHLIGHT
        MarkupKind.Underline -> PDAnnotationTextMarkup.SUB_TYPE_UNDERLINE
        MarkupKind.StrikeOut -> PDAnnotationTextMarkup.SUB_TYPE_STRIKEOUT
    }
    return PDAnnotationTextMarkup(subtype).apply {
        quadPoints = markup.lines.flatMap { line -> pdfCoordinates(line.quadCorners(), geometry).toList() }
            .toFloatArray()
        // Highlight opacity lives in the appearance only, for the same reason as ink (no /CA).
    }
}

/**
 * `/FreeText` with the text as `/Contents`, no border, and a `/DA` (required for FreeText) naming Helvetica at the
 * box's size and colour, which apps that re-layout the text use.
 */
private fun freeTextAnnotation(text: Annotation.FreeText): PDAnnotationMarkup = PDAnnotationMarkup().apply {
    cosObject.setName(COSName.SUBTYPE, PDAnnotationMarkup.SUB_TYPE_FREETEXT)
    contents = text.text
    borderStyle = border(0f)
    val (red, green, blue) = rgb(text.colorArgb).components.toList()
    // Locale.US: PDF numbers always use a dot, whatever the phone's language.
    defaultAppearance = String.format(Locale.US, "/Helv %.2f Tf %.3f %.3f %.3f rg", text.fontSizePt, red, green, blue)
}

/** The standard stamp name closest to each Paperloom stamp (other apps show it in their stamp lists). */
private fun stampName(kind: StampKind): String = when (kind) {
    StampKind.Approved -> PDAnnotationRubberStamp.NAME_APPROVED
    StampKind.Rejected -> PDAnnotationRubberStamp.NAME_NOT_APPROVED
    StampKind.Draft -> PDAnnotationRubberStamp.NAME_DRAFT
    StampKind.Confidential -> PDAnnotationRubberStamp.NAME_CONFIDENTIAL
    StampKind.Void -> PDAnnotationRubberStamp.NAME_EXPIRED
    StampKind.Paid, StampKind.Received, StampKind.Date, StampKind.DateTime, StampKind.Custom ->
        PDAnnotationRubberStamp.NAME_AS_IS
}

/** A solid border of [widthPt] (`/BS`), which apps use when they redraw the annotation themselves. */
private fun border(widthPt: Float): PDBorderStyleDictionary = PDBorderStyleDictionary().apply {
    width = widthPt
    style = PDBorderStyleDictionary.STYLE_SOLID
}

/** [argb] as a DeviceRGB colour (alpha ignored). */
private fun rgb(argb: Int): PDColor = PDColor(
    floatArrayOf(
        ((argb shr RED_SHIFT) and CHANNEL_MASK) / CHANNEL_MAX,
        ((argb shr GREEN_SHIFT) and CHANNEL_MASK) / CHANNEL_MAX,
        (argb and CHANNEL_MASK) / CHANNEL_MAX
    ),
    PDDeviceRGB.INSTANCE
)

/** [points] mapped to PDF space as a flat `x1 y1 x2 y2 …` array. */
private fun pdfCoordinates(points: List<PagePoint>, geometry: PageGeometry): FloatArray {
    val coordinates = FloatArray(points.size * 2)
    points.forEachIndexed { index, point ->
        val pdf = geometry.toPdf(point)
        coordinates[index * 2] = pdf.x
        coordinates[index * 2 + 1] = pdf.y
    }
    return coordinates
}

/** Upper-left, upper-right, lower-left, lower-right of this displayed-page rectangle (the `/QuadPoints` order). */
private fun PageRect.quadCorners(): List<PagePoint> =
    listOf(PagePoint(left, top), PagePoint(right, top), PagePoint(left, bottom), PagePoint(right, bottom))

/** `/NM` prefix of every annotation Paperloom writes. */
private const val NAME_PREFIX = "paperloom-"

/**
 * Start of the `/NM` name of every annotation one Annotate session writes (P11.6): `paperloom-<tag>-`, or the
 * P11.5 `paperloom-` without a tag. A later save of the same session removes the annotations whose name starts
 * with it before writing again, so saving twice never doubles them.
 *
 * @param sessionTag the session's tag, or null.
 * @return the prefix.
 */
internal fun annotationNamePrefix(sessionTag: String?): String =
    if (sessionTag == null) NAME_PREFIX else "$NAME_PREFIX$sessionTag-"

/** `/Name` of a picture stamp (not a standard name; viewers then simply draw the appearance). */
private const val PICTURE_STAMP_NAME = "Picture"

private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val CHANNEL_MASK = 0xFF
private const val CHANNEL_MAX = 255f
