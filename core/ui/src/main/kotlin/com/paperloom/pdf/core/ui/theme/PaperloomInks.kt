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
import com.paperloom.pdf.core.model.tool.PageNumbering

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

    /**
     * The three ink dots of the signature pad (P12.1, canvas `Sign`), in canvas order: black (deep
     * indigo ink), blue, red. The first is the default.
     */
    val signatureSwatches: List<Color> = listOf(BrandPalette.HeroBase, BrandPalette.Blue, BrandPalette.SignatureRed)

    /** The pad's dotted "sign above" line and empty-tile dashes, on [paper] in both themes (P12.1). */
    val signatureGuide: Color = BrandPalette.SignatureGuide

    /** The pad's "Sign above the line" hint, readable on [paper] in both themes (P12.1). */
    val signatureHint: Color = BrandPalette.Muted

    /**
     * Form fill (P12.3, canvas `FormFill`): the text, ticks and radio dots typed into fields, drawn on the white page
     * in both themes (the canvas's ink black).
     */
    val formText: Color = BrandPalette.Ink

    /** Form fill: the tint, focus ring and required star colour of fields on the page (canvas indigo, both themes). */
    val formField: Color = BrandPalette.Indigo

    /** Form fill: a field's resting border on the page (canvas `#C7D2FE`, both themes). */
    val formFieldBorder: Color = BrandPalette.IndigoPale

    /** Opacity of [formField] filling a field on the page (canvas `#EEF2FF` on white). */
    const val FORM_FIELD_FILL_OPACITY = 0.08f

    /** Opacity of [formField] in the glow around the focused field (canvas 14 %). */
    const val FORM_FOCUS_GLOW_OPACITY = 0.14f

    /**
     * Watermark (P12.4, canvas `Watermark`): the colour of a text watermark, in the preview and (as ARGB, sent in
     * `ToolOptions.Watermark.colorArgb`) in the saved PDF; the same in both themes because it lands on white paper.
     */
    val watermark: Color = BrandPalette.WatermarkRose

    /** Emerald ink used on real pages in both the Page Numbers preview and the exported PDF (P12.5). */
    val pageNumbers: Color = Color(PageNumbering.INK_ARGB)
}
