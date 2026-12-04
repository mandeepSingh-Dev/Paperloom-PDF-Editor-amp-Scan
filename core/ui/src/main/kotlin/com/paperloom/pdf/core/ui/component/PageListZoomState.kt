/**
 * Zoom and pan of a scrolling page list (`core:ui`, P11.3; same model as the viewer's
 * `ViewerZoomState`, P6.1).
 *
 * A UI state holder (like `LazyListState`): it changes every frame during a pinch, so it lives in
 * the composition, not in a screen's `UiState`. Used by the Annotate screen (`feature:annotate`);
 * the viewer still has its own copy (`ViewerZoomState`, phone-tested) and can move to this one
 * later without changing behaviour.
 *
 * How zoom works: the whole `LazyColumn` is scaled with a `graphicsLayer` around its centre and
 * shifted sideways by [offsetX]. Vertical movement is never a translation: it is list scrolling,
 * so fling and "render only what's visible" keep working at any zoom. Because a `graphicsLayer`
 * transform is also applied to touches, a pointer handler *inside* a page item receives positions
 * in that page's own unscaled layout pixels at any zoom — which is what lets the drawing layer
 * ignore zoom and scroll entirely.
 *
 * Coordinate math (screen = what the finger touches, local = the list's unscaled layout):
 * - x: `screenX = W/2 + (localX - W/2) * scale + offsetX`
 * - y: `screenY = H/2 + (localY - H/2) * scale`, with `localY` shifted by the list's scroll.
 * To keep the content under the pinch centre still while the scale goes from `s` to `s'`, the
 * offset becomes `cx - (cx - offsetX) * s'/s` and the list scrolls by `cy/s - cy/s'` (cx, cy =
 * pinch centre relative to the screen centre). [offsetX] is clamped to `±W·(s-1)/2` so the page
 * edges never move inside the screen.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize

/**
 * Current zoom of a page list.
 *
 * @param initialScale zoom to start with, clamped to [minScale]..[maxScale].
 * @property minScale smallest zoom (1 = pages fit the width).
 * @property maxScale largest zoom.
 */
@Stable
class PageListZoomState(
    initialScale: Float = DEFAULT_MIN_SCALE,
    val minScale: Float = DEFAULT_MIN_SCALE,
    val maxScale: Float = DEFAULT_MAX_SCALE
) {

    /** Current zoom; 1 = pages fit the width. */
    var scale by mutableFloatStateOf(initialScale.coerceIn(minScale, maxScale))
        private set

    /** Sideways shift of the scaled list in screen pixels; 0 at fit width. */
    var offsetX by mutableFloatStateOf(0f)
        private set

    /** True when zoomed in noticeably (a double tap then zooms out). */
    val isZoomedIn: Boolean get() = scale > minScale * ZOOMED_IN_FACTOR

    /**
     * Applies one pinch / two-finger pan step.
     *
     * @param centroid pinch centre in screen pixels, relative to the list's top-left corner.
     * @param pan finger movement since the last step, in screen pixels (both axes).
     * @param zoomChange scale factor since the last step (1 = no change).
     * @param viewport the list's size in pixels.
     * @return how far the list must scroll (positive = towards the end, in list pixels) to keep
     *   the content under the fingers; pass it to `LazyListState.dispatchRawDelta`.
     */
    fun transform(centroid: Offset, pan: Offset, zoomChange: Float, viewport: IntSize): Float {
        val old = scale
        val new = (old * zoomChange).coerceIn(minScale, maxScale)
        val cx = centroid.x - viewport.width / 2f
        val cy = centroid.y - viewport.height / 2f
        scale = new
        offsetX = clampOffset(cx - (cx - offsetX) * (new / old) + pan.x, new, viewport.width)
        // Keep the point under the centre in place, then follow the fingers vertically.
        return cy / old - cy / new - pan.y / new
    }

    /**
     * Moves the zoomed list sideways by [dx] screen pixels (one-finger pan in a "hand" mode;
     * vertical movement is left to the list's own scrolling).
     *
     * @param viewportWidth the list's width in pixels.
     */
    fun panBy(dx: Float, viewportWidth: Int) {
        offsetX = clampOffset(offsetX + dx, scale, viewportWidth)
    }

    /**
     * Animates to [target] zoom around [centroid] (double tap).
     *
     * @param viewport the list's size in pixels.
     * @param spec the theme's animation (instant when "Remove animations" is on).
     * @param onScroll receives each frame's scroll correction (see [transform]).
     */
    suspend fun animateTo(
        target: Float,
        centroid: Offset,
        viewport: IntSize,
        spec: AnimationSpec<Float>,
        onScroll: (Float) -> Unit
    ) {
        var last = scale
        animate(initialValue = scale, targetValue = target, animationSpec = spec) { value, _ ->
            onScroll(transform(centroid, Offset.Zero, value / last, viewport))
            last = value
        }
    }

    /** Double tap: zoomed in → back to fit width; at fit width → [DOUBLE_TAP_SCALE] (within range). */
    fun doubleTapTarget(): Float = if (isZoomedIn) minScale else DOUBLE_TAP_SCALE.coerceAtMost(maxScale)

    private fun clampOffset(value: Float, scale: Float, viewportWidth: Int): Float {
        val max = viewportWidth * (scale - 1f) / 2f
        return value.coerceIn(-max, max)
    }

    /** Default limits, shared with callers that build their own state. */
    companion object {
        /** Fit width. */
        const val DEFAULT_MIN_SCALE = 1f

        /** Five times fit width (the viewer's limit too). */
        const val DEFAULT_MAX_SCALE = 5f

        /** Zoom reached by a double tap at fit width. */
        private const val DOUBLE_TAP_SCALE = 2.5f

        /** Above min × this counts as zoomed in (absorbs float noise after zooming out). */
        private const val ZOOMED_IN_FACTOR = 1.05f
    }
}
