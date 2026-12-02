/**
 * Slider with a label and its current value (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Quality, opacity, font size. The value text is formatted by the caller (it knows the unit),
 * and TalkBack reads it as the slider's state instead of a raw fraction.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * A labelled slider.
 *
 * @param label what the slider sets, e.g. "Image quality".
 * @param value current value within [valueRange].
 * @param valueText [value] formatted for display, e.g. "80 %".
 * @param onValueChange called continuously while dragging.
 * @param modifier position; fills the width.
 * @param valueRange allowed values.
 * @param steps number of discrete stops between the ends; 0 for continuous.
 * @param enabled false greys the slider and blocks input.
 * @param onValueChangeFinished called once when the drag ends (e.g. to save the setting).
 */
@Composable
fun SliderWithValue(
    label: String,
    value: Float,
    valueText: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val colors = PaperloomTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = PaperloomTheme.typography.bodyLarge,
                color = colors.content
            )
            Text(text = valueText, style = PaperloomTheme.typography.labelLarge, color = colors.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { stateDescription = valueText },
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                activeTickColor = colors.onPrimary,
                inactiveTrackColor = colors.surfaceVariant,
                inactiveTickColor = colors.contentMuted
            )
        )
    }
}

@PreviewLightDark
@Composable
private fun SliderWithValuePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            SliderWithValue(
                label = "Image quality",
                value = 0.8f,
                valueText = "80 %",
                onValueChange = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.md)
            )
        }
    }
}
