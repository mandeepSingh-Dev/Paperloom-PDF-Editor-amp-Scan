/**
 * Compose splash (:app). Keeps the brand visible while the startup host resolves the stored first-run state.
 */
package com.paperloom.pdf.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.motion.shimmer
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

private const val PROGRESS_PORTION = 0.45f
private const val TRACK_ALPHA = 0.18f
private const val TAGLINE_ALPHA = 0.82f
private const val INTRO_MARK_SCALE = 1.5f

/**
 * Branded loading surface for the startup intro and subsequent readiness checks.
 *
 * @param modifier applied to the edge-to-edge background.
 * @param onIntroFinished plays the intro once when supplied, then signals completion.
 */
@Composable
internal fun StartupSplash(modifier: Modifier = Modifier, onIntroFinished: (() -> Unit)? = null) {
    val spacing = PaperloomTheme.spacing
    val ink = PaperloomTheme.colors.onGradient
    AnimatedMeshGradient(modifier.fillMaxSize(), colors = PaperloomTheme.gradients.startupMesh) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            val markSize = PaperloomTheme.sizes.startupMark * INTRO_MARK_SCALE
            PaperloomAnimation(
                modifier = Modifier.align(Alignment.Center).size(markSize),
                onFinished = onIntroFinished
            )
            Box(Modifier.align(Alignment.Center).height(markSize)) {
                Column(
                    modifier = Modifier.offset(y = markSize + spacing.md).padding(horizontal = spacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Text(
                        stringResource(R.string.first_run_brand),
                        color = ink,
                        style = PaperloomTheme.typography.headlineMedium
                    )
                    Text(
                        stringResource(R.string.first_run_tagline),
                        color = ink.copy(alpha = TAGLINE_ALPHA),
                        style = PaperloomTheme.typography.bodyMedium
                    )
                }
            }
            SplashProgress(Modifier.align(Alignment.BottomCenter).padding(bottom = spacing.xl + spacing.xl))
        }
    }
}

@Composable
private fun SplashProgress(modifier: Modifier = Modifier) {
    val sizes = PaperloomTheme.sizes
    Box(
        modifier
            .width(sizes.startupMark)
            .height(sizes.heroProgressHeight)
            .background(PaperloomTheme.colors.onGradient.copy(alpha = TRACK_ALPHA), CircleShape)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
    ) {
        Box(
            Modifier
                .width(sizes.startupMark * PROGRESS_PORTION)
                .height(sizes.heroProgressHeight)
                .background(PaperloomTheme.gradients.startupProgress.horizontal(), CircleShape)
                .shimmer()
        )
    }
}

@PreviewLightDark
@Composable
private fun StartupSplashPreview() {
    PaperloomTheme(reduceMotion = true) { StartupSplash() }
}
