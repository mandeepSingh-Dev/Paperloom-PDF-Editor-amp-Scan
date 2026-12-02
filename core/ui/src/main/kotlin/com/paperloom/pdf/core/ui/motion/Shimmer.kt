/**
 * Loading shimmer for skeleton placeholders (`core:ui`, motion, P3.1b, ADR-009 §2).
 *
 * Apply to a placeholder shape that already has a background, e.g.
 * `Box(Modifier.size(120.dp, 16.dp).background(colors.surfaceVariant, shape).shimmer())`.
 * `SkeletonLoader` (P3.3) builds on it. A light band sweeps across every
 * `motion.shimmerCycleMillis`; with "Remove animations" on, only the static background shows.
 */
package com.paperloom.pdf.core.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import com.paperloom.pdf.core.ui.theme.LocalPaperloomColors
import com.paperloom.pdf.core.ui.theme.LocalPaperloomMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Draws a moving highlight over the element while [visible] is true.
 *
 * @param visible turn off when content has loaded (or just stop using the placeholder).
 */
fun Modifier.shimmer(visible: Boolean = true): Modifier = this then ShimmerElement(visible)

private data class ShimmerElement(val visible: Boolean) : ModifierNodeElement<ShimmerNode>() {
    override fun create() = ShimmerNode(visible)

    override fun update(node: ShimmerNode) {
        node.visible = visible
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "shimmer"
        properties["visible"] = visible
    }
}

private class ShimmerNode(var visible: Boolean) :
    Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {

    /** 0 → 1 across one sweep. */
    private val progress = Animatable(0f)

    private var loop: Job? = null

    /**
     * Starts the sweep loop on first draw rather than in onAttach: CompositionLocals read in a
     * draw pass are tracked, so the node always sees the current motion setting. The loop lives
     * in the node's scope and stops when the placeholder leaves the screen (node detached).
     */
    private fun ensureLoop(cycleMillis: Int) {
        if (loop?.isActive == true) return
        loop = coroutineScope.launch {
            while (isActive) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(cycleMillis, easing = LinearEasing))
            }
        }
    }

    override fun onDetach() {
        loop = null
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val motion = currentValueOf(LocalPaperloomMotion)
        if (!visible || motion.reduced) return
        ensureLoop(motion.shimmerCycleMillis)

        val highlight = if (currentValueOf(LocalPaperloomColors).isDark) DARK_HIGHLIGHT else LIGHT_HIGHLIGHT
        // The band starts fully left of the element and ends fully right, so it enters and
        // leaves cleanly. Reading progress.value here makes only this draw pass repeat.
        val bandWidth = size.width
        val x = progress.value * (size.width + bandWidth) - bandWidth
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, highlight, Color.Transparent),
                start = Offset(x, 0f),
                end = Offset(x + bandWidth, size.height)
            )
        )
    }

    private companion object {
        val LIGHT_HIGHLIGHT = Color.White.copy(alpha = 0.6f)
        val DARK_HIGHLIGHT = Color.White.copy(alpha = 0.08f)
    }
}
