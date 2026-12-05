/**
 * The layer over one page that shows and moves placed signatures (`feature:sign`, P12.2, canvas
 * `SignPlacement`).
 *
 * Each signature is its transparent PNG drawn by the kit `PhotoView` at its page-space box (points ×
 * layout pixels per point). The selected one gets the canvas look: a dashed rounded box, round
 * handles on its corners and a red ✕ just above its top-right corner.
 *
 * Gestures (one handler per page, in the Main pass, so it sees a touch before the page list):
 * - a finger down on a corner handle of the selected signature drags that corner (ratio locked);
 * - a finger down on a signature selects it and drags it; a second finger then pinches it;
 * - anywhere else the touch is left alone, so one finger scrolls the list; a tap there clears the
 *   selection. The ✕ is skipped too, so its own button gets the tap.
 * Every drag frame is sent as one small event (page points), applied by `SignPlacements.kt`.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PageRect
import com.paperloom.pdf.core.ui.component.PhotoView
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.roundToInt
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Placed signatures on one page and their gestures.
 *
 * @param geometry the page's geometry (its displayed width sets the points → pixels scale).
 * @param placed the signatures that show on this page.
 * @param selectedId the selected signature, or null.
 * @param onEvent receives selection, drag, pinch, corner and remove events.
 * @param modifier the page's bounds (`matchParentSize` over the page image).
 */
@Composable
internal fun PlacementLayer(
    geometry: PageGeometry,
    placed: List<PlacedSignature>,
    selectedId: Long?,
    onEvent: (SignEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val touch = with(density) {
        TouchSizes(
            handleRadiusPx = PaperloomTheme.spacing.minTouchTarget.toPx() / 2f,
            removeLiftPx = PaperloomTheme.sizes.signatureRemove.toPx()
        )
    }
    // The handler is keyed on the scale only; it reads the latest signatures through these, so a
    // drag isn't restarted by the state changes it causes itself.
    val currentPlaced by rememberUpdatedState(placed)
    val currentSelected by rememberUpdatedState(selectedId)
    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val pxPerPoint = constraints.maxWidth / geometry.displayedWidth
        Box(
            modifier = Modifier
                .matchParentSize()
                .placementGestures(pxPerPoint, touch, { Targets(currentPlaced, currentSelected) }, onEvent)
        )
        placed.forEach { signature ->
            key(signature.id) { PlacedImage(signature = signature, pxPerPoint = pxPerPoint) }
        }
        placed.firstOrNull { it.id == selectedId }?.let { selected ->
            SelectionFrame(rect = selected.rect, pxPerPoint = pxPerPoint, modifier = Modifier.matchParentSize())
            RemoveButton(
                rect = selected.rect,
                pxPerPoint = pxPerPoint,
                liftPx = touch.removeLiftPx,
                onClick = { onEvent(SignPlaceEvent.Removed(selected.id)) }
            )
        }
    }
}

/** One signature's PNG at its box (the box has the PNG's ratio, so nothing is stretched). */
@Composable
private fun PlacedImage(signature: PlacedSignature, pxPerPoint: Float) {
    val density = LocalDensity.current
    val rect = signature.rect
    PhotoView(
        model = signature.imageUri,
        contentDescription = stringResource(R.string.sign_cd_placed),
        modifier = Modifier
            .offset { IntOffset((rect.left * pxPerPoint).roundToInt(), (rect.top * pxPerPoint).roundToInt()) }
            .size(
                width = with(density) { (rect.width * pxPerPoint).toDp() },
                height = with(density) { (rect.height * pxPerPoint).toDp() }
            )
    )
}

/** The selected signature's dashed rounded box and its four round corner handles (canvas look). */
@Composable
private fun SelectionFrame(rect: PageRect, pxPerPoint: Float, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val radius = PaperloomTheme.radii.sm
    Canvas(modifier = modifier) {
        val stroke = sizes.annotateSelectionStroke.toPx()
        val dash = sizes.annotateSelectionDash.toPx()
        val left = rect.left * pxPerPoint
        val top = rect.top * pxPerPoint
        val width = rect.width * pxPerPoint
        val height = rect.height * pxPerPoint
        drawRoundRect(
            color = colors.primary,
            topLeft = Offset(left, top),
            size = Size(width, height),
            cornerRadius = CornerRadius(radius.toPx()),
            style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
        )
        val handle = sizes.annotateHandle.toPx() / 2f
        for (corner in PlaceCorner.entries) {
            val center = cornerOffset(rect, corner, pxPerPoint)
            drawCircle(colors.surface, handle, center)
            drawCircle(colors.primary, handle, center, style = Stroke(width = stroke))
        }
    }
}

/**
 * The red ✕ that removes the selected signature, centred [liftPx] above its top-right corner, with
 * a 48 dp touch target (the gesture handler leaves that area to it).
 */
