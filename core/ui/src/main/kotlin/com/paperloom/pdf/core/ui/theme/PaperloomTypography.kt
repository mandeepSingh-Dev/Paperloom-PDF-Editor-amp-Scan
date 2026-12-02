/**
 * Type scale (`core:ui`, design system, P3.1, ADR-009).
 *
 * Display and headline styles use the display family (Space Grotesk on the canvas); everything
 * else uses the body family (Inter). Read through `MaterialTheme.typography` /
 * `PaperloomTheme.typography`.
 *
 * Fonts: the canvas fonts must be bundled in `core/ui/src/main/res/font/` so the app works
 * offline (ADR-009). Until those files are added, both families fall back to the system sans
 * serif; switching is a one-line change in `PaperloomFonts`.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun style(family: FontFamily, weight: FontWeight, size: Int, line: Int, letterSpacing: Double = 0.0) =
    TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = letterSpacing.sp
    )

/** The app's Material 3 typography. Sizes follow the M3 scale, tightened for display text. */
val PaperloomTypography = Typography(
    displayLarge = style(PaperloomFonts.display, FontWeight.SemiBold, 48, 56, -0.5),
    displayMedium = style(PaperloomFonts.display, FontWeight.SemiBold, 40, 48, -0.25),
    displaySmall = style(PaperloomFonts.display, FontWeight.SemiBold, 32, 40),
    // Canvas: screen titles 28/600 at -0.5; greeting title 20/600 at -0.3.
    headlineLarge = style(PaperloomFonts.display, FontWeight.SemiBold, 28, 36, -0.5),
    headlineMedium = style(PaperloomFonts.display, FontWeight.SemiBold, 24, 32, -0.3),
    headlineSmall = style(PaperloomFonts.display, FontWeight.SemiBold, 20, 28, -0.3),
    titleLarge = style(PaperloomFonts.body, FontWeight.SemiBold, 20, 28),
    titleMedium = style(PaperloomFonts.body, FontWeight.SemiBold, 16, 24, 0.1),
    titleSmall = style(PaperloomFonts.body, FontWeight.Medium, 14, 20, 0.1),
    bodyLarge = style(PaperloomFonts.body, FontWeight.Normal, 16, 24),
    bodyMedium = style(PaperloomFonts.body, FontWeight.Normal, 14, 20),
    bodySmall = style(PaperloomFonts.body, FontWeight.Normal, 12, 16),
    labelLarge = style(PaperloomFonts.body, FontWeight.SemiBold, 14, 20, 0.1),
    labelMedium = style(PaperloomFonts.body, FontWeight.Medium, 12, 16, 0.2),
    labelSmall = style(PaperloomFonts.body, FontWeight.Medium, 11, 16, 0.3)
)

/**
 * Canvas text styles that have no Material 3 slot (P4K.1). Read through
 * `PaperloomTheme.textStyles`.
 */
object PaperloomTextStyles {
    /** Tool screen titles ("Merge PDFs"): display 30/600 at -0.6. */
    val toolTitle = style(PaperloomFonts.display, FontWeight.SemiBold, 30, 36, -0.6)

    /** Section headings inside a screen ("Recent"): display 17/600. */
    val sectionTitle = style(PaperloomFonts.display, FontWeight.SemiBold, 17, 24)

    /** Small upper-case labels ("CONTINUE READING", settings group names): 11/600, wide tracking. */
    val overline = style(PaperloomFonts.body, FontWeight.SemiBold, 11, 16, 1.2)

    /** Prominent numbers beside content ("24.6 MB", prices): display 18/700. */
    val value = style(PaperloomFonts.display, FontWeight.Bold, 18, 24)

    /** Bottom-bar labels: 11/600. */
    val navLabel = style(PaperloomFonts.body, FontWeight.SemiBold, 11, 14)

    /** Tiny badge text (PRO, PDF): 9/800. */
    val badge = style(PaperloomFonts.body, FontWeight.ExtraBold, 9, 12, 0.3)
}
