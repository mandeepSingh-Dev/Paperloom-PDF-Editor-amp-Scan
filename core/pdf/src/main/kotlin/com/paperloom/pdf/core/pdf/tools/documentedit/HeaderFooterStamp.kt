/**
 * Appends aligned header/footer bands in the visible page's upright coordinates.
 */
package com.paperloom.pdf.core.pdf.tools.documentedit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.paperloom.pdf.core.model.tool.DocumentEdits
import com.paperloom.pdf.core.model.tool.HeaderTokens
import com.paperloom.pdf.core.pdf.annotation.toGeometry
import com.paperloom.pdf.core.pdf.tools.shownToUser
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import kotlin.math.ceil

/**
 * Appends [draft] to [page] in [document] with the resolved [number], [date] and [name].
 */
internal fun stampBands(
    document: PDDocument,
    page: PDPage,
    draft: DocumentEdits.Bands,
    number: Int,
    date: String,
    name: String
) {
    val geometry = page.toGeometry()
    val width = geometry.displayedWidth
    val height = geometry.displayedHeight
    val inset = minOf(width, height) * INSET
    val size = minOf(FONT_SIZE / page.userUnit, minOf(width, height) * SIZE_LIMIT)
    val slots = (draft.header + draft.footer).map { template ->
        HeaderTokens.expand(template, number, draft.pageCount, date, name).map {
            if (it.isISOControl()) ' ' else it
        }.joinToString("").trim()
    }
    if (slots.all(String::isEmpty)) return
    PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
        stream.saveGraphicsState()
        stream.transform(shownToUser(page.cropBox, geometry.rotation.degrees, width, height))
        stream.setNonStrokingColor(0f, 0f, 0f)
        slots.forEachIndexed { index, text ->
            if (text.isNotBlank()) {
                val slot = index % SLOTS
                val baseline = if (index < SLOTS) height - inset - size else inset
                val band = BandPosition(inset, (width - 2f * inset) / SLOTS, slot, baseline, size)
                drawLabel(document, stream, text, band)
            }
        }
        stream.restoreGraphicsState()
    }
}

/** Placement and maximum size for one third of a header/footer band. */
private data class BandPosition(val left: Float, val cell: Float, val slot: Int, val baseline: Float, val size: Float) {
    fun x(width: Float): Float = left + slot * cell + (cell - width) * (slot.toFloat() / (SLOTS - 1))
}

/** Latin text stays selectable; unsupported glyphs use Android font fallback. */
private fun drawLabel(document: PDDocument, stream: PDPageContentStream, text: String, band: BandPosition) {
    val font = PDType1Font.HELVETICA
    val units = try {
        font.getStringWidth(text) / GLYPH_UNITS
    } catch (_: IllegalArgumentException) {
        null
    }
    if (units == null) {
        drawFallback(document, stream, text, band)
    } else if (units > 0f) {
        val size = minOf(band.size, band.cell * SLOT_FILL / units)
        stream.beginText()
        stream.setFont(font, size)
        stream.newLineAtOffset(band.x(units * size), band.baseline)
        stream.showText(text)
        stream.endText()
    }
}

/** Renders one bounded, transparent image when the standard PDF font cannot encode the text. */
private fun drawFallback(document: PDDocument, stream: PDPageContentStream, text: String, band: BandPosition) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = FALLBACK_FONT_PX
    }
    val measured = paint.measureText(text)
    if (measured <= 0f) return
    val ratio = (MAX_FALLBACK_WIDTH / measured).coerceAtMost(1f)
    val metrics = paint.fontMetrics
    val bitmap = Bitmap.createBitmap(
        ceil(measured * ratio).toInt().coerceAtLeast(1),
        ceil((metrics.descent - metrics.ascent) * ratio).toInt().coerceAtLeast(1),
        Bitmap.Config.ARGB_8888
    )
    try {
        Canvas(bitmap).apply {
            scale(ratio, ratio)
            drawText(text, 0f, -metrics.ascent, paint)
        }
        val scale = minOf(band.size / (FALLBACK_FONT_PX * ratio), band.cell * SLOT_FILL / bitmap.width)
        val width = bitmap.width * scale
        val height = bitmap.height * scale
        val y = band.baseline - metrics.descent * ratio * scale
        stream.drawImage(LosslessFactory.createFromImage(document, bitmap), band.x(width), y, width, height)
    } finally {
        bitmap.recycle()
    }
}

private const val SLOTS = 3
private const val INSET = 0.035f
private const val FONT_SIZE = 10f
private const val SIZE_LIMIT = 0.055f
private const val SLOT_FILL = 0.92f
private const val GLYPH_UNITS = 1000f
private const val FALLBACK_FONT_PX = 72f
private const val MAX_FALLBACK_WIDTH = 1024f
