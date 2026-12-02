/**
 * Round icon-only button (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Toolbar actions, the back arrow, "more" on file rows, the password eye. Always 48 dp, always
 * has a content description for TalkBack, debounced and press-scaled.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Icon button with a 48 dp touch target.
 *
 * @param icon the icon, e.g. `painterResource(R.drawable.ic_more_vert)`.
 * @param contentDescription what the button does, read by TalkBack ("More options"); required
 *   because the button has no visible text.
 * @param onClick runs at most once per debounce window.
 * @param modifier position.
 * @param enabled false dims the icon and blocks clicks.
 * @param tint icon colour; the content colour by default.
 */
@Composable
fun AppIconButton(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = PaperloomTheme.colors.content
) {
    val interaction = remember { MutableInteractionSource() }
    val iconTint = if (enabled) tint else tint.copy(alpha = ComponentDefaults.DISABLED_ALPHA)
    Box(
        modifier = modifier
            .pressScale(interaction)
            .size(PaperloomTheme.spacing.minTouchTarget)
            .clip(CircleShape)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = iconTint),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(PaperloomTheme.sizes.icon),
            tint = iconTint
        )
    }
}

@PreviewLightDark
@Composable
private fun AppIconButtonPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Row(modifier = Modifier.padding(PaperloomTheme.spacing.md)) {
                AppIconButton(
                    icon = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    onClick = {}
                )
                AppIconButton(
                    icon = painterResource(R.drawable.ic_more_vert),
                    contentDescription = "More",
                    onClick = {}
                )
                AppIconButton(
                    icon = painterResource(R.drawable.ic_close),
                    contentDescription = "Close",
                    onClick = {},
                    enabled = false
                )
            }
        }
    }
}
