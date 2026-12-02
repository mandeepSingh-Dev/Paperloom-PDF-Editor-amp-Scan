/**
 * Test helper for component screenshot tests (`core:ui`, P3.2–P3.4).
 *
 * Wraps [captureVariants] with the app theme (reduced motion, so frames are still and
 * deterministic) and a background-coloured surface with screen padding, so every component
 * screenshot looks the same way in light/dark at font scale 1.0 and 2.0.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.testing.screenshot.captureVariants
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Captures [content] as `<name>_<variant>.png` in all four variants.
 *
 * @param name file-name stem, unique in `core:ui`.
 * @param padded false renders edge to edge (top bars, sticky CTAs).
 * @param content components stacked in a column.
 */
fun captureComponent(name: String, padded: Boolean = true, content: @Composable ColumnScope.() -> Unit) =
    captureVariants(name) {
        PaperloomTheme(reduceMotion = true) {
            Surface(color = PaperloomTheme.colors.background) {
                val spacing = PaperloomTheme.spacing
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (padded) spacing.md else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    content = content
                )
            }
        }
    }
