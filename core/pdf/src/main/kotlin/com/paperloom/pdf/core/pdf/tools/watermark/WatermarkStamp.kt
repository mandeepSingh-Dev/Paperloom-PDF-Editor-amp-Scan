/**
 * Draws a watermark onto PDF pages (`core:pdf`, `tools/watermark/`, P12.4 Watermark, session 12D).
 *
 * Used by `WatermarkProcessor`, one instance per document, on the IO dispatcher. Each page gets one extra content
 * stream: appended (over the content) or prepended (behind it), wrapped in `q … Q` so nothing leaks into the page's
 * own drawing. Placement comes from `core:model` [WatermarkLayout], the same code the screen's live preview uses, in
 * the page **as shown** (crop box after the page's `/Rotate`, y down). The stream first maps that shown space onto
 * PDF user space ([shownToUser]), so a watermark reads upright on rotated pages too, then draws each copy at its
 * centre turned by the chosen angle. Opacity is an `ExtGState` (`/ca` and `/CA`; `/ca` also covers images).
 *
 * Text is Helvetica-Bold, one of the 14 standard fonts (nothing embedded): Latin only in v1 (BUILD_PLAN §9.6), so
 * characters WinAnsi can't encode are written as "?". Pictures are embedded once per document and reused on every
 * page. Nothing here logs (ADR-007: the text is user content).
 */
package com.paperloom.pdf.core.pdf.tools.watermark

import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.WatermarkLayout
import com.paperloom.pdf.core.model.tool.WatermarkPoint
import com.paperloom.pdf.core.model.tool.WatermarkSize
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import java.io.IOException
import kotlin.math.PI

/**
 * Stamps one document's pages with the same watermark.
 *
 * @param document the document being changed.
 * @param options what to stamp and how ([ToolOptions.Watermark]).
 * @param image the embedded picture for a picture watermark, or null for text.
 */
