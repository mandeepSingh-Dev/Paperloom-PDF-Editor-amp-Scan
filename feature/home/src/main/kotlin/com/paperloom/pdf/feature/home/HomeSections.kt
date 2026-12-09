/**
 * The parts of the Home tab (`feature:home`, P5.4, canvas `Main` / `HomeDark`), top to bottom:
 * greeting header, continue-reading card, quick actions, Recent card and popular tool chips, plus
 * the soft violet glow in the corner.
 *
 * All stateless and built from kit components (`ProUpgradeButton`, outlined `AppIconButton`,
 * `ContinueReadingCard`, `QuickActionTile`, `SectionHeader`, `SettingsGroup(contentPadding = 0.dp)`
 * + `FileRow`, `SkeletonLoader`, `EmptyView`, `ErrorView`) and theme tokens. The greeting header
 * and the tool chip are Home-only, so they live here rather than in `core:ui` (BUILD_PLAN P4K.5).
 */
package com.paperloom.pdf.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.ContinueReadingCard
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.FileRow
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.ProUpgradeButton
import com.paperloom.pdf.core.ui.component.QuickActionTile
import com.paperloom.pdf.core.ui.component.SectionHeader
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.QuickAction
import com.paperloom.pdf.core.ui.tool.iconRes
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Logo tile, greeting + "Your documents", PRO button and Search (canvas `Main` header).
 *
 * @param greeting time-of-day greeting.
 * @param onUpgrade PRO button; debounced by the kit button.
 * @param onSearch Search button; debounced by the kit button.
 * @param modifier applied to the row.
 */
@Composable
internal fun HomeHeader(
    greeting: Greeting,
    onUpgrade: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(PaperloomTheme.sizes.headerLogo)
                .clip(RoundedCornerShape(PaperloomTheme.radii.md))
                .background(PaperloomTheme.gradients.brandVividLinear()),
            contentAlignment = Alignment.Center
        ) {
            // Decorative: the title next to it says what the screen is.
            Icon(
                painter = painterResource(R.drawable.ic_home_logo),
                contentDescription = null,
                tint = colors.onGradient,
                modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
            )
        }
        Spacer(modifier = Modifier.width(spacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(greeting.label),
                style = PaperloomTheme.typography.bodySmall,
                color = colors.contentMuted
            )
            Text(
                text = stringResource(R.string.home_title),
                style = PaperloomTheme.typography.headlineSmall,
                color = colors.content,
                maxLines = 1
            )
        }
        ProUpgradeButton(contentDescription = stringResource(R.string.home_cd_upgrade), onClick = onUpgrade)
        Spacer(modifier = Modifier.width(spacing.xs))
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_search),
            contentDescription = stringResource(R.string.home_cd_search),
            onClick = onSearch,
            style = IconButtonStyle.Outlined
        )
    }
}

/**
 * The hero card for the last opened document: "Page 14 of 40", progress and Continue.
 *
 * @param item what to show.
 * @param onContinue Continue button.
 * @param modifier applied to the card.
 */
@Composable
internal fun HomeContinueCard(item: ContinueItem, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val pageCount = item.pageCount
    ContinueReadingCard(
        overline = stringResource(R.string.home_continue_overline),
        title = item.name,
        progressText = if (pageCount != null) {
            stringResource(R.string.home_continue_page_of, item.page, pageCount)
        } else {
            stringResource(R.string.home_continue_page, item.page)
        },
        progress = item.progress,
        actionLabel = stringResource(R.string.home_continue_action),
        onContinue = onContinue,
        modifier = modifier
    )
}

/**
 * The original quick actions and a second row for common editing tools.
 *
 * @param onSelect a tile was tapped (debounced by the tile).
 * @param onSelectEditingTool an editing tile was tapped.
 * @param modifier applied to both rows.
 */
