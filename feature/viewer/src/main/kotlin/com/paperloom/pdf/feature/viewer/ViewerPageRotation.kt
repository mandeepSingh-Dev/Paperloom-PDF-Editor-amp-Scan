/**
 * View-only quarter turns around the rendered page, preserving overlay coordinates (feature:viewer, P15.7).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints

/** Rotates the child by [turns] quarter turns and reserves its rotated bounds. */
internal fun Modifier.rotatePageView(turns: Int): Modifier = if (turns == 0) {
    this
} else {
    layout { measurable, limits ->
        val sideways = turns % 2 != 0
        val childLimits = if (sideways) {
            Constraints(limits.minHeight, limits.maxHeight, limits.minWidth, limits.maxWidth)
        } else {
            limits
        }
        val child = measurable.measure(childLimits)
        val width = if (sideways) child.height else child.width
        val height = if (sideways) child.width else child.height
        layout(width, height) {
            // Rotate the page image and all of its coordinate-based overlays together.
            child.placeWithLayer((width - child.width) / 2, (height - child.height) / 2) {
                rotationZ = turns * QUARTER_TURN
            }
        }
    }
}

private const val QUARTER_TURN = 90f
