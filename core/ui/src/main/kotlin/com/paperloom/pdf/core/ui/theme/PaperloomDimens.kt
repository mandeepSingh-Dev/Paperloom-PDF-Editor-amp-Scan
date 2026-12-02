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

/**
 * Fixed component sizes (icons, buttons, thumbnails, rings), so components never hard-code dp
 * values (P3.2). Read through `PaperloomTheme.sizes`.
 */
object PaperloomSizes {
    /** Small inline icon, e.g. a check mark inside a chip. */
    val iconSm = 18.dp

    /** Standard icon (toolbar, list rows). */
    val icon = 24.dp

    /** Large illustrative icon in empty and error states. */
    val iconXl = 56.dp

    /** Round backdrop behind [iconXl] in `EmptyView` and `ErrorView`. */
    val illustration = 104.dp

    /** Gradient icon square on a tool tile. */
    val toolIconContainer = 44.dp

    /** Height of primary and secondary buttons (above the 48 dp minimum touch target). */
    val buttonHeight = 52.dp

    /** Spinner shown inside a loading button. */
    val buttonSpinner = 20.dp

    /** Stroke of small spinners. */
    val spinnerStroke = 2.dp

    /** Border width for outlined buttons, chips and selected cards. */
    val border = 1.dp

    /** Border width of a selected option card, thicker so selection reads at a glance. */
    val borderSelected = 2.dp

    /** Default diameter of `ProgressRing`. */
    val progressRing = 120.dp

    /** Stroke of `ProgressRing`. */
    val progressRingStroke = 10.dp

    /** Page thumbnail in a `FileRow` (portrait, A4-ish). */
    val rowThumbnailWidth = 44.dp
    val rowThumbnailHeight = 56.dp

    /** Height of one text line placeholder in `SkeletonLoader`. */
    val skeletonLine = 14.dp

    /** Width of the grab handle at the top of bottom sheets. */
    val sheetHandleWidth = 32.dp
    val sheetHandleHeight = 4.dp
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
