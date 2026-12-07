/**
 * Model of one tool in [ToolGridCard] (`core:ui`, component, P4K.4).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter
import com.paperloom.pdf.core.ui.theme.ToolCategory

/**
 * One tool in the grid.
 *
 * @property label short name ("Merge"); also what TalkBack reads.
 * @property icon tool icon, drawn in the group's ink colour.
 * @property pro shows the PRO tag.
 * @property category optional category override (used by "Recently used" card to colour tiles by group).
 * @property onInfo opens tool details on long press, when available.
 * @property onClick opens the tool (debounced by the tile).
 */
@Immutable
data class ToolGridItem(
    val label: String,
    val icon: Painter,
    val pro: Boolean = false,
    val category: ToolCategory? = null,
    val onInfo: (() -> Unit)? = null,
    val onClick: () -> Unit,
)
