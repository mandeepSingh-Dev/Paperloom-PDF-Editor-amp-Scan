/**
 * The app's bottom navigation bar (`core:ui`, component, P4K.2; canvas `Main`, `Files`, `Tools`,
 * `Settings`).
 *
 * Four tabs with an icon above a label. The selected tab sits in a brand-gradient pill with a
 * white icon and a deeper label colour; the others are muted. A hairline separates the bar from
 * the content. Stateless and generic: the app passes the tabs and the selected index, so
 * `core:ui` doesn't know about routes.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.motion.rememberDebouncedOnClick
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Bottom navigation bar.
 *
 * @param items the tabs, left to right (the canvas has four).
 * @param selectedIndex index of the current tab.
 * @param onSelect called with the tapped tab's index (debounced). Tapping the current tab is
 *   reported too, so the app can scroll that tab to the top.
 * @param modifier position; the bar pads itself for the system navigation bar.
 */
@Composable
fun PaperloomBottomBar(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    Surface(modifier = modifier.fillMaxWidth(), color = colors.surface) {
        Column {
            HorizontalDivider(thickness = PaperloomTheme.sizes.border, color = colors.outlineSubtle)
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(PaperloomTheme.sizes.bottomBarHeight)
                    .padding(horizontal = PaperloomTheme.spacing.md)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    BottomBarTab(item = item, selected = index == selectedIndex, onClick = { onSelect(index) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.BottomBarTab(item: BottomBarItem, selected: Boolean, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val motion = PaperloomTheme.motion
    val sizes = PaperloomTheme.sizes
    val interaction = remember { MutableInteractionSource() }
    val debounced = rememberDebouncedOnClick(onClick = onClick)
    // Pill fades rather than slides: tabs are far apart and a slide would cross other icons.
    val pillAlpha by animateFloatAsState(if (selected) 1f else 0f, motion.standard(motion.shortMillis), label = "pill")
    val iconTint by animateColorAsState(
        if (selected) colors.onGradient else colors.contentMuted,
        motion.standard(motion.shortMillis),
        label = "icon"
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .sizeIn(minHeight = PaperloomTheme.spacing.minTouchTarget)
            .pressScale(interaction)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = debounced
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)
    ) {
        Box(
            modifier = Modifier.size(sizes.navPillWidth, sizes.navPillHeight),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .alpha(pillAlpha)
                    .background(PaperloomTheme.gradients.brand.linear(), PaperloomTheme.radii.pill)
            )
            // The label already names the tab for TalkBack.
            Icon(item.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(sizes.icon))
        }
        Text(
            text = item.label,
            style = PaperloomTheme.textStyles.navLabel,
            color = if (selected) colors.primaryStrong else colors.contentMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@PreviewLightDark
@Composable
private fun PaperloomBottomBarPreview() {
    PaperloomTheme {
        var selected by remember { mutableIntStateOf(0) }
        PaperloomBottomBar(
            items = listOf(
                BottomBarItem("Home", painterResource(R.drawable.ic_nav_home)),
                BottomBarItem("Files", painterResource(R.drawable.ic_nav_files)),
                BottomBarItem("Tools", painterResource(R.drawable.ic_nav_tools)),
                BottomBarItem("Settings", painterResource(R.drawable.ic_nav_settings))
            ),
            selectedIndex = selected,
            onSelect = { selected = it }
        )
    }
}
