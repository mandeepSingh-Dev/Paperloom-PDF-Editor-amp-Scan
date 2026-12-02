/**
 * Labelled on/off setting row (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * The whole row is the touch target (debounced, ≥ 48 dp), not just the small switch, and TalkBack
 * reads label, description and on/off state as one item.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * A setting with a switch.
 *
 * @param checked current state.
 * @param onCheckedChange called with the new state when the row is tapped (debounced).
 * @param label setting name.
 * @param modifier position; the row fills the width.
 * @param description optional second line explaining the setting.
 * @param enabled false greys the row and ignores taps.
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val textColor = if (enabled) colors.content else colors.content.copy(alpha = ComponentDefaults.DISABLED_ALPHA)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .debouncedClickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            // The switch itself has no click handler (the row toggles), so the state is set here.
            .semantics { toggleableState = ToggleableState(checked) }
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = PaperloomTheme.typography.bodyLarge, color = textColor)
            if (description != null) {
                Text(text = description, style = PaperloomTheme.typography.bodySmall, color = colors.contentMuted)
            }
        }
        Spacer(modifier = Modifier.width(spacing.md))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                checkedBorderColor = colors.primary,
                uncheckedThumbColor = colors.contentMuted,
                uncheckedTrackColor = colors.surfaceVariant,
                uncheckedBorderColor = colors.outline
            )
        )
    }
}

@PreviewLightDark
@Composable
private fun AppSwitchPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column {
                AppSwitch(checked = true, onCheckedChange = {}, label = "Keep screen on")
                AppSwitch(
                    checked = false,
                    onCheckedChange = {},
                    label = "Dark mode",
                    description = "Follow the system setting"
                )
                AppSwitch(checked = false, onCheckedChange = {}, label = "Disabled", enabled = false)
            }
        }
    }
}
