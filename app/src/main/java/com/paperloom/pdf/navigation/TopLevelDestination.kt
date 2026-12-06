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
 * - The viewer owns `ViewerRoute(documentUri)` (`feature:viewer`, P6.1); Files and Home open it via
 *   `onOpenPdf` callbacks, and "Open PDF" from other apps (P6.2) will enter through it too.
 */
package com.paperloom.pdf.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.R as UiR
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

/** Version, legal documents and licenses opened from Settings. */
@Serializable
internal data object SettingsAboutRoute

/**
 * The four bottom-navigation tabs, in display order.
 *
 * @property route the tab's start route.
 * @property labelRes tab label, also used as its accessibility label.
 * @property iconRes tab icon from `core:ui` (canvas bottom bar, P4K.2).
 */
enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int
) {
    Home(HomeRoute, R.string.nav_home, UiR.drawable.ic_nav_home),
    Files(FilesRoute, R.string.nav_files, UiR.drawable.ic_nav_files),
    Tools(ToolsRoute, R.string.nav_tools, UiR.drawable.ic_nav_tools),
    Settings(SettingsRoute, R.string.nav_settings, UiR.drawable.ic_nav_settings)
}
