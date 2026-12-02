/**
 * Font families of the design system (`core:ui`, P3.1, ADR-009). Used by `PaperloomTypography`.
 *
 * The canvas uses Space Grotesk (display) and Inter (body), bundled in `core/ui/src/main/res/font/`
 * so the app works offline. Until the font files are added, both fall back to the system sans serif.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.ui.text.font.FontFamily

/** Font families used by the type scale. */
object PaperloomFonts {
    // TODO(P3.1 fonts): replace with FontFamily(Font(R.font.space_grotesk_medium, FontWeight.Medium), …)
    //  once the OFL font files are in res/font.
    /** Headlines and display text (Space Grotesk on the canvas). */
    val display: FontFamily = FontFamily.SansSerif

    // TODO(P3.1 fonts): replace with Inter regular/medium/semibold.

    /** Body, labels and buttons (Inter on the canvas). */
    val body: FontFamily = FontFamily.SansSerif
}
