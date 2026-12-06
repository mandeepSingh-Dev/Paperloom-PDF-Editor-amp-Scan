/**
 * HSV, hex and recent ink selection sheet for feature:annotate.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import android.graphics.Color as AndroidColor

/**
 * Drafts a colour and only sends the choice when Select is tapped.
 * @param initialArgb currently active ink.
 * @param recent most recently applied inks.
 * @param onEvent receives dismiss or confirmed colour.
 * @param modifier applied to the sheet.
 */
@Composable
internal fun AnnotationColourPicker(
    initialArgb: Int,
    recent: List<Int>,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    AppBottomSheet(
        title = stringResource(R.string.annotate_colour_picker),
        onDismissRequest = { onEvent(AnnotatePanelEvent.Close) },
        modifier = modifier
    ) {
        ColourPickerContent(initialArgb, recent, onEvent)
    }
}

@Composable
private fun ColourPickerContent(
    initialArgb: Int,
    recent: List<Int>,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    var colour by remember { mutableStateOf(Hsv.fromArgb(initialArgb)) }
    var hex by remember { mutableStateOf(initialArgb.hex()) }
    val spacing = PaperloomTheme.spacing
    val update = { next: Hsv ->
        colour = next
        hex = next.argb.hex()
    }
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        ColourPlane(colour, onPick = { x, y -> update(colour.copy(saturation = x, value = 1f - y)) })
        val hueLabel = stringResource(R.string.annotate_colour_hue)
        Text(hueLabel)
        Slider(
            value = colour.hue,
            valueRange = 0f..MAX_HUE,
            onValueChange = { update(colour.copy(hue = it)) },
            modifier = Modifier.semantics { contentDescription = hueLabel }
        )
        OutlinedTextField(
            value = hex,
            onValueChange = {
                hex = it.take(HEX_DIGITS + 1)
                hex.parseHex()?.let { argb -> colour = Hsv.fromArgb(argb) }
            },
            label = { Text(stringResource(R.string.annotate_colour_hex)) },
            isError = hex.parseHex() == null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (recent.isNotEmpty()) RecentColours(recent) { update(Hsv.fromArgb(it)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            AppTextButton(
                text = stringResource(R.string.annotate_colour_cancel),
                onClick = { onEvent(AnnotatePanelEvent.Close) }
            )
            PrimaryButton(
                text = stringResource(R.string.annotate_colour_select),
                enabled = hex.parseHex() != null,
                onClick = { hex.parseHex()?.let { onEvent(AnnotatePanelEvent.ChooseColour(it)) } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ColourPlane(colour: Hsv, modifier: Modifier = Modifier, onPick: (Float, Float) -> Unit) {
    val pick by rememberUpdatedState(onPick)
    val ring = PaperloomTheme.spacing.sm
    val stroke = PaperloomTheme.spacing.xxs
    val saturated = Color(Hsv(colour.hue, 1f, 1f).argb)
    Canvas(
        modifier.fillMaxWidth()
            .height(PaperloomTheme.sizes.heroCardHeight)
            .clip(RoundedCornerShape(PaperloomTheme.radii.sm))
            .pointerInput(Unit) {
                detectTapGestures {
                    pick((it.x / size.width).coerceIn(0f, 1f), (it.y / size.height).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val point = change.position
                    pick((point.x / size.width).coerceIn(0f, 1f), (point.y / size.height).coerceIn(0f, 1f))
                }
            }
    ) {
        // HSV saturation blends from white to the hue, then value blends that result to black.
        drawRect(Brush.horizontalGradient(listOf(Color.White, saturated)))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val marker = Offset(size.width * colour.saturation, size.height * (1f - colour.value))
        drawCircle(Color.Black, ring.toPx(), marker, style = Stroke(stroke.toPx()))
        drawCircle(Color.White, ring.toPx(), marker, style = Stroke(stroke.toPx() / 2))
    }
}

@Composable
private fun RecentColours(recent: List<Int>, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Column(modifier) {
        Text(stringResource(R.string.annotate_colour_recent))
        recent.chunked(SWATCHES_PER_ROW).forEach { row ->
            Row {
                row.forEach { argb ->
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier.size(PaperloomTheme.spacing.minTouchTarget).pressScale(interaction)
                            .debouncedClickable(
                                role = Role.Button,
                                interactionSource = interaction,
                                onClick = { onSelect(argb) }
                            )
                            .semantics { contentDescription = argb.hex() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(PaperloomTheme.spacing.lg).background(Color(argb), CircleShape))
                    }
                }
            }
        }
    }
}

@Preview
@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ColourPickerPreview() {
    PaperloomTheme { ColourPickerContent(AndroidColor.BLUE, listOf(AndroidColor.BLUE), {}) }
}

private data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    val argb: Int get() = AndroidColor.HSVToColor(floatArrayOf(hue % MAX_HUE, saturation, value))

    companion object {
        fun fromArgb(argb: Int): Hsv {
            val values = FloatArray(HSV_COMPONENTS)
            AndroidColor.colorToHSV(argb, values)
            return Hsv(values[0], values[1], values[2])
        }
    }
}

private fun Int.hex(): String = "#" + (this and RGB_MASK).toString(HEX_BASE).padStart(HEX_DIGITS, '0').uppercase()

private fun String.parseHex(): Int? = removePrefix("#").takeIf { it.length == HEX_DIGITS && it.all(::isHexDigit) }
    ?.toIntOrNull(HEX_BASE)?.or(OPAQUE_ALPHA)

private fun isHexDigit(char: Char): Boolean = char in '0'..'9' || char.lowercaseChar() in 'a'..'f'

private const val SWATCHES_PER_ROW = 4
private const val HEX_DIGITS = 6
private const val HEX_BASE = 16
private const val HSV_COMPONENTS = 3
private const val RGB_MASK = 0x00FFFFFF
private const val OPAQUE_ALPHA = -0x1000000
private const val MAX_HUE = 360f
