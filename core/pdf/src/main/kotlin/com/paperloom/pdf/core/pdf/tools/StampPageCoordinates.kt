/**
 * Visible crop-box coordinates for core:pdf stamp processors.
 */
package com.paperloom.pdf.core.pdf.tools

import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.util.Matrix

private const val QUARTER_TURN = 90
private const val HALF_TURN = 180
private const val THREE_QUARTER_TURN = 270

/**
 * Maps the upright, y-up page seen by the reader into PDF user coordinates.
 *
 * @param box the PDF crop box, which can have a nonzero origin.
 * @param rotation normalized clockwise page rotation.
 * @param width shown crop-box width.
 * @param height shown crop-box height.
 * @return matrix that keeps a stamp upright on the visible page.
 */
internal fun shownToUser(box: PDRectangle, rotation: Int, width: Float, height: Float): Matrix {
    val left = box.lowerLeftX
    val bottom = box.lowerLeftY
    return when (rotation) {
        // Moving right in the shown page moves up in the PDF at 90 degrees.
        QUARTER_TURN -> Matrix(0f, 1f, -1f, 0f, left + height, bottom)
        HALF_TURN -> Matrix(-1f, 0f, 0f, -1f, left + width, bottom + height)
        THREE_QUARTER_TURN -> Matrix(0f, -1f, 1f, 0f, left, bottom + width)
        else -> Matrix(1f, 0f, 0f, 1f, left, bottom)
    }
}
