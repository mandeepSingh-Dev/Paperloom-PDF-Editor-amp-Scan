/**
 * Root composable: the bottom-navigation shell around the NavHost (`:app`, navigation, P2.3).
 *
 * The bottom bar is the canvas `PaperloomBottomBar` from `core:ui` (P4K.2): icons, gradient pill on
 * the selected tab, press scale and debounced taps. It slides away on the viewer (P6.1), which is a
 * full-screen reading surface with its own dock.
 */
package com.paperloom.pdf.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.paperloom.pdf.core.ui.component.BottomBarItem
import com.paperloom.pdf.core.ui.component.PaperloomBottomBar
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.viewer.ViewerRoute

/** The app's top-level UI: bottom tabs + current destination. */
@Composable
fun PaperloomApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val currentDestination by navController.currentBackStackEntryAsState()
    val motion = PaperloomTheme.motion
    val inViewer = currentDestination?.destination?.hasRoute(ViewerRoute::class) == true

    Scaffold(
        modifier = modifier,
        bottomBar = {
            // Expand/shrink (not slide) so the Scaffold's bottom padding animates with the bar.
            AnimatedVisibility(
                visible = !inViewer,
                enter = expandVertically(motion.enter()),
                exit = shrinkVertically(motion.exit())
            ) {
                val tabs = TopLevelDestination.entries
                PaperloomBottomBar(
                    items = tabs.map { BottomBarItem(stringResource(it.labelRes), painterResource(it.iconRes)) },
                    // Before the first destination is set, no tab matches; show Home (the start tab).
                    selectedIndex = tabs.indexOfFirst { currentDestination?.destination.isInTab(it) }.coerceAtLeast(0),
                    onSelect = { index -> navController.navigateToTopLevel(tabs[index]) }
                )
            }
        }
    ) { innerPadding ->
        // Each destination applies the padding itself; the viewer ignores it (edge to edge).
        PaperloomNavHost(navController = navController, contentPadding = innerPadding)
    }
}
