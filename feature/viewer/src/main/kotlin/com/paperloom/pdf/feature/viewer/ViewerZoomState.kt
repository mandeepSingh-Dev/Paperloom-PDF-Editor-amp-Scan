/**
 * Zoom and horizontal pan of the viewer's page list (`feature:viewer`, P6.1).
 *
 * A UI state holder (like `LazyListState`): it changes every frame during a pinch, so it lives in
 * the composition, not in `ViewerUiState`. Only the settled zoom goes to the ViewModel.
 *
 * How zoom works: the whole `LazyColumn` is scaled with a `graphicsLayer` around its centre, and
 * shifted sideways by [offsetX]. Vertical movement is never a translation: it is list scrolling, so
 * fling, page tracking and "render only what's visible" keep working at any zoom. Because the
 * scale is around the centre, the list item under the screen centre is also the item at the
 * list's own centre, which makes page tracking zoom-independent.
 *
 * Coordinate math (screen = what the finger touches, local = the list's unscaled layout):
 * - x: `screenX = W/2 + (localX - W/2) * scale + offsetX`
 * - y: `screenY = H/2 + (localY - H/2) * scale`, with `localY` shifted by the list's scroll.
 * To keep the content under the pinch centre still while the scale goes from `s` to `s'`, the
 * offset becomes `cx - (cx - offsetX) * s'/s` and the list scrolls by `cy/s - cy/s'` (cx, cy =
 * pinch centre relative to the screen centre). [offsetX] is clamped to `±W·(s-1)/2` so the page
 * edges never move inside the screen.
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize

/**
 * Current zoom of the page list.
 *
 * @param initialScale zoom to start with (the remembered one), clamped to the allowed range.
 */
@Stable
class ViewerZoomState(initialScale: Float) {

    /** 1 = pages fit the width; up to [ViewerViewModel.MAX_ZOOM]. */
    var scale by mutableFloatStateOf(initialScale.coerceIn(ViewerViewModel.MIN_ZOOM, ViewerViewModel.MAX_ZOOM))
        private set

    /** Sideways shift of the scaled list in screen pixels; 0 at fit width. */
    var offsetX by mutableFloatStateOf(0f)
        private set

    /** True when zoomed in noticeably (pages need sharper bitmaps, a double tap zooms out). */
    val isZoomedIn: Boolean get() = scale > ZOOMED_IN_THRESHOLD

    /**
     * Applies one pinch step.
     *
     * @param centroid pinch centre in screen pixels, relative to the list's top-left corner.
     * @param pan finger movement since the last step, in screen pixels.
     * @param zoomChange scale factor since the last step (1 = no change).
     * @param viewport the list's size in pixels.
     * @return how far the list must scroll (positive = towards the end, in list pixels) to keep
     *   the content under the fingers; pass it to `LazyListState.dispatchRawDelta`.
     */
    fun transform(centroid: Offset, pan: Offset, zoomChange: Float, viewport: IntSize): Float {
        val old = scale
        val new = (old * zoomChange).coerceIn(ViewerViewModel.MIN_ZOOM, ViewerViewModel.MAX_ZOOM)
        val cx = centroid.x - viewport.width / 2f
        val cy = centroid.y - viewport.height / 2f
        scale = new
        offsetX = clampOffset(cx - (cx - offsetX) * (new / old) + pan.x, new, viewport.width)
        // Keep the point under the centre in place, then follow the fingers vertically.
        return cy / old - cy / new - pan.y / new
    }

    /**
     * Moves the zoomed list sideways by [dx] screen pixels (one-finger pan; vertical movement is
     * left to the list's own scrolling).
     */
    fun panBy(dx: Float, viewportWidth: Int) {
        offsetX = clampOffset(offsetX + dx, scale, viewportWidth)
    }

    /**
     * Animates to [target] zoom around [centroid] (double tap).
     *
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

    /** Double tap: zoomed in → back to fit width; at fit width → [DOUBLE_TAP_SCALE]. */
    fun doubleTapTarget(): Float = if (isZoomedIn) ViewerViewModel.MIN_ZOOM else DOUBLE_TAP_SCALE

    private fun clampOffset(value: Float, scale: Float, viewportWidth: Int): Float {
        val max = viewportWidth * (scale - 1f) / 2f
        return value.coerceIn(-max, max)
    }

    private companion object {
        /** Zoom reached by a double tap at fit width. */
        const val DOUBLE_TAP_SCALE = 2.5f

        /** Below this the list counts as "fit width" (absorbs float noise after zooming out). */
        const val ZOOMED_IN_THRESHOLD = 1.05f
    }
}
