/**
 * Tab model for [PaperloomBottomBar] (`core:ui`, component, P4K.2).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter

/**
 * One tab of [PaperloomBottomBar].
 *
 * @property label visible label; also what TalkBack reads (so no separate description).
 * @property icon the tab icon, e.g. `painterResource(R.drawable.ic_nav_home)`.
 */
@Immutable
data class BottomBarItem(val label: String, val icon: Painter)
