/**
 * Gallery demos for the canvas UI kit (`:app` debug, Phase 4K).
 *
 * One function per kit step, so each P4K step adds its pieces here next to the canvas they copy.
 * Debug-only: the gallery never ships in release builds.
 */
package com.paperloom.pdf.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.BottomBarItem
import com.paperloom.pdf.core.ui.component.CreateFab
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.PaperloomBottomBar
import com.paperloom.pdf.core.ui.component.ScreenTitleBar
import com.paperloom.pdf.core.ui.component.SectionHeader
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory

/** P4K.2: title bar with outlined actions, both section header looks, create button, bottom bar. */
@Composable
internal fun AppChromeDemo() {
    var tab by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
        ScreenTitleBar(title = "Files") {
            AppIconButton(
                icon = painterResource(R.drawable.ic_search),
                contentDescription = "Search files",
                onClick = {},
                style = IconButtonStyle.Outlined
            )
            AppIconButton(
                icon = painterResource(R.drawable.ic_sort),
                contentDescription = "Sort and filter",
                onClick = {},
                style = IconButtonStyle.Outlined
            )
        }
        SectionHeader(title = "Recent", actionLabel = "See all", onAction = {})
        ToolCategory.entries.forEach { category ->
            SectionHeader(title = category.name, accent = PaperloomTheme.gradients.forCategory(category))
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            CreateFab(contentDescription = "Create PDF", onClick = {})
        }
        PaperloomBottomBar(
            items = listOf(
                BottomBarItem("Home", painterResource(R.drawable.ic_nav_home)),
                BottomBarItem("Files", painterResource(R.drawable.ic_nav_files)),
                BottomBarItem("Tools", painterResource(R.drawable.ic_nav_tools)),
                BottomBarItem("Settings", painterResource(R.drawable.ic_nav_settings))
            ),
            selectedIndex = tab,
            onSelect = { tab = it }
        )
    }
}
