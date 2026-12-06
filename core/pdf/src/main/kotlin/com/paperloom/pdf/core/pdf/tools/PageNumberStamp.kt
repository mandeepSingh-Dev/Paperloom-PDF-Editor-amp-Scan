/**
 * Stamps a page number into the visible crop box in core:pdf (P12.5).
 */
package com.paperloom.pdf.core.pdf.tools

import com.paperloom.pdf.core.model.tool.PageNumberPosition
import com.paperloom.pdf.core.model.tool.PageNumbering
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.IOException

private const val FULL_TURN = 360
private const val QUARTER_TURN = 90
private const val THREE_QUARTER_TURN = 270
private const val GLYPH_UNITS = 1000f
private const val CAP_HEIGHT = 0.718f
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val BLUE_SHIFT = 0
private const val COLOR_CHANNEL = 0xFF
private const val CHANNEL_MAX = 255f

private fun inkChannel(shift: Int): Float = (PageNumbering.INK_ARGB ushr shift and COLOR_CHANNEL) / CHANNEL_MAX

/**
 * Appends [label] upright over the content of [page] in [document].
 *
 * @param document the scratch document being modified.
 * @param page target PDF page.
 * @param label formatted ASCII text.
 * @param position alignment in the page as seen by the reader.
 * @throws IOException if the PDF content stream cannot be written (mapped by the tool runner).
 */
internal fun stampPageNumber(document: PDDocument, page: PDPage, label: String, position: PageNumberPosition) {
    val box = page.cropBox
    val rotation = (page.rotation % FULL_TURN + FULL_TURN) % FULL_TURN
    val sideways = rotation == QUARTER_TURN || rotation == THREE_QUARTER_TURN
    val width = if (sideways) box.height else box.width
    val height = if (sideways) box.width else box.height
    val shortSide = minOf(width, height)
    val inset = shortSide * PageNumbering.INSET
    val font = PDType1Font.HELVETICA_BOLD
    val widthPerUnit = font.getStringWidth(label) / GLYPH_UNITS
    val size = minOf(shortSide * PageNumbering.TEXT_SIZE, width * PageNumbering.MAX_LABEL_WIDTH / widthPerUnit)
    val x = inset + (width - inset - inset - size * widthPerUnit) * position.horizontal
    val y = if (position.top) height - inset - size * CAP_HEIGHT else inset
    PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
        stream.saveGraphicsState()
        stream.transform(shownToUser(box, rotation, width, height))
        stream.setNonStrokingColor(inkChannel(RED_SHIFT), inkChannel(GREEN_SHIFT), inkChannel(BLUE_SHIFT))
        stream.beginText()
        stream.setFont(font, size)
        stream.newLineAtOffset(x, y)
        stream.showText(label)
        stream.endText()
        stream.restoreGraphicsState()
    }
}
