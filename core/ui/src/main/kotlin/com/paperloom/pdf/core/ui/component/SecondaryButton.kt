/**
 * Outlined button for the second most important action (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Pairs with `PrimaryButton` ("Cancel" next to "Save", "Choose another file" under "Retry").
 * Press scale and debounced click like every button.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Outlined button in the brand colour.
 *
 * @param text button label.
 * @param onClick runs at most once per debounce window.
 * @param modifier size and position.
 * @param enabled false greys the outline and label and blocks clicks.
 * @param color outline and label colour; null = the brand colour. Pass `colors.onGradient` on a
 *   gradient background (the Processing screen's Cancel, P7.5).
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color? = null
) {
    val colors = PaperloomTheme.colors
    val shape = buttonShape()
    val contentColor = if (enabled) color ?: colors.primary else colors.contentMuted
    val borderColor = if (enabled) color ?: colors.primary else colors.outline
    ButtonContainer(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        rippleColor = contentColor,
        minHeight = PaperloomTheme.sizes.buttonHeight,
        horizontalPadding = PaperloomTheme.spacing.lg,
        modifier = modifier,
        backgroundModifier = Modifier.border(PaperloomTheme.sizes.border, borderColor, shape)
    ) {
        Text(
            text = text,
            color = contentColor,
            style = PaperloomTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewLightDark
@Composable
private fun SecondaryButtonPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                SecondaryButton(text = "Choose another file", onClick = {}, modifier = Modifier.fillMaxWidth())
                SecondaryButton(
                    text = "Choose another file",
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false
                )
            }
        }
    }
}
