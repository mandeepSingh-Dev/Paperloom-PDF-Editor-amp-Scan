/**
 * Size tokens: spacing, corner radii, elevation and touch targets (`core:ui`, P3.1, ADR-009).
 *
 * Read through `PaperloomTheme.spacing` / `.radii` / `.elevation`. These don't change between
 * light and dark, so they're plain objects rather than CompositionLocals.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Spacing scale 4/8/12/16/24/32 dp (paddings, gaps). */
object PaperloomSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp

    /** Side margin of every screen. */
    val screenHorizontal = md

    /** Smallest touch target allowed for anything clickable (accessibility, CLAUDE.md). */
    val minTouchTarget = 48.dp
}

/** Corner radii 8/12/16/28 dp. */
object PaperloomRadii {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 28.dp

    /** Material shapes built from the radii, so stock M3 widgets use the same corners. */
    val materialShapes = Shapes(
        extraSmall = RoundedCornerShape(sm),
        small = RoundedCornerShape(sm),
        medium = RoundedCornerShape(md),
        large = RoundedCornerShape(lg),
        extraLarge = RoundedCornerShape(xl)
    )
}

/** Elevation levels for cards, sheets and floating buttons. */
object PaperloomElevation {
    val none = 0.dp
    val card = 1.dp
    val raised = 3.dp
    val floating = 6.dp
    val modal = 8.dp
}
