/**
 * Model of one tool in [ToolGridCard] (`core:ui`, component, P4K.4).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter

/**
 * One tool in the grid.
 *
 * @property label short name ("Merge"); also what TalkBack reads.
 * @property icon tool icon, drawn in the group's ink colour.
 * @property pro shows the PRO tag.
 * @property onClick opens the tool (debounced by the tile).
 */
@Immutable
data class ToolGridItem(val label: String, val icon: Painter, val pro: Boolean = false, val onClick: () -> Unit)
