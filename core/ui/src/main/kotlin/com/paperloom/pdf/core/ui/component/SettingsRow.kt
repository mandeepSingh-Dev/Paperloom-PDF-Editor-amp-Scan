/**
 * One row of a settings-style list (`core:ui`, component, P4K.4; canvas `Settings`).
 *
 * Optional gradient icon square, title and subtitle, optional current value and a chevron (or any trailing
 * content). Normally placed inside a [SettingsGroup].
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Settings row.
 *
 * @param title row label ("Appearance").
 * @param modifier position; fills the width.
 * @param icon optional glyph drawn white on [iconGradient].
 * @param iconGradient background of the icon square; brand gradient when null.
 * @param value current setting shown muted before the chevron ("System"); hidden when null.
 * @param onClick opens the setting (debounced); null makes the row static and hides the chevron.
 * @param showDivider draws a hairline under the row (every row in a group except the last).
 * @param subtitle optional supporting text below the title.
 * @param trailing replaces value + chevron with custom content (e.g. a switch).
 */
@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    iconGradient: GradientPair? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = false,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val click = if (onClick != null) Modifier.debouncedClickable(role = Role.Button, onClick = onClick) else Modifier
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(click)
                .heightIn(min = sizes.listRowHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            if (icon != null) SettingsIcon(icon, iconGradient)
            SettingsLabel(title, subtitle, Modifier.weight(1f))
            if (trailing != null) trailing() else ValueAndChevron(value = value, showChevron = onClick != null)
        }
        if (showDivider) HorizontalDivider(thickness = sizes.border, color = colors.divider)
    }
}

@Composable
private fun SettingsLabel(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val labelModifier = if (subtitle == null) modifier else modifier.padding(vertical = PaperloomTheme.spacing.xs)
    Column(modifier = labelModifier) {
        Text(
            text = title,
            style = PaperloomTheme.typography.bodyLarge,
            color = colors.content,
            maxLines = if (subtitle == null) 1 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
            Text(subtitle, style = PaperloomTheme.typography.bodySmall, color = colors.contentMuted)
        }
    }
}

/** Gradient rounded square with a white glyph. */
@Composable
private fun SettingsIcon(icon: Painter, gradient: GradientPair?) {
    val sizes = PaperloomTheme.sizes
    Box(
        modifier = Modifier
            .size(sizes.settingsIcon)
            .background(
                (gradient ?: PaperloomTheme.gradients.brand).linear(),
                RoundedCornerShape(PaperloomTheme.radii.md - PaperloomTheme.spacing.xxs / 2)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = PaperloomTheme.colors.onGradient,
            modifier = Modifier.size(sizes.settingsIconGlyph)
        )
    }
}

/** Muted current value and, for rows that open something, a chevron (one Row, one emitter). */
@Composable
private fun ValueAndChevron(value: String?, showChevron: Boolean) {
    val colors = PaperloomTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        if (value != null) {
            Text(text = value, style = PaperloomTheme.typography.bodyMedium, color = colors.contentMuted, maxLines = 1)
        }
        if (showChevron) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.contentSubtle,
                modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsRowPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            Column(modifier = Modifier.padding(PaperloomTheme.spacing.md)) {
                SettingsRow(
                    title = "App lock",
                    icon = painterResource(R.drawable.ic_description),
                    iconGradient = PaperloomTheme.gradients.neutral,
                    value = "Off",
                    onClick = {},
                    showDivider = true
                )
                SettingsRow(title = "PdfBox-Android", subtitle = "Apache License 2.0", onClick = {})
            }
        }
    }
}
