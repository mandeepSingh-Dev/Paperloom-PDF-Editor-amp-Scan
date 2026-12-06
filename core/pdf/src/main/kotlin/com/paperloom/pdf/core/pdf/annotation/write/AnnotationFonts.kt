/**
 * Fonts for text boxes and stamp labels in the saved PDF (`core:pdf`, P11.5 annotation writer).
 *
 * BUILD_PLAN P11.5: "embedded TTF for non-basic Latin". One instance per save, closed after `PDDocument.save`
 * (subsets are built during the save, so the fonts must stay open until then). For each line of text:
 * 1. Text Helvetica can encode (WinAnsi: basic and Western European Latin) uses Helvetica / Helvetica-Bold, one of
 *    the 14 standard fonts every viewer has, so nothing is embedded.
 * 2. Anything else is split into runs by font: **Liberation Sans** (bundled with PdfBox-Android, metric-compatible
 *    with Arial; covers Latin, Greek and Cyrillic) first, then, for characters it lacks, the first TrueType font in
 *    the phone's `/system/fonts` that has the character (Noto fonts first; for example Devanagari or Gurmukhi).
 *    These are embedded as subsets (`PDType0Font`, only the glyphs used).
 * 3. A character no font has is written as "?" (the annotation's `/Contents` still holds the real text).
 *
 * Limits (v1): PdfBox does no text shaping, so scripts that join or reorder letters (Arabic, the conjuncts of Indic
 * scripts) are written letter by letter, and right-to-left text is written left to right. CJK fonts on Android are
 * OpenType/CFF collections, which PdfBox can't embed, so CJK characters fall back to "?" unless the phone has a
 * TrueType CJK font. Colour emoji fonts are skipped (no outlines). Nothing here logs (ADR-007: text is user content).
 */
package com.paperloom.pdf.core.pdf.annotation.write

import com.tom_roush.fontbox.ttf.TTFParser
import com.tom_roush.fontbox.ttf.TrueTypeFont
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import java.io.Closeable
import java.io.File
import java.io.IOException

/**
 * One piece of a line written in one font.
 *
 * @property font the font.
 * @property text the characters (no line breaks).
 * @property fakeBold true when bold was asked for but the font has no bold face: fill and stroke the glyphs.
 */
internal data class TextRun(val font: PDFont, val text: String, val fakeBold: Boolean)

/**
 * Picks and embeds fonts for one save.
 *
 * @param document the document being written; embedded fonts are added to it.
 * @param systemFontsDir where to look for fallback TrueType fonts (the phone's `/system/fonts`).
 * @param preferredFont optional embedded font to try before device fonts.
 */
