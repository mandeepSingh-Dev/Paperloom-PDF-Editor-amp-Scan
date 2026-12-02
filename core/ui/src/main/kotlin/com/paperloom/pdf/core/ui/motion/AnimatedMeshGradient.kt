/**
 * Animated mesh gradient background (`core:ui`, motion, P3.1b, ADR-009 §2). Used behind hero
 * headers, the paywall and success screens (CLAUDE.md).
 *
 * How it looks: soft colour blobs (one per colour) drift slowly over a base colour and blend
 * into each other, like a mesh gradient. How it stays cheap:
 * - one `drawBehind` pass of radial gradients, no shaders or bitmaps;
 * - the animation value is only read inside the draw lambda, so it never recomposes;
 * - it's static when "Remove animations" is on, on low-RAM devices, or when `animate = false`.
 * The animation also stops when the composable leaves the screen or the app goes to background
 * (Compose's frame clock stops).
 */
package com.paperloom.pdf.core.ui.motion

import android.app.ActivityManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Fills its bounds with a slowly moving mesh gradient and draws [content] on top.
 *
 * @param modifier size and position; the gradient fills whatever bounds this gives.
 * @param colors blob colours; the first is also the base fill. Defaults to the theme's
 *   `meshHero` colours.
 * @param animate false for a still gradient (e.g. small headers or screenshot tests).
 * @param content drawn above the gradient (text on it should use `colors.onGradient`).
 */
@Composable
fun AnimatedMeshGradient(
    modifier: Modifier = Modifier,
    colors: List<Color> = PaperloomTheme.gradients.meshHero,
    animate: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val isLowRam = remember(context) { context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true }
    val motion = PaperloomTheme.motion
    val moving = animate && !motion.reduced && !isLowRam

    val phase: State<Float> = if (moving) {
        rememberInfiniteTransition(label = "mesh").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(motion.ambientCycleMillis, easing = LinearEasing),
                RepeatMode.Restart
            ),
            label = "meshPhase"
        )
    } else {
        remember { mutableFloatStateOf(Mesh.STATIC_PHASE) }
    }

    Box(modifier = modifier.drawBehind { drawMesh(colors, phase.value) }, content = content)
}

/**
 * Draws the first colour as the base, then one radial blob for each other colour (P4K.5: the base
 * is no longer also a blob, and blobs are smaller and sit further out, so the deep base shows
 * between them like the canvas hero and paywall).
 *
 * Each blob moves on its own ellipse (a Lissajous path: x and y use different speeds), offset
 * by its index so blobs never line up. `phase` runs 0 → 1 once per cycle and `sin`/`cos` of a
 * full turn bring every blob back to its start, so the loop has no visible jump.
 */
private fun DrawScope.drawMesh(colors: List<Color>, phase: Float) {
    if (colors.isEmpty()) return
    drawRect(colors.first())
    val blobs = if (colors.size > 1) colors.drop(1) else colors
    val radius = max(size.width, size.height) * Mesh.BLOB_RADIUS_FACTOR
    blobs.forEachIndexed { index, color ->
        val turn = 2 * PI * (phase + index.toFloat() / blobs.size)
        val center = Offset(
            x = size.width * (0.5f + Mesh.ORBIT * sin(turn).toFloat()),
            y = size.height * (0.5f + Mesh.ORBIT * cos(turn * Mesh.Y_SPEED).toFloat())
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = Mesh.BLOB_ALPHA), Color.Transparent),
                center,
                radius
            ),
            radius = radius,
            center = center
        )
    }
}

/** Tuning values for the mesh drawing. */
private object Mesh {
    /** Frame used when the gradient is still; chosen so the blobs look balanced. */
    const val STATIC_PHASE = 0.15f

    /** Blob radius relative to the longer side; large so neighbouring blobs overlap and blend. */
    const val BLOB_RADIUS_FACTOR = 0.55f

    /** Blob opacity at its centre. */
    const val BLOB_ALPHA = 0.8f

    /** Fraction of the size each blob travels from the centre. */
    const val ORBIT = 0.42f

    /** Vertical speed relative to horizontal; 2 gives a figure-eight path instead of a circle. */
    const val Y_SPEED = 2.0

    /** Height of the IDE preview. */
    val PREVIEW_HEIGHT = 180.dp
}

@PreviewLightDark
@Composable
private fun AnimatedMeshGradientPreview() {
    PaperloomTheme {
        AnimatedMeshGradient(modifier = Modifier.fillMaxWidth().height(Mesh.PREVIEW_HEIGHT), animate = false)
    }
}
