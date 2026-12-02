/**
 * Grouped list card with optional upper-case title (`core:ui`, component, P4K.4; canvas
 * `Settings`, `Merge` options).
 *
 * A white rounded card with a hairline border that holds [SettingsRow]s, `AppSwitch`es or any
 * other rows. Rows draw their own dividers (`SettingsRow.showDivider`).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Card holding a group of rows.
 *
 * @param modifier position; fills the width.
 * @param title optional group name shown above the card in small capitals ("General").
 * @param contentPadding horizontal inset of the rows inside the card. Use 0 for rows that pad
 *   themselves, such as `FileRow` (Home's Recent card), so they aren't indented twice.
 * @param content the rows.
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    contentPadding: Dp = PaperloomTheme.spacing.sm + PaperloomTheme.spacing.xxs / 2,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        if (title != null) {
            Text(
                text = title.uppercase(),
                style = PaperloomTheme.textStyles.overline,
                color = colors.contentMuted,
                modifier = Modifier
                    .padding(horizontal = spacing.xs)
                    .semantics { heading() }
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface, shape)
                .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
                .padding(horizontal = contentPadding),
            content = content
        )
    }
}

@PreviewLightDark
@Composable
private fun SettingsGroupPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            SettingsGroup(title = "General", modifier = Modifier.padding(PaperloomTheme.spacing.md)) {
                SettingsRow(title = "Appearance", value = "System", onClick = {}, showDivider = true)
                SettingsRow(title = "Language", value = "English", onClick = {})
            }
        }
    }
}
