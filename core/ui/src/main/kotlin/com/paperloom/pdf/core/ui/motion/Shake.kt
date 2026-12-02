/**
 * Horizontal shake for errors such as a wrong password or an invalid field (`core:ui`, motion,
 * P3.1b, ADR-009 §2).
 *
 * Usage: keep a counter in UI state and increment it on each error:
 * `PasswordField(modifier = Modifier.shake(state.wrongPasswordCount), …)`. The element shakes
 * every time the value changes, never on first composition. With "Remove animations" on it
 * doesn't move; the error text next to it carries the message.
 */
package com.paperloom.pdf.core.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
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
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.ui.theme.LocalPaperloomMotion
import kotlinx.coroutines.launch

/**
 * Shakes the element sideways whenever [trigger] changes.
 *
 * @param trigger any value that changes once per error, typically an incrementing counter.
 */
fun Modifier.shake(trigger: Int): Modifier = this then ShakeElement(trigger)

private data class ShakeElement(val trigger: Int) : ModifierNodeElement<ShakeNode>() {
    override fun create() = ShakeNode(trigger)

    override fun update(node: ShakeNode) = node.update(trigger)

    override fun InspectorInfo.inspectableProperties() {
        name = "shake"
        properties["trigger"] = trigger
    }
}

private class ShakeNode(private var trigger: Int) :
    Modifier.Node(),
    LayoutModifierNode,
    CompositionLocalConsumerModifierNode {

    /** Current horizontal offset in dp. */
    private val offsetDp = Animatable(0f)

    fun update(newTrigger: Int) {
        if (newTrigger == trigger) return
        trigger = newTrigger
        if (isAttached) shake()
    }

    private fun shake() {
        val motion = currentValueOf(LocalPaperloomMotion)
        if (motion.reduced) return
        coroutineScope.launch {
            offsetDp.snapTo(0f)
            // Decaying left-right wiggle: big first swing, then smaller ones, ending centred.
            offsetDp.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = motion.longMillis
                    val total = motion.longMillis
                    -AMPLITUDE_DP at (total * SWING_1).toInt()
                    AMPLITUDE_DP at (total * SWING_2).toInt()
                    -AMPLITUDE_DP * DECAY at (total * SWING_3).toInt()
                    AMPLITUDE_DP * DECAY at (total * SWING_4).toInt()
                }
            )
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) { translationX = offsetDp.value.dp.toPx() }
        }
    }

    private companion object {
        const val AMPLITUDE_DP = 10f

        /** Later swings are half as wide, so the shake settles instead of stopping abruptly. */
        const val DECAY = 0.5f

        // Points in the animation (fraction of its duration) where each swing peaks.
        const val SWING_1 = 0.125f
        const val SWING_2 = 0.375f
        const val SWING_3 = 0.625f
        const val SWING_4 = 0.875f
    }
}
