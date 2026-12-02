/**
 * Model of one tile in [SheetQuickActions] (`core:ui`, component, P4K.4).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter
import com.paperloom.pdf.core.ui.theme.Tone

/**
 * One quick action.
 *
 * @property label short label ("Share"); also what TalkBack reads.
 * @property icon the action icon.
 * @property tone colour family of the tile.
 * @property onClick runs the action (debounced by the tile).
 */
@Immutable
data class SheetQuickAction(val label: String, val icon: Painter, val tone: Tone, val onClick: () -> Unit)