@Composable
private fun RemoveButton(rect: PageRect, pxPerPoint: Float, liftPx: Float, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val target = PaperloomTheme.spacing.minTouchTarget
    val center = removeCenter(rect, pxPerPoint, liftPx)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .offset {
                val half = target.roundToPx() / 2
                IntOffset(center.x.roundToInt() - half, center.y.roundToInt() - half)
            }
            .size(target)
            .pressScale(interaction)
            .clip(CircleShape)
            .debouncedClickable(role = Role.Button, interactionSource = interaction, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(R.string.sign_remove),
            tint = colors.onPrimary,
            modifier = Modifier
                .size(PaperloomTheme.sizes.signatureRemove)
                .background(colors.error, CircleShape)
                .padding(PaperloomTheme.spacing.xs)
        )
    }
}

/**
 * Touch sizes of the layer, in pixels; a data class so it can key the gesture handler.
 *
 * @property handleRadiusPx how close to a corner a finger must land to grab its handle.
 * @property removeLiftPx how far above the top-right corner the ✕ sits.
 */
private data class TouchSizes(val handleRadiusPx: Float, val removeLiftPx: Float)

/**
 * What the gesture handler hit-tests against, read fresh at each finger down.
 *
 * @property placed the signatures on this page.
 * @property selectedId the selected one, or null.
 */
private class Targets(val placed: List<PlacedSignature>, val selectedId: Long?)

/**
 * What a finger down grabbed.
 *
 * @property id the signature.
 * @property corner the handle, or null for the whole signature.
 */
private class Grab(val id: Long, val corner: PlaceCorner?)

/** The handler described in the file header. */
private fun Modifier.placementGestures(
    pxPerPoint: Float,
    touch: TouchSizes,
    targets: () -> Targets,
    onEvent: (SignEvent) -> Unit
): Modifier = pointerInput(pxPerPoint, touch) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val grab = findGrab(down.position, pxPerPoint, touch, targets())
        if (grab == null) {
            // Not ours: the list may scroll. A tap that stayed put clears the selection.
            val up = waitForUpOrCancellation()
            if (up != null && (up.position - down.position).getDistance() < viewConfiguration.touchSlop) {
                onEvent(SignPlaceEvent.PageTapped)
            }
        } else {
            down.consume()
            onEvent(SignPlaceEvent.Selected(grab.id))
            trackGrab(grab, pxPerPoint, onEvent)
        }
    }
}

/**
 * Follows a grabbed signature until every finger is up: one finger drags it (or its corner), two
 * fingers pinch it. Every change is consumed, so the list doesn't scroll meanwhile.
 */
private suspend fun AwaitPointerEventScope.trackGrab(grab: Grab, pxPerPoint: Float, onEvent: (SignEvent) -> Unit) {
    do {
        val event = awaitPointerEvent()
        val fingers = event.changes.count { it.pressed }
        if (fingers >= 2) {
            val zoom = event.calculateZoom()
            if (zoom != 1f) onEvent(SignPlaceEvent.Scaled(grab.id, zoom))
        } else if (fingers == 1) {
            val pan = event.calculatePan() / pxPerPoint
            if (pan != Offset.Zero) onEvent(dragEvent(grab, pan))
        }
        event.changes.forEach(PointerInputChange::consume)
    } while (event.changes.any { it.pressed })
}

/** A one-finger drag of [grab] by [pan] page points: its corner, or the whole signature. */
private fun dragEvent(grab: Grab, pan: Offset): SignPlaceEvent = grab.corner
    ?.let { SignPlaceEvent.CornerDragged(grab.id, it, pan.x, pan.y) }
    ?: SignPlaceEvent.Moved(grab.id, pan.x, pan.y)

/**
 * What a finger down at [position] (layer pixels) grabs: the ✕ area grabs nothing (its button takes
 * the tap), then a corner handle of the selection, then the topmost signature under the finger.
 */
private fun findGrab(position: Offset, pxPerPoint: Float, touch: TouchSizes, targets: Targets): Grab? {
    val selected = targets.placed.firstOrNull { it.id == targets.selectedId }
    val reach = touch.handleRadiusPx
    val onRemove = selected != null &&
        (removeCenter(selected.rect, pxPerPoint, touch.removeLiftPx) - position).getDistance() <= reach
    val corner = selected?.let { chosen ->
        PlaceCorner.entries.firstOrNull { corner ->
            (cornerOffset(chosen.rect, corner, pxPerPoint) - position).getDistance() <= reach
        }
    }
    // Page points under the finger; the topmost (last placed) signature there wins.
    val x = position.x / pxPerPoint
    val y = position.y / pxPerPoint
    val under = targets.placed.lastOrNull { placed ->
        x in placed.rect.left..placed.rect.right && y in placed.rect.top..placed.rect.bottom
    }
    return when {
        onRemove -> null
        selected != null && corner != null -> Grab(selected.id, corner)
        under != null -> Grab(under.id, null)
        else -> null
    }
}

/** [corner] of [rect] in layer pixels. */
private fun cornerOffset(rect: PageRect, corner: PlaceCorner, pxPerPoint: Float): Offset = Offset(
    (if (corner.isLeft) rect.left else rect.right) * pxPerPoint,
    (if (corner.isTop) rect.top else rect.bottom) * pxPerPoint
)

/** Centre of the ✕: [liftPx] above the top-right corner of [rect], in layer pixels. */
private fun removeCenter(rect: PageRect, pxPerPoint: Float, liftPx: Float): Offset =
    Offset(rect.right * pxPerPoint, rect.top * pxPerPoint - liftPx)
