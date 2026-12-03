/**
 * PdfBox text extraction with character positions (`core:pdf`, P6.5 search).
 *
 * A [PDFTextStripper] that, instead of writing text, records every glyph's character and box for
 * one page at a time. Used only by `PdfBoxDocumentSearchRepository`, on the IO dispatcher inside
 * `pdfCatching`. Blocking and not thread-safe: one instance per search.
 */
package com.paperloom.pdf.core.pdf.search

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.Writer

/** Reads the text and glyph boxes of single pages. */
internal class PageTextExtractor : PDFTextStripper() {

    private val text = StringBuilder()
    private var boxes = FloatArray(INITIAL_CHARS * PageText.FLOATS_PER_BOX)
    private var pageWidth = 1f
    private var pageHeight = 1f

    init {
        // Reading order by position, so "next match" moves down the page the way people read,
        // and words split over several drawing commands come out joined.
        setSortByPosition(true)
    }

    /**
     * Extracts page [pageIndex] (zero-based) of [document].
     *
     * Boxes are fractions of the page as displayed: the crop box (what the platform renderer
     * shows), turned by the page's /Rotate. PdfBox already reports [TextPosition.getX] and
     * [TextPosition.getY] in that rotated, crop-box space with 0,0 at the top-left, so only the
     * size to divide by has to follow the rotation (width and height swap at 90° and 270°).
     *
     * @throws java.io.IOException for an unreadable page (mapped to E20 by `pdfCatching`).
     */
    fun extract(document: PDDocument, pageIndex: Int): PageText {
        text.setLength(0)
        val page = document.getPage(pageIndex)
        val crop = page.cropBox
        val rotation = (page.rotation % FULL_TURN + FULL_TURN) % FULL_TURN
        val sideways = rotation == QUARTER_TURN || rotation == THREE_QUARTER_TURN
        pageWidth = (if (sideways) crop.height else crop.width).coerceAtLeast(1f)
        pageHeight = (if (sideways) crop.width else crop.height).coerceAtLeast(1f)
        // PDFTextStripper counts pages from 1.
        setStartPage(pageIndex + 1)
        setEndPage(pageIndex + 1)
        writeText(document, DiscardWriter)
        return PageText(text.toString(), boxes.copyOf(text.length * PageText.FLOATS_PER_BOX))
    }

    /**
     * Called once per word (in reading order). The word's own text can differ from its glyphs
     * (ligatures expanded, right-to-left reordering), so the glyphs' Unicode is used instead: that
     * keeps characters and boxes one to one.
     */
    override fun writeString(string: String, textPositions: List<TextPosition>) {
        // Word and line separators go to the (discarded) writer, and paragraph breaks write none
        // at all, so a space is added before each word here.
        appendSeparator()
        for (position in textPositions) {
            val unicode = position.unicode ?: continue
            // A ligature glyph ("fi") maps to several characters: share its width between them.
            val charWidth = position.widthDirAdj / unicode.length
            unicode.forEachIndexed { i, char ->
                if (char.isWhitespace()) {
                    appendSeparator()
                } else {
                    appendGlyph(char, position, position.x + i * charWidth, charWidth)
                }
            }
        }
    }

    /** Adds one space without a box, never two in a row (queries collapse spaces the same way). */
    private fun appendSeparator() {
        if (text.isEmpty() || text.last() == ' ') return
        ensureRoom()
        boxes[text.length * PageText.FLOATS_PER_BOX] = Float.NaN
        text.append(' ')
    }

    /**
     * Adds [char] with its box. `heightDir` is roughly the x-height, which would leave ascenders
     * and capitals sticking out of the highlight, hence [HEIGHT_PADDING]. `y` is the baseline.
     */
    private fun appendGlyph(char: Char, position: TextPosition, x: Float, width: Float) {
        ensureRoom()
        val base = text.length * PageText.FLOATS_PER_BOX
        val height = position.heightDir * HEIGHT_PADDING
        boxes[base] = (x / pageWidth).coerceIn(0f, 1f)
        boxes[base + 1] = ((position.y - height) / pageHeight).coerceIn(0f, 1f)
        boxes[base + 2] = ((x + width) / pageWidth).coerceIn(0f, 1f)
        boxes[base + 3] = (position.y / pageHeight).coerceIn(0f, 1f)
        text.append(char)
    }

    private fun ensureRoom() {
        val needed = (text.length + 1) * PageText.FLOATS_PER_BOX
        if (needed > boxes.size) boxes = boxes.copyOf(maxOf(needed, boxes.size * 2))
    }

    /** The stripper insists on a writer; this one drops everything. */
    private object DiscardWriter : Writer() {
        override fun write(cbuf: CharArray, off: Int, len: Int) = Unit

        override fun flush() = Unit

        override fun close() = Unit
    }

    private companion object {
        const val INITIAL_CHARS = 4096
        const val FULL_TURN = 360
        const val QUARTER_TURN = 90
        const val THREE_QUARTER_TURN = 270

        /** Extra height over `heightDir` so capitals and ascenders sit inside the highlight. */
        const val HEIGHT_PADDING = 1.35f
    }
}