internal class WatermarkStamp(
    private val document: PDDocument,
    private val options: ToolOptions.Watermark,
    private val image: PDImageXObject?
) {
    private val font = PDType1Font.HELVETICA_BOLD

    /** The text as the standard font can write it. */
    private val text: String = latinText(options.text)

    /** Text width at size 1. */
    private val widthPerUnit: Float = font.getStringWidth(text) / GLYPH_UNITS

    /** Height of capital letters at size 1, to centre the text on its anchor (Helvetica-Bold: 0.718). */
    private val capHeight: Float = (font.fontDescriptor?.capHeight ?: DEFAULT_CAP_HEIGHT) / GLYPH_UNITS

    /** The chosen opacity for fills (text, pictures) and strokes. */
    private val opacity = PDExtendedGraphicsState().apply {
        nonStrokingAlphaConstant = options.opacity
        strokingAlphaConstant = options.opacity
    }

    /** True when there is something to draw. */
    val isEmpty: Boolean get() = image == null && text.isBlank()

    /**
     * Adds the watermark to [page].
     *
     * @throws IOException when PdfBox can't write the content stream (mapped by the processor's `pdfCatching`).
     */
    fun apply(page: PDPage) {
        val box = page.cropBox
        val rotation = (page.rotation % FULL_TURN + FULL_TURN) % FULL_TURN
        val quarterTurned = rotation == QUARTER_TURN || rotation == THREE_QUARTER_TURN
        val shown = if (quarterTurned) WatermarkSize(box.height, box.width) else WatermarkSize(box.width, box.height)
        val mark = markSize(shown)
        val centres = WatermarkLayout.centres(shown, mark, options.position, options.angle, options.tile)
        val mode = if (options.behind) PDPageContentStream.AppendMode.PREPEND else PDPageContentStream.AppendMode.APPEND
        PDPageContentStream(document, page, mode, true, true).use { stream ->
            stream.saveGraphicsState()
            stream.setGraphicsStateParameters(opacity)
            stream.transform(shownToUser(box, rotation, shown))
            if (image == null) stream.setNonStrokingColor(red(), green(), blue())
            centres.forEach { centre -> draw(stream, centre, shown, mark) }
            stream.restoreGraphicsState()
        }
    }

    /** The unrotated size of one copy: the picture's box, or the text's width × its size (the height is the size). */
    private fun markSize(shown: WatermarkSize): WatermarkSize {
        val picture = image
        return if (picture != null) {
            WatermarkLayout.imageSize(shown, picture.width.toFloat() / picture.height.coerceAtLeast(1))
        } else {
            val size = WatermarkLayout.textSize(shown, widthPerUnit)
            WatermarkSize(widthPerUnit * size, size)
        }
    }

    /**
     * Draws one copy centred on [centre], turned by the angle. The layout is y-down and clockwise; PDF space is y-up
     * and counter-clockwise, so y is flipped and the angle negated.
     */
    private fun draw(stream: PDPageContentStream, centre: WatermarkPoint, shown: WatermarkSize, mark: WatermarkSize) {
        stream.saveGraphicsState()
        stream.transform(Matrix.getTranslateInstance(centre.x, shown.height - centre.y))
        stream.transform(Matrix.getRotateInstance(-options.angle * PI / HALF_TURN_DEGREES, 0f, 0f))
        val picture = image
        if (picture != null) {
            stream.drawImage(picture, -mark.width / 2f, -mark.height / 2f, mark.width, mark.height)
        } else {
            stream.beginText()
            stream.setFont(font, mark.height)
            stream.newLineAtOffset(-mark.width / 2f, -capHeight * mark.height / 2f)
            stream.showText(text)
            stream.endText()
        }
        stream.restoreGraphicsState()
    }

    /**
     * The matrix from the shown page (origin bottom-left of what the reader sees, y up) to PDF user space, for a crop
     * [box] shown turned clockwise by [rotation]. Worked out per quarter turn: at 90°, the shown top-left corner is
     * the box's bottom-left and moving right on screen is moving up in the file, so x_user = llx + H − y and
     * y_user = lly + x (H = shown height = box width). The other turns follow the same way.
     */
    private fun shownToUser(box: PDRectangle, rotation: Int, shown: WatermarkSize): Matrix {
        val left = box.lowerLeftX
        val bottom = box.lowerLeftY
        return when (rotation) {
            QUARTER_TURN -> Matrix(0f, 1f, -1f, 0f, left + shown.height, bottom)
            HALF_TURN -> Matrix(-1f, 0f, 0f, -1f, left + shown.width, bottom + shown.height)
            THREE_QUARTER_TURN -> Matrix(0f, -1f, 1f, 0f, left, bottom + shown.width)
            else -> Matrix(1f, 0f, 0f, 1f, left, bottom)
        }
    }

    /** Red part of the text colour, 0–1. */
    private fun red(): Float = (options.colorArgb shr RED_SHIFT and CHANNEL) / CHANNEL_MAX

    /** Green part of the text colour, 0–1. */
    private fun green(): Float = (options.colorArgb shr GREEN_SHIFT and CHANNEL) / CHANNEL_MAX

    /** Blue part of the text colour, 0–1. */
    private fun blue(): Float = (options.colorArgb and CHANNEL) / CHANNEL_MAX

    /**
     * [raw] on one line, trimmed, at most [WatermarkLayout.MAX_TEXT_LENGTH] characters, with every character
     * Helvetica (WinAnsi) can't encode replaced by "?".
     */
    private fun latinText(raw: String): String {
        val line = raw.replace('\n', ' ').trim().take(WatermarkLayout.MAX_TEXT_LENGTH)
        val result = StringBuilder(line.length)
        var index = 0
        while (index < line.length) {
            val codePoint = line.codePointAt(index)
            index += Character.charCount(codePoint)
            val piece = String(Character.toChars(codePoint))
            result.append(if (canEncode(piece)) piece else REPLACEMENT)
        }
        return result.toString()
    }

    /** True when the standard font can write [piece]. */
    private fun canEncode(piece: String): Boolean = try {
        font.encode(piece)
        true
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: IOException) {
        false
    }

    /** Constants. */
    private companion object {
        /** Font widths and heights are in 1/1000 of the font size. */
        const val GLYPH_UNITS = 1000f

        /** Helvetica-Bold's cap height, if the font descriptor is missing. */
        const val DEFAULT_CAP_HEIGHT = 718f

        const val FULL_TURN = 360
        const val QUARTER_TURN = 90
        const val HALF_TURN = 180
        const val THREE_QUARTER_TURN = 270
        const val HALF_TURN_DEGREES = 180.0

        const val RED_SHIFT = 16
        const val GREEN_SHIFT = 8
        const val CHANNEL = 0xFF
        const val CHANNEL_MAX = 255f

        /** Written for a character the font can't encode. */
        const val REPLACEMENT = "?"
    }
}
