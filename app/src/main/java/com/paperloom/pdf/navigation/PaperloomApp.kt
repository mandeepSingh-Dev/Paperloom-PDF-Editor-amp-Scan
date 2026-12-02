/**
 * Root composable: the bottom-navigation shell around the NavHost (`:app`, navigation, P2.3).
 *
 * The bottom bar is the canvas `PaperloomBottomBar` from `core:ui` (P4K.2): icons, gradient pill on
 * the selected tab, press scale and debounced taps.
 */
package com.paperloom.pdf.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.paperloom.pdf.core.ui.component.BottomBarItem
import com.paperloom.pdf.core.ui.component.PaperloomBottomBar

/** The app's top-level UI: bottom tabs + current destination. */
@Composable
fun PaperloomApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val currentDestination by navController.currentBackStackEntryAsState()

    Scaffold(
        modifier = modifier,
        bottomBar = {
            val tabs = TopLevelDestination.entries
            PaperloomBottomBar(
                items = tabs.map { BottomBarItem(stringResource(it.labelRes), painterResource(it.iconRes)) },
                // Before the first destination is set, no tab matches; show Home (the start tab).
                selectedIndex = tabs.indexOfFirst { currentDestination?.destination.isInTab(it) }.coerceAtLeast(0),
                onSelect = { index -> navController.navigateToTopLevel(tabs[index]) }
            )
        }
    ) { innerPadding ->
        PaperloomNavHost(navController = navController, modifier = Modifier.padding(innerPadding))
    }
}
