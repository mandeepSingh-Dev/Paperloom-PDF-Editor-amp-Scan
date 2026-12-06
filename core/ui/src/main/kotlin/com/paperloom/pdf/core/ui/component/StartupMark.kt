/**
 * Glass document mark (core:ui). Shared by the splash and welcome screen and shown in the debug gallery.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

private const val GLASS_FILL_ALPHA = 0.16f
private const val GLASS_OUTLINE_ALPHA = 0.35f

/**
 * Decorative document mark for the startup gradient.
 *
 * @param modifier applied to the glass tile.
 * @param large splash size when true or header size otherwise.
 */
@Composable
fun StartupMark(modifier: Modifier = Modifier, large: Boolean = false) {
    val sizes = PaperloomTheme.sizes
    val radii = PaperloomTheme.radii
    val ink = PaperloomTheme.colors.onGradient
    val shape = RoundedCornerShape(if (large) radii.startupMark else radii.md)
    Box(
        modifier = modifier
            .size(if (large) sizes.startupMark else sizes.settingsIcon)
            .background(ink.copy(alpha = GLASS_FILL_ALPHA), shape)
            .border(sizes.border, ink.copy(alpha = GLASS_OUTLINE_ALPHA), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_description),
            contentDescription = null,
            modifier = Modifier.size(if (large) sizes.iconXl else sizes.iconSm),
            tint = ink
        )
    }
}

@PreviewLightDark
@Composable
private fun StartupMarkPreview() {
    PaperloomTheme {
        AnimatedMeshGradient(colors = PaperloomTheme.gradients.startupMesh, animate = false) {
            StartupMark(large = true)
        }
    }
}
