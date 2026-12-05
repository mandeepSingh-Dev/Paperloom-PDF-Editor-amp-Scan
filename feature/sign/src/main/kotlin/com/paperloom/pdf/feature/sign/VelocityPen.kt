/**
 * The velocity-based pen of the signature pad (`feature:sign`, P12.1).
 *
 * A real pen leaves a thinner line when it moves fast and a fuller one when it slows down; the
 * pad copies that so a finger signature looks hand-written. Each new point's width is pulled
 * towards a target set by the finger's speed since the last point (fast → [PenSpec.minWidthPx],
 * still → [PenSpec.maxWidthPx]), and only part of the way ([WIDTH_SMOOTHING]) so the line swells
 * and thins smoothly instead of jumping with every noisy touch sample. Pure values, no Android.
 */
package com.paperloom.pdf.feature.sign

import com.paperloom.pdf.core.model.signature.SignaturePoint
import com.paperloom.pdf.core.model.signature.SignatureStroke
import kotlin.math.hypot

/**
 * The pen's limits, in the pad's pixels (built from `PaperloomTheme.sizes` and the density).
 *
 * @property minWidthPx line width at [fastPxPerMs] or faster.
 * @property maxWidthPx line width when the finger barely moves.
 * @property fastPxPerMs finger speed (pixels per millisecond) at which the line is thinnest.
 * @property minStepPx moves shorter than this are skipped (sub-pixel jitter only grows the file).
 */
internal data class PenSpec(
    val minWidthPx: Float,
    val maxWidthPx: Float,
    val fastPxPerMs: Float,
    val minStepPx: Float
) {
    /** Width of a stroke's first point: halfway, so a quick flick and a slow start both look right. */
    val startWidthPx: Float get() = (minWidthPx + maxWidthPx) / 2f
}

/**
 * The stroke under the finger.
 *
 * @property points the path so far; never empty.
 * @property lastTimeMillis uptime of the last kept point, for the next speed.
 */
internal data class LiveStroke(val points: List<SignaturePoint>, val lastTimeMillis: Long) {

    /** The finished stroke, as the ViewModel stores it. */
    fun toStroke(): SignatureStroke = SignatureStroke(points)

    /** Companion: starting a stroke. */
    companion object {
        /**
         * A stroke starting at ([x], [y]) at uptime [timeMillis].
         *
         * @param pen the pen limits; the first point gets [PenSpec.startWidthPx].
         */
        fun start(x: Float, y: Float, timeMillis: Long, pen: PenSpec): LiveStroke =
            LiveStroke(listOf(SignaturePoint(x, y, pen.startWidthPx)), timeMillis)
    }
}

/**
 * This stroke with the finger moved to ([x], [y]) at uptime [timeMillis]. A move shorter than
 * [PenSpec.minStepPx] returns the stroke unchanged.
 */
internal fun LiveStroke.movedTo(x: Float, y: Float, timeMillis: Long, pen: PenSpec): LiveStroke {
    val last = points.last()
    val distance = hypot(x - last.x, y - last.y)
    return if (distance < pen.minStepPx) {
        this
    } else {
        // At least 1 ms: two samples can share a timestamp, which would mean infinite speed.
        val speed = distance / (timeMillis - lastTimeMillis).coerceAtLeast(1L)
        val fastness = (speed / pen.fastPxPerMs).coerceIn(0f, 1f)
        val target = pen.maxWidthPx - (pen.maxWidthPx - pen.minWidthPx) * fastness
        val width = last.width + (target - last.width) * WIDTH_SMOOTHING
        copy(points = points + SignaturePoint(x, y, width), lastTimeMillis = timeMillis)
    }
}

/** Share of the way each point's width moves towards the speed's target width. */
private const val WIDTH_SMOOTHING = 0.3f
