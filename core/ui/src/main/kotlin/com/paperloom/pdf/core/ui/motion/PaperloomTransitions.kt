/**
 * Shared transitions (`core:ui`, motion, P3.1b, ADR-009 §2): screen changes, loading/content/error
 * crossfades and animated numbers. All timings come from `PaperloomTheme.motion`, so they become
 * instant when "Remove animations" is on.
 *
 * NavHost wiring (in `:app`): `enterTransition = { PaperloomTransitions.screenEnter(motion) }`
 * and likewise for exit/popEnter/popExit, with `motion = PaperloomTheme.motion` read in the
 * composable that builds the NavHost.
 */
package com.paperloom.pdf.core.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Screen-level enter/exit transitions for the NavHost. */
object PaperloomTransitions {

    /** Forward navigation: new screen slides in slightly from the right and fades in. */
    fun screenEnter(motion: PaperloomMotion): EnterTransition =
        fadeIn(motion.enter()) + slideInHorizontally(motion.enter()) { width -> width / SLIDE_FRACTION }

    /** Forward navigation: old screen fades out and drifts left. */
    fun screenExit(motion: PaperloomMotion): ExitTransition =
        fadeOut(motion.exit()) + slideOutHorizontally(motion.exit()) { width -> -width / SLIDE_FRACTION }

    /** Back navigation: previous screen returns from the left. */
    fun screenPopEnter(motion: PaperloomMotion): EnterTransition =
        fadeIn(motion.enter()) + slideInHorizontally(motion.enter()) { width -> -width / SLIDE_FRACTION }

    /** Back navigation: current screen leaves to the right. */
    fun screenPopExit(motion: PaperloomMotion): ExitTransition =
        fadeOut(motion.exit()) + slideOutHorizontally(motion.exit()) { width -> width / SLIDE_FRACTION }

    /** Bottom-tab switches: a plain crossfade, since tabs are siblings, not a stack. */
    fun tabEnter(motion: PaperloomMotion): EnterTransition = fadeIn(motion.standard())

    /** Bottom-tab switches: a plain crossfade. */
    fun tabExit(motion: PaperloomMotion): ExitTransition = fadeOut(motion.standard(motion.shortMillis))

    /**
     * A small slide (1/12 of the width) reads as direction without the full-width swipe that
     * feels slow on large phones.
     */
    private const val SLIDE_FRACTION = 12
}

/**
 * Crossfades between states, e.g. loading → content → error (ADR-009: "state changes crossfade").
 *
 * @param targetState the state to show; a change starts the crossfade.
 * @param modifier applied to the container.
 * @param label name shown in Compose animation tooling.
 * @param content renders one state.
 */
@Composable
fun <T> PaperloomCrossfade(
    targetState: T,
    modifier: Modifier = Modifier,
    label: String = "crossfade",
    content: @Composable (T) -> Unit
) {
    Crossfade(
        targetState = targetState,
        modifier = modifier,
        animationSpec = PaperloomTheme.motion.standard(),
        label = label,
        content = content
    )
}

/**
 * A number that rolls up or down when it changes (file sizes, page counts, "3 selected").
 *
 * @param value the number to show.
 * @param modifier applied to the text container.
 * @param style text style; the current one by default.
 * @param format turns the number into text, e.g. a localized size string.
 */
@Composable
fun AnimatedCounter(
    value: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    format: (Long) -> String = { it.toString() }
) {
    val motion = PaperloomTheme.motion
    AnimatedContent(
        targetState = value,
        modifier = modifier,
        transitionSpec = {
            // Bigger numbers come in from below (rolling up), smaller ones from above.
            val direction = if (targetState > initialState) 1 else -1
            (slideInVertically(motion.enter()) { height -> height * direction } + fadeIn(motion.enter()))
                .togetherWith(
                    slideOutVertically(motion.exit()) { height ->
                        -height * direction
                    } + fadeOut(motion.exit())
                )
        },
        label = "counter"
    ) { number ->
        Text(text = format(number), style = style)
    }
}
