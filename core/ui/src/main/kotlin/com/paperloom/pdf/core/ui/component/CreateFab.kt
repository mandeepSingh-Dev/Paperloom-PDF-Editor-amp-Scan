/**
 * The gradient "create" button that floats above the bottom bar on Home (`core:ui`, component,
 * P4K.2; canvas `Main`).
 *
 * A rounded square in the vivid brand gradient (indigo → violet → coral) with a white plus and a
 * soft violet glow. Opens the Create sheet (P10.2).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Floating create button.
 *
 * @param contentDescription what it does, e.g. "Create PDF" (from strings.xml).
 * @param onClick runs at most once per debounce window.
 * @param modifier position (the caller places it above the bottom bar).
 */
@Composable
fun CreateFab(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(PaperloomTheme.radii.tile)
    val gradients = PaperloomTheme.gradients
    Box(
        modifier = modifier
            .pressScale(interaction)
            .size(PaperloomTheme.sizes.fab)
            // Coloured glow like the canvas: the shadow takes the gradient's middle colour.
            .shadow(
                elevation = PaperloomTheme.elevation.modal,
                shape = shape,
                ambientColor = gradients.brand.end,
                spotColor = gradients.brand.end
            )
            .clip(shape)
            .background(gradients.brandVividLinear())
            .debouncedClickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = PaperloomTheme.colors.onGradient),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = contentDescription,
            tint = PaperloomTheme.colors.onGradient,
            modifier = Modifier.size(PaperloomTheme.sizes.icon)
        )
    }
}

@PreviewLightDark
@Composable
private fun CreateFabPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            CreateFab(
                contentDescription = "Create PDF",
                onClick = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.lg)
            )
        }
    }
}
