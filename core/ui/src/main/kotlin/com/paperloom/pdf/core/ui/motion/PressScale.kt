/**
 * Press-down scale feedback (`core:ui`, motion, P3.1b, ADR-009 §2). Buttons, tiles, cards and
 * chips use it (CLAUDE.md):
 * ```
 * val interaction = remember { MutableInteractionSource() }
 * Modifier
 *     .pressScale(interaction)
 *     .debouncedClickable(interactionSource = interaction) { … }
 * ```
 * Implemented as a `Modifier.Node`: it listens to press interactions in the node's coroutine
 * scope and applies the scale in a graphics layer, so pressing never recomposes the element.
 */
package com.paperloom.pdf.core.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import com.paperloom.pdf.core.ui.theme.LocalPaperloomMotion
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shrinks the element to [pressedScale] while pressed and springs back on release.
 * With "Remove animations" on, the size snaps instead of animating.
 *
 * @param interactionSource the same source passed to the element's clickable.
 * @param pressedScale size while pressed, 0–1.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = PaperloomMotion.PRESSED_SCALE
): Modifier = this then PressScaleElement(interactionSource, pressedScale)

private data class PressScaleElement(val interactionSource: InteractionSource, val pressedScale: Float) :
    ModifierNodeElement<PressScaleNode>() {

    override fun create() = PressScaleNode(interactionSource, pressedScale)

    override fun update(node: PressScaleNode) = node.update(interactionSource, pressedScale)

    override fun InspectorInfo.inspectableProperties() {
        name = "pressScale"
        properties["pressedScale"] = pressedScale
    }
}

private class PressScaleNode(private var interactionSource: InteractionSource, private var pressedScale: Float) :
    Modifier.Node(),
    LayoutModifierNode,
    CompositionLocalConsumerModifierNode {

    private val scale = Animatable(1f)
    private var collectJob: Job? = null

    override fun onAttach() = startCollecting()

    fun update(source: InteractionSource, scaleWhenPressed: Float) {
        pressedScale = scaleWhenPressed
        if (source != interactionSource) {
            interactionSource = source
            collectJob?.cancel()
            startCollecting()
        }
    }

    /**
     * Tracks active presses. A list (not a flag) because several pointers can press at once;
     * the element stays small until the last one is released or cancelled.
     */
    private fun startCollecting() {
        collectJob = coroutineScope.launch {
            val activePresses = mutableListOf<PressInteraction.Press>()
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePresses += interaction
                    is PressInteraction.Release -> activePresses -= interaction.press
                    is PressInteraction.Cancel -> activePresses -= interaction.press
                }
                animateTo(if (activePresses.isEmpty()) 1f else pressedScale)
            }
        }
    }

    private fun animateTo(target: Float) {
        val motion = currentValueOf(LocalPaperloomMotion)
        // A new animateTo cancels the running one, so quick press/release pairs stay smooth.
        coroutineScope.launch {
            if (motion.reduced) scale.snapTo(target) else scale.animateTo(target, motion.spring())
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            // Reading scale.value here is tracked by the layer, so only the layer redraws.
            placeable.placeWithLayer(0, 0) {
                scaleX = scale.value
                scaleY = scale.value
            }
        }
    }
}
