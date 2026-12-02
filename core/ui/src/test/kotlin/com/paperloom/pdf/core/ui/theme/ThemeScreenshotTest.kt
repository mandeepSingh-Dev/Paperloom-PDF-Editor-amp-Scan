/**
 * Screenshot of the design tokens (`core:ui`, P3.1/P3.1b): colours, gradients, type scale, the
 * mesh gradient and a shimmer placeholder, in light/dark at font scale 1.0 and 2.0. A quick visual
 * check that both themes are complete; the component gallery (P3.5) covers components.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.testing.screenshot.captureVariants
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.motion.shimmer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ThemeScreenshotTest {

    @Test
    fun tokenSheet() = captureVariants("theme_tokens") {
        // reduceMotion: still frames, so screenshots are deterministic.
        PaperloomTheme(reduceMotion = true) { TokenSheet() }
    }

    @Composable
    private fun TokenSheet() {
        val colors = PaperloomTheme.colors
        val spacing = PaperloomTheme.spacing
        Surface(color = colors.background) {
            Column(Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                AnimatedMeshGradient(
                    modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(PaperloomTheme.radii.xl)),
                    animate = false
                ) {
                    Text(
                        "Paperloom",
                        color = colors.onGradient,
                        style = PaperloomTheme.typography.headlineMedium,
                        modifier = Modifier.padding(spacing.md)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    listOf(
                        colors.primary,
                        colors.secondary,
                        colors.accent,
                        colors.surfaceVariant,
                        colors.content,
                        colors.contentMuted
                    )
                        .forEach {
                            Box(Modifier.size(32.dp).background(it, RoundedCornerShape(PaperloomTheme.radii.sm)))
                        }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    ToolCategory.entries.forEach { category ->
                        Box(
                            Modifier.size(
                                32.dp
                            ).background(
                                PaperloomTheme.gradients.forCategory(category).linear(),
                                RoundedCornerShape(PaperloomTheme.radii.md)
                            )
                        )
                    }
                }
                Text("Headline medium", style = PaperloomTheme.typography.headlineMedium, color = colors.content)
                Text("Title medium", style = PaperloomTheme.typography.titleMedium, color = colors.content)
                Text(
                    "Body medium text for descriptions",
                    style = PaperloomTheme.typography.bodyMedium,
                    color = colors.contentMuted
                )
                Box(
                    Modifier.fillMaxWidth(
                        0.6f
                    ).height(
                        16.dp
                    ).background(colors.surfaceVariant, RoundedCornerShape(PaperloomTheme.radii.sm)).shimmer()
                )
            }
        }
    }
}
