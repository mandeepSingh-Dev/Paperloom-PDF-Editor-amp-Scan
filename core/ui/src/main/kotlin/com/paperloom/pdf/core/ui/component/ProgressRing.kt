/**
 * Circular progress with a brand-gradient arc and percentage (`core:ui`, component, P3.3).
 *
 * Shown on the "process" step of every tool (compressing, merging, OCR). Determinate progress
 * animates smoothly between updates; `null` progress shows a spinning ring. With "Remove
 * animations" on, the arc jumps to each value and the indeterminate ring stays still.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.roundToInt

/**
 * Progress ring.
 *
 * @param progress 0–1, or null when the total isn't known yet (indeterminate).
 * @param modifier position.
 * @param showLabel shows the percentage in the centre (determinate only).
 * @param diameter outer size of the ring.
 */
@Composable
fun ProgressRing(
    progress: Float?,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    diameter: Dp = PaperloomTheme.sizes.progressRing
) {
    val colors = PaperloomTheme.colors
    when {
        progress != null -> DeterminateRing(
            progress = progress.coerceIn(0f, 1f),
            showLabel = showLabel,
            diameter = diameter,
            modifier = modifier
        )

        PaperloomTheme.motion.reduced -> {
            // Static partial arc: still says "working" without motion (ADR-009 rule 5).
            val loading = stringResource(R.string.state_loading)
            GradientArc(
                fraction = Ring.REDUCED_MOTION_ARC,
                diameter = diameter,
                modifier = modifier.clearAndSetSemantics { contentDescription = loading }
            )
        }

        else -> CircularProgressIndicator(
            modifier = modifier.size(diameter),
            color = colors.primary,
            strokeWidth = PaperloomTheme.sizes.progressRingStroke,
            trackColor = colors.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
    }
}

/** Known progress: animated gradient arc with the percentage in the centre. */
@Composable
private fun DeterminateRing(progress: Float, showLabel: Boolean, diameter: Dp, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = PaperloomTheme.motion.standard(),
        label = "progressRing"
    )
    Box(
        modifier = modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) },
        contentAlignment = Alignment.Center
    ) {
        GradientArc(fraction = animated, diameter = diameter)
        if (showLabel) {
            Text(
                text = stringResource(R.string.progress_percent, (progress * Ring.PERCENT).roundToInt()),
                style = PaperloomTheme.typography.headlineSmall,
                color = PaperloomTheme.colors.content
            )
        }
    }
}

/**
 * Track circle plus a brand-gradient arc covering [fraction] of it, starting at 12 o'clock.
 * Drawn in one Canvas pass; only the draw phase re-runs while the fraction animates.
 */
@Composable
private fun GradientArc(fraction: Float, diameter: Dp, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val gradient = PaperloomTheme.gradients.brand
    val strokeDp = PaperloomTheme.sizes.progressRingStroke
    Canvas(modifier = modifier.size(diameter)) {
        val strokePx = strokeDp.toPx()
        // Inset by half the stroke so the line stays inside the bounds.
        val inset = strokePx / 2
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = colors.surfaceVariant,
            startAngle = 0f,
            sweepAngle = Ring.FULL_CIRCLE,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx)
        )
        if (fraction > 0f) {
            drawArc(
                brush = Brush.linearGradient(listOf(gradient.start, gradient.end)),
                startAngle = Ring.START_ANGLE,
                sweepAngle = Ring.FULL_CIRCLE * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

/** Arc geometry and label constants. */
private object Ring {
    const val FULL_CIRCLE = 360f

    /** -90° = 12 o'clock in Compose's angle system (0° is 3 o'clock). */
    const val START_ANGLE = -90f
    const val PERCENT = 100

    /** Share of the ring shown when indeterminate progress can't spin. */
    const val REDUCED_MOTION_ARC = 0.25f
}

@PreviewLightDark
@Composable
private fun ProgressRingPreview() {
    PaperloomTheme(reduceMotion = true) {
        Surface(color = PaperloomTheme.colors.background) {
            Row(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
            ) {
                ProgressRing(progress = 0.42f)
                ProgressRing(progress = null)
            }
        }
    }
}
