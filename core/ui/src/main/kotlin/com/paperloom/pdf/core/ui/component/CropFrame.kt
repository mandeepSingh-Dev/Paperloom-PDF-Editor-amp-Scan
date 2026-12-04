/**
 * The crop frame drawn over a picture (`core:ui`, component, Phase 10; canvas `Scan`'s corner
 * handles, "Tap to crop" on `ImagesToPdf`).
 *
 * Lay it over a [PhotoView] with the same bounds (`Modifier.matchParentSize()` in a `Box`): it
 * dims everything outside the kept area, outlines it, and draws a round handle at each corner
 * (canvas: indigo dot with a white ring). Dragging a corner moves that corner; dragging inside the
 * frame moves the whole frame. The frame never gets smaller than `CropRect.MIN_SIZE` on a side or
 * leaves the picture. Values are fractions of the shown picture, so they don't depend on the
 * view's size. Used by the crop editor of Images to PDF and Scan review (one dialog in
 * `feature:tools-create`); a kit piece because it is generic picture UI (ADR-009).
 *
 * TalkBack: the frame is one element described by [contentDescription] with its kept size; the
 * editor offers a "Reset crop" button next to it, since corner dragging has no accessible
 * equivalent.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.hypot

/** Which part of the frame a drag holds. */
private enum class CropGrip { TopLeft, TopRight, BottomLeft, BottomRight, Move }

/**
 * Crop frame.
 *
 * @param crop the kept area, in fractions of the picture.
 * @param onCropChange called while dragging with the new area (already clamped).
 * @param contentDescription TalkBack text ("Crop area, 80% by 60%").
 * @param modifier must give the frame the picture's exact bounds.
 */
@Composable
fun CropFrame(
    crop: CropRect,
    onCropChange: (CropRect) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val latestCrop by rememberUpdatedState(crop)
    val latestOnChange by rememberUpdatedState(onCropChange)
    var grip by remember { mutableStateOf<CropGrip?>(null) }
    val accent = colors.primary
    val ring = colors.onGradient
    val dim = colors.scrim
    Canvas(
        modifier = modifier
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(Unit) {
                val touch = sizes.cropHandleTouch.toPx()
                detectDragGestures(
                    onDragStart = { start ->
                        grip = gripAt(latestCrop, start, size.width.toFloat(), size.height.toFloat(), touch)
                    },
                    onDragEnd = { grip = null },
                    onDragCancel = { grip = null },
                    onDrag = { change, amount ->
                        val held = grip ?: return@detectDragGestures
                        change.consume()
                        val dx = amount.x / size.width
                        val dy = amount.y / size.height
                        latestOnChange(dragged(latestCrop, held, dx, dy))
                    }
                )
            }
    ) {
        val frame = Rect(
            left = crop.left * size.width,
            top = crop.top * size.height,
            right = crop.right * size.width,
            bottom = crop.bottom * size.height
        )
        // Dim outside the frame: the whole area minus the frame (even-odd fill).
        val outside = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addRect(frame)
        }
        drawPath(outside, dim)
        drawRect(ring, topLeft = frame.topLeft, size = frame.size, style = Stroke(width = sizes.border.toPx() * 2))
        val radius = sizes.cropHandle.toPx() / 2
        listOf(frame.topLeft, frame.topRight, frame.bottomLeft, frame.bottomRight).forEach { corner ->
            drawCircle(ring, radius = radius, center = corner)
            drawCircle(accent, radius = radius * HANDLE_INNER, center = corner)
        }
    }
}

/** The corner within [touch] px of [point], else Move when inside the frame, else nothing. */
private fun gripAt(crop: CropRect, point: Offset, width: Float, height: Float, touch: Float): CropGrip? {
    val corners = listOf(
        CropGrip.TopLeft to Offset(crop.left * width, crop.top * height),
        CropGrip.TopRight to Offset(crop.right * width, crop.top * height),
        CropGrip.BottomLeft to Offset(crop.left * width, crop.bottom * height),
        CropGrip.BottomRight to Offset(crop.right * width, crop.bottom * height)
    )
    val nearest = corners.minBy { (_, corner) -> hypot(corner.x - point.x, corner.y - point.y) }
    if (hypot(nearest.second.x - point.x, nearest.second.y - point.y) <= touch) return nearest.first
    val inside = point.x in crop.left * width..crop.right * width && point.y in crop.top * height..crop.bottom * height
    return if (inside) CropGrip.Move else null
}

/**
 * [crop] after dragging [grip] by ([dx], [dy]) fractions. Corners stop [CropRect.MIN_SIZE] short
 * of the opposite edge; Move slides the frame without resizing it, stopping at the picture's edges.
 */
private fun dragged(crop: CropRect, grip: CropGrip, dx: Float, dy: Float): CropRect {
    val min = CropRect.MIN_SIZE
    return when (grip) {
        CropGrip.TopLeft -> crop.copy(
            left = (crop.left + dx).coerceIn(0f, crop.right - min),
            top = (crop.top + dy).coerceIn(0f, crop.bottom - min)
        )

        CropGrip.TopRight -> crop.copy(
            right = (crop.right + dx).coerceIn(crop.left + min, 1f),
            top = (crop.top + dy).coerceIn(0f, crop.bottom - min)
        )

        CropGrip.BottomLeft -> crop.copy(
            left = (crop.left + dx).coerceIn(0f, crop.right - min),
            bottom = (crop.bottom + dy).coerceIn(crop.top + min, 1f)
        )

        CropGrip.BottomRight -> crop.copy(
            right = (crop.right + dx).coerceIn(crop.left + min, 1f),
            bottom = (crop.bottom + dy).coerceIn(crop.top + min, 1f)
        )

        CropGrip.Move -> {
            val moveX = dx.coerceIn(-crop.left, 1f - crop.right)
            val moveY = dy.coerceIn(-crop.top, 1f - crop.bottom)
            CropRect(crop.left + moveX, crop.top + moveY, crop.right + moveX, crop.bottom + moveY)
        }
    }
}

/** Share of the handle filled with the accent colour (the rest is the white ring). */
private const val HANDLE_INNER = 0.62f

@PreviewLightDark
@Composable
private fun CropFramePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            Box(modifier = Modifier.size(PaperloomTheme.sizes.imageTileHeight * 2)) {
                CropFrame(
                    crop = CropRect(0.1f, 0.15f, 0.85f, 0.9f),
                    onCropChange = {},
                    contentDescription = "Crop area",
                    modifier = Modifier.size(PaperloomTheme.sizes.imageTileHeight * 2)
                )
            }
        }
    }
}