internal class AnnotationFonts(
    private val document: PDDocument,
    private val systemFontsDir: File = File(SYSTEM_FONTS_DIR),
    private val preferredFont: PDFont? = null
) : Closeable {

    /** Every parsed TrueType font still open; closed in [close] after the save. */
    private val opened = ArrayList<TrueTypeFont>()

    /** Liberation Sans once loaded; null until first needed. */
    private var bundled: EmbeddedFont? = null

    /** True once loading Liberation Sans failed, so it isn't tried again. */
    private var bundledFailed = false

    /** System fonts loaded so far, in the order they were found useful. */
    private val fallbacks = ArrayList<EmbeddedFont>()

    /** System font files not yet looked at (lazily listed, best candidates first). */
    private val candidates: ArrayDeque<File> by lazy { ArrayDeque(listCandidates()) }

    /** Characters no font had, so they are not searched for again. */
    private val missing = HashSet<Int>()

    /**
     * Splits [line] into runs, each in a font that has its characters.
     *
     * @param line one line of text, no line breaks.
     * @param bold true for a bold label (Helvetica-Bold, or a stroked regular face).
     * @return the runs in order; empty for an empty line.
     */
    fun runs(line: String, bold: Boolean): List<TextRun> {
        val standard = if (bold) PDType1Font.HELVETICA_BOLD else PDType1Font.HELVETICA
        return when {
            line.isEmpty() -> emptyList()
            canEncode(standard, line) -> listOf(TextRun(standard, line, fakeBold = false))
            else -> splitRuns(line, standard, bold)
        }
    }

    /**
     * Width of [runs] at [sizePt].
     *
     * @return the width in points.
     */
    fun width(runs: List<TextRun>, sizePt: Float): Float =
        runs.fold(0f) { total, run -> total + run.font.getStringWidth(run.text) / GLYPH_UNITS * sizePt }

    /**
     * Splits [line] (which Helvetica can't fully encode) into runs of embedded fonts, one character at a time; a
     * character no font has becomes "?" in Liberation Sans (or in [standard] if even that can't be read).
     */
    private fun splitRuns(line: String, standard: PDFont, bold: Boolean): List<TextRun> {
        val runs = ArrayList<TextRun>()
        var font: PDFont? = null
        val text = StringBuilder()
        var index = 0
        while (index < line.length) {
            val codePoint = line.codePointAt(index)
            index += Character.charCount(codePoint)
            val found = fontFor(codePoint)
            val chosen = found ?: bundledFont()?.font ?: standard
            val piece = if (found != null) String(Character.toChars(codePoint)) else REPLACEMENT
            val current = font
            if (current != null && chosen != current && text.isNotEmpty()) {
                runs += TextRun(current, text.toString(), fakeBold = bold && current !is PDType1Font)
                text.clear()
            }
            font = chosen
            text.append(piece)
        }
        val last = font
        if (last != null && text.isNotEmpty()) runs += TextRun(last, text.toString(), bold && last !is PDType1Font)
        return runs
    }

    /** Closes every parsed TrueType font. Call after the document is saved. */
    override fun close() {
        opened.forEach { font -> runCatching { font.close() } }
        opened.clear()
    }

    /** The first embedded font that has [codePoint], loading Liberation Sans or a system font when needed. */
    private fun fontFor(codePoint: Int): PDFont? {
        preferredFont?.let { font ->
            if (canEncode(font, String(Character.toChars(codePoint)))) return font
        }
        val found = if (codePoint in missing) {
            null
        } else {
            bundledFont()?.takeIf { it.has(codePoint) }
                ?: fallbacks.firstOrNull { it.has(codePoint) }
                ?: loadFallbackFor(codePoint)
        }
        if (found == null) missing += codePoint
        return found?.font
    }

    /** Liberation Sans from PdfBox-Android's assets, loaded once; null if it can't be read. */
    private fun bundledFont(): EmbeddedFont? {
        if (bundled == null && !bundledFailed) {
            bundled = try {
                val ttf = PDFBoxResourceLoader.getStream(BUNDLED_FONT_PATH).use { TTFParser().parse(it) }
                embed(ttf)
            } catch (_: IOException) {
                null
            }
            bundledFailed = bundled == null
        }
        return bundled
    }

    /**
     * Looks through the system fonts not yet tried for one that has [codePoint]. A font that doesn't have it (or
     * can't be read or embedded) is closed and never tried again in this save, so each file is parsed at most once.
     */
    private fun loadFallbackFor(codePoint: Int): EmbeddedFont? {
        while (candidates.isNotEmpty()) {
            val ttf = parseOrNull(candidates.removeFirst()) ?: continue
            val font = if (ttf.hasGlyph(codePoint)) {
                embed(ttf)
            } else {
                runCatching { ttf.close() }
                null
            }
            if (font != null) {
                fallbacks += font
                return font
            }
        }
        return null
    }

    /** Parses [file], or null when it isn't a TrueType font PdfBox can read. */
    private fun parseOrNull(file: File): TrueTypeFont? = try {
        TTFParser().parse(file)
    } catch (_: IOException) {
        null
    }

    /**
     * Embeds [ttf] as a subset; null (and closed) when the font forbids embedding or can't be embedded.
     */
    private fun embed(ttf: TrueTypeFont): EmbeddedFont? = try {
        EmbeddedFont(ttf, PDType0Font.load(document, ttf, true)).also { opened += ttf }
    } catch (_: IOException) {
        runCatching { ttf.close() }
        null
    }

    /** `.ttf` files in the system fonts folder, Noto first, colour emoji left out. */
    private fun listCandidates(): List<File> =
        systemFontsDir.listFiles { file -> file.isFile && file.name.endsWith(TTF_EXTENSION, ignoreCase = true) }
            .orEmpty()
            .filterNot { it.name.contains(EMOJI, ignoreCase = true) }
            .sortedWith(compareBy<File> { !it.name.startsWith(NOTO) }.thenBy { it.name })

    /**
     * A TrueType font and its embedded PDF form.
     *
     * @property ttf the parsed font (its cmap answers "has this character?").
     * @property font the embedded subset font used in content streams.
     */
    private class EmbeddedFont(val ttf: TrueTypeFont, val font: PDType0Font) {

        /** True when the font has a glyph for [codePoint]. */
        fun has(codePoint: Int): Boolean = ttf.hasGlyph(codePoint)
    }

    /** Companion: paths and limits. */
    private companion object {
        const val SYSTEM_FONTS_DIR = "/system/fonts"

        /** Liberation Sans inside PdfBox-Android's assets. */
        const val BUNDLED_FONT_PATH = "com/tom_roush/pdfbox/resources/ttf/LiberationSans-Regular.ttf"

        const val TTF_EXTENSION = ".ttf"
        const val NOTO = "Noto"
        const val EMOJI = "Emoji"

        /** Font widths are in 1/1000 of the font size. */
        const val GLYPH_UNITS = 1000f

        /** Written for a character no font has. */
        const val REPLACEMENT = "?"
    }
}

/** True when this font's Unicode cmap maps [codePoint] to a real glyph (glyph 0 is "missing"). */
private fun TrueTypeFont.hasGlyph(codePoint: Int): Boolean = try {
    (unicodeCmapLookup?.getGlyphId(codePoint) ?: 0) != 0
} catch (_: IOException) {
    false
}

/** True when [font] (a simple standard font) can encode every character of [text]. */
private fun canEncode(font: PDFont, text: String): Boolean = try {
    font.encode(text)
    true
} catch (_: IllegalArgumentException) {
    false
} catch (_: IOException) {
    false
}
