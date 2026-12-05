/**
 * Annotation ink colours (`core:ui`, design tokens, P11.3 drawing layer, canvas `Annotate`).
 *
 * Read through `PaperloomTheme.inks`. These are the colours a user draws with in Annotate (pen,
 * highlighter, shapes). They end up inside the PDF (P11.5), on white paper, so unlike the UI
 * colours they are the same in light and dark themes. A plain object (not a CompositionLocal) so
 * a ViewModel can turn the chosen swatch into the ARGB value it stores in the annotation.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.ui.graphics.Color

/** The Annotate colour row and highlighter look. */
object PaperloomInks {

    /** The six colour dots of the Annotate toolbar, in canvas order: violet, black, blue, coral, amber, green. */
    val swatches: List<Color> = listOf(
        BrandPalette.Violet,
        BrandPalette.Ink,
        BrandPalette.Blue,
        BrandPalette.Coral,
        BrandPalette.Amber,
        BrandPalette.Emerald
    )

    /** Opacity of highlighter ink, so the text underneath stays readable. */
    const val HIGHLIGHTER_OPACITY = 0.4f

    /** Opacity of the eraser's trail while the finger is down (a hint of what will be wiped). */
    const val ERASER_TRAIL_OPACITY = 0.25f

    /** Paper white for marks drawn inside coloured annotations (a sticky note's fold and lines, P11.4). */
    val paper: Color = BrandPalette.White
}