@Composable
internal fun HomeQuickActions(
    onSelect: (QuickAction) -> Unit,
    modifier: Modifier = Modifier,
    onSelectEditingTool: (HomeTool) -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
        ) {
            QuickAction.entries.forEach { action ->
                QuickActionTile(
                    label = stringResource(action.label),
                    icon = painterResource(action.icon),
                    gradient = PaperloomTheme.gradients.forQuickAction(action),
                    onClick = { onSelect(action) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
        ) {
            homeEditingTools.forEach { tool ->
                QuickActionTile(
                    label = stringResource(tool.label),
                    icon = painterResource(tool.toolId.iconRes),
                    gradient = PaperloomTheme.gradients.forCategory(tool.category),
                    onClick = { onSelectEditingTool(tool) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

/**
 * "Recent · See all" and the white card with up to three file rows, or its loading, empty or
 * error state (crossfaded).
 *
 * @param state the screen state (reads `recent`, `recentBody`, `error`).
 * @param onEvent receives row taps, See all / Browse files and error-view buttons.
 * @param modifier applied to the section.
 */
@Composable
internal fun HomeRecentSection(state: HomeUiState, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        SectionHeader(
            title = stringResource(R.string.home_recent_title),
            actionLabel = stringResource(R.string.home_recent_see_all),
            onAction = { onEvent(HomeEvent.SeeAllFiles) }
        )
        // Rows pad themselves, so the card adds none (kit note, P4K.5).
        SettingsGroup(contentPadding = 0.dp) {
            PaperloomCrossfade(targetState = state.recentBody, label = "homeRecent") { body ->
                when (body) {
                    RecentBody.Loading -> SkeletonLoader(
                        modifier = Modifier.padding(vertical = PaperloomTheme.spacing.md),
                        rowCount = HomeLayout.RECENT_SKELETON_ROWS
                    )

                    RecentBody.Error -> state.error?.let { message ->
                        ErrorView(message = message, onAction = { onEvent(HomeEvent.ErrorAction(it)) })
                    }

                    RecentBody.Empty -> EmptyView(
                        title = stringResource(R.string.home_recent_empty_title),
                        body = stringResource(R.string.home_recent_empty_body),
                        actionText = stringResource(R.string.home_recent_empty_action),
                        onAction = { onEvent(HomeEvent.SeeAllFiles) }
                    )

                    RecentBody.Files -> HomeRecentRows(items = state.recent, onEvent = onEvent)
                }
            }
        }
    }
}

/** The file rows inside the Recent card. No ⋮: the actions sheet lives in `feature:files` (see PROGRESS). */
@Composable
private fun HomeRecentRows(items: List<RecentItem>, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(vertical = PaperloomTheme.spacing.xxs)) {
        items.forEach { item ->
            FileRow(
                name = item.name,
                details = item.details.asString(),
                onClick = { onEvent(HomeEvent.OpenFile(item.ref)) },
                thumbnail = item.thumbnail
            )
        }
    }
}

/**
 * Horizontally scrolling row of popular-tool chips (white pill, coloured dot, label).
 *
 * @param onSelect a chip was tapped (debounced).
 * @param modifier applied to the row.
 */
@Composable
internal fun HomeToolChips(onSelect: (HomeTool) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        homeChipTools.forEach { tool -> HomeToolChip(tool = tool, onClick = { onSelect(tool) }) }
    }
}

@Composable
private fun HomeToolChip(tool: HomeTool, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = PaperloomTheme.radii.pill
    Row(
        modifier = modifier
            // 48 dp touch target around the 36 dp chip, like the kit's ChipRow.
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .height(PaperloomTheme.sizes.chipHeight)
            .clip(shape)
            .background(colors.surface)
            .border(PaperloomTheme.sizes.border, colors.outline, shape)
            .debouncedClickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .size(PaperloomTheme.sizes.chipDot)
                .clip(CircleShape)
                .background(PaperloomTheme.gradients.forCategory(tool.category).start)
        )
        Text(
            text = stringResource(tool.label),
            style = PaperloomTheme.typography.titleSmall,
            color = colors.content,
            maxLines = 1
        )
    }
}

/**
 * The soft violet glow that bleeds in from the top-right corner (canvas: 320 px circle at
 * top −120, right −100). Decorative only.
 *
 * @param modifier positions it (align top-end in the screen box).
 */
@Composable
internal fun HomeGlow(modifier: Modifier = Modifier) {
    val glow = PaperloomTheme.sizes.homeGlow
    val colors = PaperloomTheme.colors
    // The canvas glow is stronger on the dark background (0.35) than on the light one (0.16).
    val alpha = if (colors.isDark) HomeLayout.GLOW_ALPHA_DARK else HomeLayout.GLOW_ALPHA_LIGHT
    val violet = PaperloomTheme.gradients.brand.end
    Box(
        modifier = modifier
            .offset(x = glow * HomeLayout.GLOW_OUTSET_X, y = -glow * HomeLayout.GLOW_OUTSET_Y)
            .size(glow)
            .background(Brush.radialGradient(listOf(violet.copy(alpha = alpha), Color.Transparent)))
    )
}

/** Layout numbers of the Home screen that aren't sizes (kept in an object for Detekt). */
internal object HomeLayout {
    /** Skeleton rows while the Recent card loads (same as the rows it will show). */
    const val RECENT_SKELETON_ROWS = 3

    /** Glow strength on light and dark backgrounds (canvas `Main` / `HomeDark`). */
    const val GLOW_ALPHA_LIGHT = 0.16f
    const val GLOW_ALPHA_DARK = 0.35f

    /** How far the glow circle sits outside the screen: 100/320 to the right, 120/320 above. */
    const val GLOW_OUTSET_X = 0.31f
    const val GLOW_OUTSET_Y = 0.375f
}
