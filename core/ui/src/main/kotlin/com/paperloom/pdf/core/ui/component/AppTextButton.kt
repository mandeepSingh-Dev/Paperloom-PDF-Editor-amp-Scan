/**
 * Low-emphasis text-only button (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * For dialog actions, "Skip", "Undo" in snackbars and inline links. Debounced, press-scaled and
 * at least 48 dp tall like every button.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Text button.
 *
 * @param text button label.
 * @param onClick runs at most once per debounce window.
 * @param modifier size and position.
 * @param enabled false dims the label and blocks clicks.
 * @param color label colour; brand primary by default, `colors.accent` for destructive actions
 *   such as "Delete", `colors.inversePrimary` on snackbars.
 */
@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = PaperloomTheme.colors.primary
) {
    val contentColor = if (enabled) color else color.copy(alpha = ComponentDefaults.DISABLED_ALPHA)
    ButtonContainer(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(PaperloomTheme.radii.sm),
        rippleColor = contentColor,
        minHeight = PaperloomTheme.spacing.minTouchTarget,
        horizontalPadding = PaperloomTheme.spacing.sm,
        modifier = modifier
    ) {
        Text(
            text = text,
            color = contentColor,
            style = PaperloomTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewLightDark
@Composable
private fun AppTextButtonPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Row(modifier = Modifier.padding(PaperloomTheme.spacing.md)) {
                AppTextButton(text = "Cancel", onClick = {})
                AppTextButton(text = "Delete", onClick = {}, color = PaperloomTheme.colors.accent)
                AppTextButton(text = "Skip", onClick = {}, enabled = false)
            }
        }
    }
}
