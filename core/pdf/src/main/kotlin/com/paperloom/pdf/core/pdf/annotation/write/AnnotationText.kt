/**
 * Text layout and text drawing for annotation appearances (`core:pdf`, P11.5 annotation writer).
 *
 * - [cleanText] / [wrapText]: turn a text box's text into lines that fit its width, the way Annotate wraps it on
 *   screen (greedy word wrap at spaces, explicit line breaks kept, a word wider than the box broken between
 *   characters). Widths come from the PDF fonts ([AnnotationFonts]), which are metric-compatible with what the
 *   screen uses closely enough that lines break in the same places in almost every case; the box clips the rest.
 * - [showRuns]: draws one line in page space. Page space has y pointing down, so each run gets the text matrix
 *   `[1 0 0 −1 x baseline]`, which flips glyphs back upright on the displayed page.
 *
 * Used by `AnnotationAppearances.kt`; blocking, call on IO. Text is user content: nothing here logs (ADR-007).
 */
package com.paperloom.pdf.core.pdf.annotation.write

import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import com.tom_roush.pdfbox.util.Matrix

/**
 * [text] ready for layout: tabs become spaces, Windows line breaks become `\n`, other control characters go.
 *
 * @return the cleaned text.
 */
internal fun cleanText(text: String): String = text
    .replace("\r\n", "\n")
    .replace('\r', '\n')
    .replace('\t', ' ')
    .filter { it == '\n' || !it.isISOControl() }

/**
 * Wraps [text] into lines no wider than [maxWidth].
 *
 * @param text cleaned text ([cleanText]); `\n` starts a new line.
 * @param maxWidth the available width in points.
 * @param measure the width of a piece of text in points.
 * @return the lines in order (an empty line for each empty paragraph).
 */
internal fun wrapText(text: String, maxWidth: Float, measure: (String) -> Float): List<String> =
    text.split('\n').flatMap { paragraph -> wrapParagraph(paragraph, maxWidth, measure) }

/**
 * Draws one line of [runs] with its baseline at ([x], [baseline]) in page space. Colour and opacity are whatever
 * the stream has set; runs that fake bold are filled and stroked.
 *
 * @param sizePt font size in points.
 */
internal fun PDPageContentStream.showRuns(runs: List<TextRun>, x: Float, baseline: Float, sizePt: Float) {
    if (runs.isEmpty()) return
    // The line width can't change inside a text object, so it is set first for any fake-bold run.
    if (runs.any { it.fakeBold }) setLineWidth(sizePt * AnnotationLook.FAKE_BOLD_STROKE_SHARE)
    beginText()
    var penX = x
    for (run in runs) {
        setFont(run.font, sizePt)
        setRenderingMode(if (run.fakeBold) RenderingMode.FILL_STROKE else RenderingMode.FILL)
        setTextMatrix(Matrix(1f, 0f, 0f, -1f, penX, baseline))
        showText(run.text)
        penX += run.font.getStringWidth(run.text) / GLYPH_UNITS * sizePt
    }
    endText()
}

/**
 * Greedy word wrap of one paragraph. A word that doesn't fit on an empty line is broken between characters
 * ([breakWord]); spaces between words are kept as single spaces, like the screen's layout.
 */
private fun wrapParagraph(paragraph: String, maxWidth: Float, measure: (String) -> Float): List<String> {
    val lines = ArrayList<String>()
    var line = ""
    for (word in paragraph.split(' ')) {
        val candidate = if (line.isEmpty()) word else "$line $word"
        when {
            measure(candidate) <= maxWidth -> line = candidate

            line.isNotEmpty() && measure(word) <= maxWidth -> {
                lines += line
                line = word
            }

            else -> {
                if (line.isNotEmpty()) lines += line
                val pieces = breakWord(word, maxWidth, measure)
                lines += pieces.dropLast(1)
                line = pieces.last()
            }
        }
    }
    lines += line
    return lines
}

/**
 * Breaks [word] into pieces no wider than [maxWidth] (each at least one character, so a box narrower than one
 * letter still makes progress). Surrogate pairs (emoji, rare scripts) are never split.
 *
 * @return at least one piece.
 */
private fun breakWord(word: String, maxWidth: Float, measure: (String) -> Float): List<String> {
    val pieces = ArrayList<String>()
    val piece = StringBuilder()
    var index = 0
    while (index < word.length) {
        val next = Character.charCount(word.codePointAt(index))
        val character = word.substring(index, index + next)
        if (piece.isNotEmpty() && measure(piece.toString() + character) > maxWidth) {
            pieces += piece.toString()
            piece.clear()
        }
        piece.append(character)
        index += next
    }
    pieces += piece.toString()
    return pieces
}

/** Font widths are in 1/1000 of the font size. */
private const val GLYPH_UNITS = 1000f
