/**
 * Route contracts and the bottom-navigation tabs (`:app`, navigation, P2.3).
 *
 * Navigation conventions (apply to every feature added later):
 * - Routes are `@Serializable` objects/classes (type-safe Navigation Compose). Each feature owns
 *   its routes and exposes a `NavGraphBuilder.xxxScreen(...)` extension; until feature modules
 *   exist, the top-level routes live here.
 * - Features never navigate to each other directly (ADR-005). A screen exposes callbacks such as
 *   `onOpenPdf(uri)`, and `:app` (the NavHost) turns them into `navController.navigate(...)`.
 * - Route arguments are small and serializable: URIs as strings, ids, enums. Never bytes,
 *   bitmaps or whole objects.
 * - "Open PDF" from other apps (P6.2) will enter through a `ViewerRoute(documentUri)` added with
 *   the viewer feature.
 */
package com.paperloom.pdf.navigation

import androidx.annotation.StringRes
import com.paperloom.pdf.R
import kotlinx.serialization.Serializable

/** Home tab: continue reading, recent files, popular tools (Phase 5). */
@Serializable
data object HomeRoute

/** Files tab: the PDF library (Phase 5). */
@Serializable
data object FilesRoute

/** Tools tab: the tools hub (Phase 7). */
@Serializable
data object ToolsRoute

/** Settings tab (Phase 13). */
@Serializable
data object SettingsRoute

/**
 * The four bottom-navigation tabs, in display order.
 *
 * @property route the tab's start route.
 * @property labelRes tab label, also used as its accessibility label.
 */
enum class TopLevelDestination(val route: Any, @param:StringRes val labelRes: Int) {
    Home(HomeRoute, R.string.nav_home),
    Files(FilesRoute, R.string.nav_files),
    Tools(ToolsRoute, R.string.nav_tools),
    Settings(SettingsRoute, R.string.nav_settings)
}
