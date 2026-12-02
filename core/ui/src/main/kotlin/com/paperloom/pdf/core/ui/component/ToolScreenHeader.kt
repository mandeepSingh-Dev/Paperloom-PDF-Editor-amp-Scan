/**
 * Header of the configure step of every tool (`core:ui`, component, P4K.4; canvas `Merge`,
 * `Compress`).
 *
 * Back arrow (and optional trailing actions such as "Add files") over a soft glow in the tool
 * group's colours, then the big tool title and an optional one-line hint. Used by `ToolScaffold`
 * (P7.4); dark hero variants (e.g. `Protect`) are built in their own screen.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory

/**
 * Tool configure header.
 *
 * @param title tool name ("Merge PDFs"); announced as a heading.
 * @param onBack goes back to the previous screen; debounced by the button.
 * @param modifier position; the caller adds status-bar insets.
 * @param subtitle optional hint under the title ("Drag to set the order.").
 * @param glow two colours for the soft background glow (normally the tool group's gradient);
 *   none when null.
 * @param actions trailing buttons on the back-arrow row.
 */
@Composable
fun ToolScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    glow: GradientPair? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    Box(modifier = modifier.fillMaxWidth()) {
        if (glow != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(PaperloomTheme.sizes.toolGlowHeight)
                    .background(glowBrush(glow.start, Glow.START_ALPHA, atStart = true))
                    .background(glowBrush(glow.end, Glow.END_ALPHA, atStart = false))
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs + spacing.xxs / 2)) {
            Row(
                modifier = Modifier.padding(start = spacing.xs, end = spacing.screenHorizontal, top = spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                AppIconButton(
                    icon = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.cd_navigate_back),
                    onClick = onBack
                )
                Spacer(Modifier.weight(1f))
                actions()
            }
            Column(
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs + spacing.xxs / 2)
            ) {
                Text(
                    text = title,
                    style = PaperloomTheme.textStyles.toolTitle,
                    color = colors.content,
                    modifier = Modifier.semantics { heading() }
                )
                if (subtitle != null) {
                    Text(text = subtitle, style = PaperloomTheme.typography.bodyMedium, color = colors.contentMuted)
                }
            }
        }
    }
}

/**
 * A radial glow anchored at the top-left or top-right corner, fading out at 55 % of the header
 * width, like the canvas `radial-gradient(at 0% 0%, …)` backgrounds.
 */
private fun glowBrush(color: Color, alpha: Float, atStart: Boolean): Brush = object : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val center = Offset(if (atStart) 0f else size.width, 0f)
        return RadialGradientShader(
            center = center,
            radius = size.width * Glow.RADIUS_FRACTION,
            colors = listOf(color.copy(alpha = alpha), Color.Transparent)
        )
    }
}

/** Glow strength and reach from the canvas. */
private object Glow {
    const val START_ALPHA = 0.22f
    const val END_ALPHA = 0.18f

    // 0.55 × width ends the fade inside the 240 dp box on phones (canvas "transparent 55%"); a
    // larger radius left a hard edge at the bottom of the glow (seen in the P4K.5 check).
    const val RADIUS_FRACTION = 0.55f
}

@PreviewLightDark
@Composable
private fun ToolScreenHeaderPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            ToolScreenHeader(
                title = "Merge PDFs",
                subtitle = "Drag to set the order. Tap a file to pick pages.",
                onBack = {},
                glow = PaperloomTheme.gradients.forCategory(ToolCategory.MergeSplit)
            )
        }
    }
}
