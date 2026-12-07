/**
 * One section of the Tools hub (`core:ui`, component, P4K.4; canvas `Tools`).
 *
 * A [SectionHeader] with the group's coloured bar, then a white card with a four-column grid of
 * tools: a pale tinted square with the group's ink icon, a short label and an optional PRO tag on
 * the corner. Rows are laid out eagerly (a tool group has at most a dozen tools), so the card can
 * live inside a scrolling screen.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.motion.rememberDebouncedOnClick
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory

/**
 * Tools hub section.
 *
 * @param title section title ("Merge & Split").
 * @param category the tool group; picks the bar, tile tint and icon ink.
 * @param tools the tools, in reading order.
 * @param modifier position; fills the width.
 */
@Composable
fun ToolGridCard(title: String, category: ToolCategory, tools: List<ToolGridItem>, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.card)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SectionHeader(title = title, accent = PaperloomTheme.gradients.forCategory(category))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface, shape)
                .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
                .padding(horizontal = spacing.xs, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            tools.chunked(Grid.COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    row.forEach { tool -> ToolGridTile(tool, category, Modifier.weight(1f)) }
                    // Keep columns aligned on a short last row.
                    repeat(Grid.COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolGridTile(tool: ToolGridItem, category: ToolCategory, modifier: Modifier = Modifier) {
    val tint = PaperloomTheme.gradients.tintFor(tool.category ?: category)
    val spacing = PaperloomTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    val onInfo = tool.onInfo
    val click = if (onInfo == null) {
        Modifier.debouncedClickable(
            role = Role.Button, interactionSource = interaction, indication = null, onClick = tool.onClick
        )
    } else {
        Modifier.combinedClickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onLongClickLabel = stringResource(R.string.tool_info_action),
            onLongClick = onInfo,
            onClick = rememberDebouncedOnClick(onClick = tool.onClick)
        )
    }
    Column(
        modifier = modifier.pressScale(interaction).then(click),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs - spacing.xxs / 2)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(PaperloomTheme.sizes.toolIconContainer)
                    .background(tint.container.linear(), RoundedCornerShape(PaperloomTheme.radii.lg)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    tool.icon,
                    contentDescription = null,
                    tint = tint.ink,
                    modifier = Modifier.size(PaperloomTheme.sizes.icon)
                )
            }
            if (tool.pro) {
                ProBadge(modifier = Modifier.align(Alignment.TopEnd).offset(x = spacing.xs, y = -spacing.xs))
            }
        }
        Text(
            text = tool.label,
            style = PaperloomTheme.typography.labelSmall,
            color = PaperloomTheme.colors.content,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Grid layout from the canvas. */
private object Grid {
    const val COLUMNS = 4
}

@PreviewLightDark
@Composable
private fun ToolGridCardPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            val icon = painterResource(R.drawable.ic_description)
            ToolGridCard(
                title = "Merge & Split",
                category = ToolCategory.MergeSplit,
                tools = listOf(
                    ToolGridItem("Merge", icon) {},
                    ToolGridItem("Split", icon) {},
                    ToolGridItem("Extract", icon) {},
                    ToolGridItem("Odd / even", icon, pro = true) {},
                    ToolGridItem("N-up", icon, pro = true) {}
                ),
                modifier = Modifier.padding(PaperloomTheme.spacing.md)
            )
        }
    }
}
