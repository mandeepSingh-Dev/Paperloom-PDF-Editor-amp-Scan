/** Vector A4 imposition for the N-up tool. */
package com.paperloom.pdf.core.pdf.tools.batchc

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.pdf.PdfMemory
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Places source pages on A4 landscape sheets with selectable vector text preserved. */
internal suspend fun PDDocument.impose(options: ToolOptions.Nup, output: File, scratch: File): AppResult<Unit> {
    val grid = SheetGrid.forCount(options.perSheet) ?: return AppResult.Failure(AppError.ToolFailed())
    PDDocument(PdfMemory.heavy(scratch)).use { imposed ->
        val utility = LayerUtility(imposed)
        for (first in 0 until numberOfPages step options.perSheet) {
            currentCoroutineContext().ensureActive()
            val sheet = PDPage(PDRectangle(A4_WIDE, A4_SHORT))
            imposed.addPage(sheet)
            PDPageContentStream(imposed, sheet).use { stream ->
                val shown = minOf(options.perSheet, numberOfPages - first)
                for (slot in 0 until shown) {
                    currentCoroutineContext().ensureActive()
                    val page = getPage(first + slot)
                    val box = page.cropBox
                    if (box.width <= 0f || box.height <= 0f) return AppResult.Failure(AppError.Corrupt())
                    val form = utility.importPageAsForm(this, page)
                    form.cosObject.removeItem(COSName.MATRIX)
                    val cell = grid.cell(slot, options.downFirst)
                    stream.saveGraphicsState()
                    stream.transform(cell.transform(page))
                    stream.drawForm(form)
                    stream.restoreGraphicsState()
                    if (options.border) {
                        stream.setLineWidth(BORDER_WIDTH)
                        stream.addRect(cell.x, cell.y, cell.width, cell.height)
                        stream.stroke()
                    }
                }
            }
        }
        imposed.save(output)
    }
    return AppResult.Success(Unit)
}

private data class SheetGrid(val columns: Int, val rows: Int) {
    fun cell(slot: Int, downFirst: Boolean): SheetCell {
        val column = if (downFirst) slot / rows else slot % columns
        val row = if (downFirst) slot % rows else slot / columns
        val width = (A4_WIDE - 2 * SHEET_MARGIN) / columns
        val height = (A4_SHORT - 2 * SHEET_MARGIN) / rows
        return SheetCell(SHEET_MARGIN + column * width, A4_SHORT - SHEET_MARGIN - (row + 1) * height, width, height)
    }

    companion object {
        fun forCount(count: Int): SheetGrid? = when (count) {
            2 -> SheetGrid(2, 1)
            4 -> SheetGrid(2, 2)
            6 -> SheetGrid(3, 2)
            9 -> SheetGrid(3, 3)
            else -> null
        }
    }
}

private data class SheetCell(val x: Float, val y: Float, val width: Float, val height: Float) {
    fun transform(page: PDPage): Matrix {
        val box = page.cropBox
        val turned = page.rotation % HALF_TURN != 0
        val sourceWidth = if (turned) box.height else box.width
        val sourceHeight = if (turned) box.width else box.height
        val scale = minOf((width - 2 * CELL_GAP) / sourceWidth, (height - 2 * CELL_GAP) / sourceHeight)
        val left = x + (width - sourceWidth * scale) / 2
        val bottom = y + (height - sourceHeight * scale) / 2
        return when (page.rotation) {
            QUARTER_TURN -> Matrix(0f, -scale, scale, 0f,
                left - box.lowerLeftY * scale, bottom + box.upperRightX * scale)
            HALF_TURN -> Matrix(-scale, 0f, 0f, -scale,
                left + box.upperRightX * scale, bottom + box.upperRightY * scale)
            THREE_QUARTERS -> Matrix(0f, scale, -scale, 0f,
                left + box.upperRightY * scale, bottom - box.lowerLeftX * scale)
            else -> Matrix(scale, 0f, 0f, scale,
                left - box.lowerLeftX * scale, bottom - box.lowerLeftY * scale)
        }
    }
}

private val A4_WIDE = PDRectangle.A4.height
private val A4_SHORT = PDRectangle.A4.width
private const val SHEET_MARGIN = 18f
private const val CELL_GAP = 5f
private const val BORDER_WIDTH = 0.5f
private const val QUARTER_TURN = 90
private const val HALF_TURN = 180
private const val THREE_QUARTERS = 270
