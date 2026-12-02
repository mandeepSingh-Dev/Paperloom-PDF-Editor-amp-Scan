/**
 * Icon + label row that opens something (`core:ui`, component, P4K.4; canvas `Files` actions
 * sheet: Annotate, Fill & sign, Organize pages…).
 *
 * Muted icon, label, an optional soft PRO tag and a chevron. Used in sheets and menus.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Action row.
 *
 * @param label what the row does ("Compress").
 * @param icon leading icon.
 * @param onClick runs the action; debounced.
 * @param modifier position; fills the width.
 * @param pro shows the soft PRO tag (the action needs Pro).
 * @param showChevron shows the trailing chevron (rows that open another screen).
 */
@Composable
fun ActionListRow(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pro: Boolean = false,
    showChevron: Boolean = true
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .heightIn(min = PaperloomTheme.sizes.actionRowHeight)
            .padding(horizontal = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md - spacing.xxs / 2)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = colors.contentMuted,
            modifier = Modifier.size(PaperloomTheme.sizes.icon)
        )
        Text(
            text = label,
            style = PaperloomTheme.typography.bodyLarge,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (pro) ProBadge(style = ProBadgeStyle.Soft)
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
private fun ActionListRowPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            val icon = painterResource(R.drawable.ic_description)
            Column(modifier = Modifier.padding(PaperloomTheme.spacing.md)) {
                ActionListRow(label = "Annotate", icon = icon, onClick = {})
                ActionListRow(label = "Move to Vault", icon = icon, onClick = {}, pro = true)
            }
        }
    }
}
