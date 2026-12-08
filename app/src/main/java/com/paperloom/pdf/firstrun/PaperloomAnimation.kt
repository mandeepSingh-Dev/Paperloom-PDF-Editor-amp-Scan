/**
 * Draws the SVG-derived Paperloom mark and plays its bundled Lottie intro once.
 */
package com.paperloom.pdf.firstrun

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieAnimatable
import com.airbnb.lottie.compose.rememberLottieComposition
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Shows the mark. A supplied callback requests one playback before startup can advance.
 *
 * @param modifier positions and sizes the mark.
 * @param onFinished invoked after playback, or when motion is disabled or the asset cannot load.
 */
@Composable
internal fun PaperloomAnimation(modifier: Modifier = Modifier, onFinished: (() -> Unit)? = null) {
    if (onFinished == null || PaperloomTheme.motion.reduced) {
        val latestFinished by rememberUpdatedState(onFinished)
        LaunchedEffect(Unit) { latestFinished?.invoke() }
        StaticPaperloomMark(modifier)
    } else {
        PlayPaperloomIntro(onFinished, modifier)
    }
}

@Composable
private fun PlayPaperloomIntro(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val result = rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.paperloom_intro))
    val animation = rememberLottieAnimatable()
    val composition = result.value
    val latestFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(composition, result.isFailure) {
        when {
            composition != null -> {
                animation.animate(composition, iterations = 1)
                latestFinished()
            }

            result.isFailure -> latestFinished()
        }
    }
    if (composition == null) {
        StaticPaperloomMark(modifier)
    } else {
        LottieAnimation(composition = composition, progress = { animation.progress }, modifier = modifier)
    }
}

@Composable
private fun StaticPaperloomMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_paperloom_splash),
        contentDescription = null,
        modifier = modifier
    )
}
