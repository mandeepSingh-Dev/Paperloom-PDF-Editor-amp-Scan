/**
 * Motion tokens: durations, easings and springs (`core:ui`, design system, P3.1, ADR-009).
 *
 * Every animation reads its timing from `PaperloomTheme.motion`, never from literals. When the
 * user turns on "Remove animations" (animator duration scale = 0), the theme provides
 * [PaperloomMotion.Reduced]: all durations are 0 and the primitives in `core:ui/motion` (mesh
 * gradient, shimmer, shake) render static, as ADR-009 rule 5 requires.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable

/**
 * Timing values for one motion setting.
 *
 * @property shortMillis micro-interactions: press feedback, small fades (120 ms).
 * @property mediumMillis most transitions: sheets, crossfades, screen changes (240 ms).
 * @property longMillis large or expressive moves: success animation, hero reveal (400 ms).
 * @property shimmerCycleMillis one sweep of the skeleton shimmer (1.2 s).
 * @property ambientCycleMillis one loop of slow decorative motion such as the mesh gradient (12 s).
 * @property reduced true when system animations are off; decorative motion must stay still.
 */
@Immutable
data class PaperloomMotion(
    val shortMillis: Int,
    val mediumMillis: Int,
    val longMillis: Int,
    val shimmerCycleMillis: Int,
    val ambientCycleMillis: Int,
    val reduced: Boolean
) {
    /** Tween for most UI changes. */
    fun <T> standard(durationMillis: Int = mediumMillis): TweenSpec<T> = tween(durationMillis, easing = StandardEasing)

    /** Tween for elements entering the screen (decelerate). */
    fun <T> enter(durationMillis: Int = mediumMillis): TweenSpec<T> =
        tween(durationMillis, easing = EmphasizedDecelerate)

    /** Tween for elements leaving the screen (accelerate). */
    fun <T> exit(durationMillis: Int = shortMillis): TweenSpec<T> = tween(durationMillis, easing = EmphasizedAccelerate)

    /** Default spring: soft settle, no visible bounce. Used by press scale and drag release. */
    fun <T> spring(): SpringSpec<T> = spring(dampingRatio = DEFAULT_DAMPING, stiffness = Spring.StiffnessMediumLow)

    companion object {
        /** Normal motion. */
        val Default = PaperloomMotion(
            shortMillis = 120,
            mediumMillis = 240,
            longMillis = 400,
            shimmerCycleMillis = 1_200,
            ambientCycleMillis = 12_000,
            reduced = false
        )

        /** "Remove animations" is on: changes are instant and decorative motion is off. */
        val Reduced = PaperloomMotion(
            shortMillis = 0,
            mediumMillis = 0,
            longMillis = 0,
            shimmerCycleMillis = 0,
            ambientCycleMillis = 0,
            reduced = true
        )

        /** Size of a pressed button/tile/card for `pressScale`: 96 %, noticeable without looking jumpy. */
        const val PRESSED_SCALE = 0.96f

        /**
         * Size of a row or page lifted for drag-to-reorder (canvas `Merge`: 102 %); 1 when
         * animations are reduced (session 8A, reused by the page organizer).
         */
        const val LIFTED_SCALE = 1.02f

        /** Material 3 standard easing. */
        val StandardEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

        /** Material 3 emphasized decelerate (enter). */
        val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

        /** Material 3 emphasized accelerate (exit). */
        val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

        private const val DEFAULT_DAMPING = 0.8f
    }
}
