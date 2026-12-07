/**
 * The signature drawing pad (`feature:sign`, P12.1, canvas `Sign`).
 *
 * Paper-white box (white in both themes: the ink ends up on white paper) with the dotted "sign
 * above" line, the hint and the three ink dots. One finger draws with the [VelocityPen]; the stroke
 * under the finger is kept in this composition (it changes every frame) and sent to the ViewModel
 * once, on finger up. Every touch is consumed, so drawing downwards never drags the bottom sheet
 * the pad sits in.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.paperloom.pdf.core.model.signature.SignatureStroke
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * The pad.
 *
 * @param strokes finished strokes to show, in pad pixels.
 * @param inkIndex the chosen ink (index into `PaperloomInks.signatureSwatches`).
 * @param onEvent receives `PadMeasured`, `StrokeFinished` and `InkSelected`.
 * @param modifier width and position; the height comes from `sizes.signaturePadHeight`.
 */
@Composable
internal fun SignaturePad(
    strokes: List<SignatureStroke>,
    inkIndex: Int,
    onEvent: (SignEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val sizes = PaperloomTheme.sizes
    val spacing = PaperloomTheme.spacing
    val inks = PaperloomTheme.inks
    val currentOnEvent by rememberUpdatedState(onEvent)
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(sizes.signaturePadHeight)
            .clip(shape)
            .background(inks.paper)
            .border(sizes.border, PaperloomTheme.colors.outlineSubtle, shape)
    ) {
        PadCanvas(strokes = strokes, ink = inks.signatureSwatches[inkIndex], onEvent = currentOnEvent)
        Text(
            text = stringResource(R.string.sign_pad_hint),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = spacing.lg, bottom = spacing.xs),
            style = PaperloomTheme.typography.labelMedium,
            color = inks.signatureHint
        )
        InkDots(
            selectedIndex = inkIndex,
            onSelect = { currentOnEvent(SignEvent.InkSelected(it)) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(spacing.xxs)
        )
    }
}

/**
 * The drawing surface: the dotted line, the finished strokes and the one under the finger.
 *
 * @param ink the chosen ink colour.
 * @param onEvent receives `PadMeasured` and `StrokeFinished`.
 */
@Composable
private fun PadCanvas(
    strokes: List<SignatureStroke>,
    ink: Color,
    onEvent: (SignEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val sizes = PaperloomTheme.sizes
    val spacing = PaperloomTheme.spacing
    val guide = PaperloomTheme.inks.signatureGuide
    val density = LocalDensity.current
    val pen = remember(density) {
        with(density) {
            PenSpec(
                minWidthPx = sizes.signaturePenMin.toPx(),
                maxWidthPx = sizes.signaturePenMax.toPx(),
                fastPxPerMs = FAST_DP_PER_MS * density.density,
                minStepPx = spacing.xxs.toPx() / MIN_STEP_DIVISOR
            )
        }
    }
    var live by remember { mutableStateOf<LiveStroke?>(null) }
    val currentOnEvent by rememberUpdatedState(onEvent)
    val padDescription = stringResource(R.string.sign_pad_description)
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { currentOnEvent(SignEvent.PadMeasured(it.width.toFloat(), it.height.toFloat())) }
            .signatureInput(pen, onLive = { live = it }) { currentOnEvent(SignEvent.StrokeFinished(it)) }
            .semantics { contentDescription = padDescription }
    ) {
        val inset = spacing.lg.toPx()
        val lineY = size.height - spacing.xl.toPx()
        val dash = sizes.signatureBaseline.toPx() * DASH_FACTOR
        drawLine(
            color = guide,
            start = Offset(inset, lineY),
            end = Offset(size.width - inset, lineY),
            strokeWidth = sizes.signatureBaseline.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))
        )
        drawSignatureStrokes(strokes, ink)
        live?.let { drawStrokePoints(it.points, ink) }
    }
}

/**
 * The three signature ink dots, in canvas order (black, blue, red).
 *
 * @param selectedIndex index of the current ink.
 * @param onSelect receives the new ink index.
 * @param modifier overall row placement.
 */
@Composable
internal fun InkDots(selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val names = listOf(
        stringResource(R.string.sign_ink_black),
        stringResource(R.string.sign_ink_blue),
        stringResource(R.string.sign_ink_red)
    )
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)) {
        PaperloomTheme.inks.signatureSwatches.forEachIndexed { index, swatch ->
            InkDot(
                color = swatch,
                name = names.getOrElse(index) { names.last() },
                selected = index == selectedIndex,
                onClick = { onSelect(index) }
            )
        }
    }
}

/**
 * One ink dot (canvas: 26 dp, 48 dp touch target). The selected one gets a white gap and a ring
 * in its own colour, drawn behind so the layout doesn't move.
 */
@Composable
private fun InkDot(color: Color, name: String, selected: Boolean, onClick: () -> Unit) {
    val sizes = PaperloomTheme.sizes
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .debouncedClickable(
                onClickLabel = name,
                role = Role.RadioButton,
                interactionSource = interaction,
                onClick = onClick
            )
            .semantics {
                contentDescription = name
                this.selected = selected
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(sizes.signatureInkDot)
                .drawBehind {
                    if (selected) {
                        val ring = sizes.borderSelected.toPx()
                        val radius = size.minDimension / 2f + sizes.annotateSwatchGap.toPx() + ring / 2f
                        drawCircle(color = color, radius = radius, style = Stroke(width = ring))
                    }
                }
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Draws with one finger: [onLive] gets the stroke on every move (null when it ends) and
 * [onFinished] the finished stroke on finger up. Points are kept inside the pad. A second finger
 * doesn't start a new stroke; only the first finger is followed.
 */
private fun Modifier.signatureInput(
    pen: PenSpec,
    onLive: (LiveStroke?) -> Unit,
    onFinished: (SignatureStroke) -> Unit
): Modifier = pointerInput(pen) {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        val clampX = { x: Float -> x.coerceIn(0f, size.width.toFloat()) }
        val clampY = { y: Float -> y.coerceIn(0f, size.height.toFloat()) }
        var stroke = LiveStroke.start(clampX(down.position.x), clampY(down.position.y), down.uptimeMillis, pen)
        onLive(stroke)
        var lifted = false
        while (!lifted) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) {
                lifted = true
            } else {
                stroke = stroke.movedTo(clampX(change.position.x), clampY(change.position.y), change.uptimeMillis, pen)
                onLive(stroke)
            }
            // Consumed so the sheet behind never treats a downward stroke as a drag.
            change?.consume()
        }
        onLive(null)
        onFinished(stroke.toStroke())
    }
}

/** Finger speed (dp per millisecond) at which the pen draws its thinnest line. */
private const val FAST_DP_PER_MS = 3f

/** The smallest kept step is a quarter of the 4 dp spacing unit: 1 dp on screen. */
private const val MIN_STEP_DIVISOR = 4f

/** Dash and gap length of the "sign above" line, in multiples of its width (canvas: dotted). */
private const val DASH_FACTOR = 2f
