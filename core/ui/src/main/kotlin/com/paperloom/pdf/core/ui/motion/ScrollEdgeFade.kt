/**
 * Scroll viewport cues in `core:ui`. Home, Files, Tools and Settings use the same edge treatment
 * for ordinary scroll containers and lazy lists or grids.
 */
package com.paperloom.pdf.core.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Softens the vertical edges where more content is available, with a stronger fade while scrolling.
 * Apply before `verticalScroll`, or directly to the modifier of a vertical lazy container.
 *
 * @param state scroll state of the viewport receiving this modifier.
 * @return this modifier with a draw-only edge treatment that leaves scroll and touch behavior intact.
 */
@Composable
fun Modifier.scrollEdgeFade(state: ScrollableState): Modifier {
    val motion = PaperloomTheme.motion
    if (motion.reduced) return this

    val opacity = if (state.isScrollInProgress) ACTIVE_OPACITY else RESTING_OPACITY
    val top = animateFloatAsState(if (state.canScrollBackward) opacity else 0f, motion.standard(), label = "topEdge")
    val bottom = animateFloatAsState(
        targetValue = if (state.canScrollForward) opacity else 0f,
        animationSpec = motion.standard(),
        label = "bottomEdge"
    )
    val background = PaperloomTheme.colors.background
    val depth = PaperloomTheme.spacing.md
    return drawWithCache {
        val edge = depth.toPx().coerceAtMost(size.height / 2)
        val bottomStart = size.height - edge
        val topBrush = Brush.verticalGradient(listOf(background, Color.Transparent), endY = edge)
        val bottomBrush = Brush.verticalGradient(
            listOf(Color.Transparent, background),
            startY = bottomStart,
            endY = size.height
        )
        onDrawWithContent {
            drawContent()
            if (edge > 0f && top.value > 0f) {
                drawRect(topBrush, size = Size(size.width, edge), alpha = top.value)
            }
            if (edge > 0f && bottom.value > 0f) {
                drawRect(bottomBrush, Offset(0f, bottomStart), Size(size.width, edge), alpha = bottom.value)
            }
        }
    }
}

private const val ACTIVE_OPACITY = 0.72f
private const val RESTING_OPACITY = 0.36f
