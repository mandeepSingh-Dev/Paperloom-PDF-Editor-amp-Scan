/**
 * Row of colour-coded quick actions at the top of a bottom sheet (`core:ui`, component, P4K.4;
 * canvas `Files` actions sheet: Share, Favourite, Rename, Delete).
 *
 * Equal-width pastel tiles, each with an icon above a label in the tone's ink colour.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.Tone

/**
 * Quick-action row.
 *
 * @param actions the tiles, left to right (the canvas uses four).
 * @param modifier position; fills the width.
 */
@Composable
fun SheetQuickActions(actions: List<SheetQuickAction>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs + PaperloomTheme.spacing.xxs / 2)
    ) {
        actions.forEach { action -> QuickTile(action, Modifier.weight(1f)) }
    }
}

@Composable
private fun QuickTile(action: SheetQuickAction, modifier: Modifier = Modifier) {
    val tone = PaperloomTheme.tones.getValue(action.tone)
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(PaperloomTheme.radii.button)
    Column(
        modifier = modifier
            .pressScale(interaction)
            .height(PaperloomTheme.sizes.sheetActionTile)
            .clip(shape)
            .background(tone.container, shape)
            .debouncedClickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = tone.content),
                onClick = action.onClick
            )
            .padding(horizontal = PaperloomTheme.spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            PaperloomTheme.spacing.xxs + PaperloomTheme.spacing.xxs / 2,
            Alignment.CenterVertically
        )
    ) {
        Icon(
            action.icon,
            contentDescription = null,
            tint = tone.content,
            modifier = Modifier.size(PaperloomTheme.sizes.icon)
        )
        Text(
            text = action.label,
            style = PaperloomTheme.typography.labelMedium,
            color = tone.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewLightDark
@Composable
private fun SheetQuickActionsPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            val icon = painterResource(R.drawable.ic_description)
            SheetQuickActions(
                actions = listOf(
                    SheetQuickAction("Share", icon, Tone.Indigo) {},
                    SheetQuickAction("Favourite", icon, Tone.Amber) {},
                    SheetQuickAction("Rename", icon, Tone.Green) {},
                    SheetQuickAction("Delete", icon, Tone.Rose) {}
                ),
                modifier = Modifier.padding(PaperloomTheme.spacing.md)
            )
        }
    }
}
