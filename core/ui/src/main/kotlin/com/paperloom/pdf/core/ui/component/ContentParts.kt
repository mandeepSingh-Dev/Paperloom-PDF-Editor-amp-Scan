/**
 * Small building blocks shared by the content components (`core:ui`, P3.4): the PRO-style pill
 * badge (`ToolTile`, `OptionCard`) and the round illustration used by `EmptyView` and `ErrorView`.
 * Internal: screens use the full components.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Small pill with the PRO gradient (amber → coral, canvas P4K.3), e.g. "PRO" or "New".
 *
 * @param text badge text, short.
 * @param modifier position.
 */
@Composable
internal fun PillBadge(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(PaperloomTheme.radii.xl)
    Text(
        text = text,
        modifier = modifier
            .background(PaperloomTheme.gradients.pro.horizontal(), shape)
            .padding(horizontal = PaperloomTheme.spacing.xs, vertical = PaperloomTheme.spacing.xxs),
        color = PaperloomTheme.colors.onGradient,
        style = PaperloomTheme.typography.labelSmall,
        maxLines = 1
    )
}

/**
 * Large icon on a round backdrop for empty and error states.
 *
 * @param icon the illustration icon.
 * @param tint icon colour.
 * @param modifier position.
 * @param backdrop circle colour behind the icon.
 */
@Composable
internal fun StateIllustration(
    icon: Painter,
    tint: Color,
    modifier: Modifier = Modifier,
    backdrop: Color = PaperloomTheme.colors.surfaceVariant
) {
    Box(
        modifier = modifier
            .size(PaperloomTheme.sizes.illustration)
            .background(backdrop, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.size(PaperloomTheme.sizes.iconXl),
            tint = tint
        )
    }
}
