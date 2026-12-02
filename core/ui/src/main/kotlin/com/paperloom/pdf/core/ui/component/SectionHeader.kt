/**
 * Heading above a group of content inside a screen (`core:ui`, component, P4K.2; canvas `Main`,
 * `Tools`).
 *
 * Two canvas looks in one component:
 * - Plain ("Recent" on Home): display-font title with an optional "See all" link on the right.
 * - With a coloured bar (Tools hub sections): a short vertical gradient bar before the title.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory

/**
 * Section heading.
 *
 * @param title section name; announced as a heading.
 * @param modifier position.
 * @param accent shows a vertical bar in this gradient before the title (Tools hub look) and uses
 *   the smaller body title style; null for the plain display-font look.
 * @param actionLabel text of the trailing link, e.g. "See all"; hidden when null.
 * @param onAction called (debounced) when the link is tapped; required with [actionLabel].
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    accent: GradientPair? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        if (accent != null) {
            Box(
                Modifier
                    .size(sizes.sectionBarWidth, sizes.sectionBarHeight)
                    .background(accent.vertical(), RoundedCornerShape(PaperloomTheme.radii.sm))
            )
        }
        Text(
            text = title,
            style = if (accent !=
                null
            ) {
                PaperloomTheme.typography.titleMedium
            } else {
                PaperloomTheme.textStyles.sectionTitle
            },
            color = colors.content,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .sizeIn(minHeight = PaperloomTheme.spacing.minTouchTarget)
                    .debouncedClickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onAction
                    )
                    .padding(horizontal = PaperloomTheme.spacing.xxs),
                contentAlignment = Alignment.Center
            ) {
                Text(text = actionLabel, style = PaperloomTheme.typography.labelLarge, color = colors.primary)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SectionHeaderPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                SectionHeader(title = "Recent", actionLabel = "See all", onAction = {})
                SectionHeader(
                    title = "Merge & Split",
                    accent = PaperloomTheme.gradients.forCategory(ToolCategory.MergeSplit)
                )
            }
        }
    }
}
