/**
 * PDF reader palette and bitmap colour treatments (core:ui, P15.3).
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

/**
 * Reader colours independent of the application theme.
 * @property paper output colour of white pixels and the page placeholder.
 * @property ink output colour of black pixels.
 * @property stage reading surface surrounding the page.
 * @property chrome colour of buttons and text over the reading surface.
 * @property filter PDF bitmap treatment; null preserves the original image.
 */
class ReaderColors(
    val paper: Color,
    val ink: Color,
    val stage: Color,
    val chrome: Color,
    val filter: ColorFilter?
)

/** Palette from the Reader settings canvas. */
object PaperloomReaderColors {
    /** Untinted PDF and swatch colors. */
    val default = ReaderColors(Color.White, Color(0xFF1F1F2B), Color(0xFFECECF3), Color(0xFF0E0E16), null)

    /** Low-light paper and backdrop. */
    val night = treatment(0xFF16161F, 0xFFD9D9E6, 0xFF0F0F18, 0xFFF2F2F8)

    /** Warm paper and backdrop. */
    val sepia = treatment(0xFFF6ECD9, 0xFF4A3A24, 0xFFE6DAC2, 0xFF3A2D1A)

    /** Dark grey paper and backdrop. */
    val darkGrey = treatment(0xFF2B2B33, 0xFFE2E2EA, 0xFF22222A, 0xFFF2F2F8)

    private fun treatment(paper: Long, ink: Long, stage: Long, chrome: Long): ReaderColors {
        val light = Color(paper)
        val dark = Color(ink)
        // Interpolate along luminance to map PDF white and black to the canvas's paper and ink.
        val matrix = ColorMatrix(
            luminanceRow(dark.red, light.red) +
                luminanceRow(dark.green, light.green) +
                luminanceRow(dark.blue, light.blue) +
                floatArrayOf(0f, 0f, 0f, 1f, 0f)
        )
        return ReaderColors(light, dark, Color(stage), Color(chrome), ColorFilter.colorMatrix(matrix))
    }

    private fun luminanceRow(ink: Float, paper: Float): FloatArray {
        val range = paper - ink
        return floatArrayOf(RED_LUMA * range, GREEN_LUMA * range, BLUE_LUMA * range, 0f, ink * CHANNEL_MAX)
    }

    private const val RED_LUMA = 0.2126f
    private const val GREEN_LUMA = 0.7152f
    private const val BLUE_LUMA = 0.0722f
    private const val CHANNEL_MAX = 255f
}
