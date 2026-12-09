/**
 * Root composable: the bottom-navigation shell around the NavHost (`:app`, navigation, P2.3).
 *
 * The bottom bar is the canvas `PaperloomBottomBar` from `core:ui` (P4K.2): icons, gradient pill on
 * the selected tab, press scale and debounced taps. It slides away on the viewer (P6.1), which is a
 * full-screen reading surface with its own dock. Handles external open navigation and back
 * behavior (P6.2).
 */
package com.paperloom.pdf.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavDestination.Companion.hasRoute
import com.paperloom.pdf.ads.AdConsent
import com.paperloom.pdf.ads.BannerPlacement
import com.paperloom.pdf.ads.HomeBannerAd
import com.paperloom.pdf.ads.ResultInterstitial
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.core.analytics.UsageAnalytics
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.billing.ProEntitlement
import com.paperloom.pdf.core.domain.billing.ProOffer
import com.paperloom.pdf.core.ui.component.BottomBarItem
import com.paperloom.pdf.core.ui.component.PaperloomBottomBar
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.viewer.navigateToViewer
import com.paperloom.pdf.feature.viewer.ViewerRoute
import com.paperloom.pdf.intent.ExternalOpenViewModel
import kotlinx.coroutines.flow.StateFlow

/**
 * The app's top-level UI: bottom tabs and current destination.
 *
 * @param entitlement current Play ownership for tool gating.
 * @param onPurchase launches checkout for a selected Play offer.
 * @param adConsent manages permission to request ads.
 * @param resultInterstitial result-only ad placement.
 * @param usageAnalytics records tool and PDF-open interactions.
 * @param homeNativeAdEnabled Remote Config's Home native-placement switch.
 * @param homeBannerEnabled Remote Config's Home banner switch.
 * @param resultInterstitialEnabled Remote Config's Result interstitial switch.
 * @param resultBannerEnabled Remote Config's Result banner switch.
 * @param modifier applied to the shell.
 * @param externalOpenViewModel resolves incoming PDFs.
 * @param onFinishActivity closes an externally opened viewer.
 */
@Composable
fun PaperloomApp(
    entitlement: StateFlow<ProEntitlement>,
    onPurchase: suspend (ProOffer) -> AppResult<Unit>,
    adConsent: AdConsent,
    resultInterstitial: ResultInterstitial,
    usageAnalytics: UsageAnalytics,
    modifier: Modifier = Modifier,
    homeNativeAdEnabled: Boolean = true,
    homeBannerEnabled: Boolean = true,
    searchBannerEnabled: Boolean = true,
    resultInterstitialEnabled: Boolean = true,
    resultBannerEnabled: Boolean = true,
    externalOpenViewModel: ExternalOpenViewModel = hiltViewModel(),
    onFinishActivity: () -> Unit = {}
) {
    val navController = rememberNavController()
    val currentDestination by navController.currentBackStackEntryAsState()
    val motion = PaperloomTheme.motion
    val inViewer = currentDestination?.destination?.hasRoute(ViewerRoute::class) == true
    val inHome = currentDestination?.destination?.hasRoute(HomeRoute::class) == true
    val currentActivity = LocalActivity.current
    val ownership by entitlement.collectAsStateWithLifecycle()
    val dismissedBanners by adConsent.dismissedBanners.collectAsStateWithLifecycle()
    val homeAdDismissed = BannerPlacement.Home in dismissedBanners
    val homeBannerAvailable = homeBannerEnabled && BuildConfig.ADS_ENABLED && BuildConfig.HOME_BANNER_AD_ID.isNotBlank()
    // The bottom bar belongs to the four tab roots only; pushed screens (viewer, tool picker and
    // configure, later tool steps) get the whole screen. Null = before the first destination.
    val onTabRoot = currentDestination?.destination?.let { destination ->
        TopLevelDestination.entries.any { destination.hasRoute(it.route::class) }
    } ?: true

    val externalRef by externalOpenViewModel.externalOpenRef.collectAsStateWithLifecycle()
    val isExternalOrigin by externalOpenViewModel.isExternalOrigin.collectAsStateWithLifecycle()

    LaunchedEffect(externalRef) {
        externalRef?.let { ref ->
            navController.navigateToViewer(ref)
            externalOpenViewModel.consumeExternalOpen()
        }
    }

    val onBack: () -> Unit = {
        if (isExternalOrigin && inViewer) {
            externalOpenViewModel.setInternalOrigin()
            onFinishActivity()
        } else {
            navController.popBackStack()
        }
    }

    BackHandler(enabled = inViewer && isExternalOrigin) {
        externalOpenViewModel.setInternalOrigin()
        onFinishActivity()
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            Column {
                if (inHome && currentActivity != null && homeBannerAvailable && !homeAdDismissed) {
                    HomeBannerAd(
                        activity = currentActivity,
                        consent = adConsent,
                        freeLoaded = ownership.hasLoaded && !ownership.isPro,
                        isHomeActive = { navController.currentDestination?.hasRoute(HomeRoute::class) == true }
                    )
                }
                // Expand/shrink (not slide) so the Scaffold's bottom padding animates with the bar.
                AnimatedVisibility(
                    visible = !inViewer && onTabRoot,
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
        }
    ) { innerPadding ->
        // Each destination applies the padding itself; the viewer ignores it (edge to edge).
        PaperloomNavHost(
            navController = navController,
            contentPadding = innerPadding,
            entitlement = entitlement,
            onPurchase = onPurchase,
            adConsent = adConsent,
            resultInterstitial = resultInterstitial,
            usageAnalytics = usageAnalytics,
            homeNativeAdEnabled = homeNativeAdEnabled && !homeBannerAvailable && !homeAdDismissed,
            searchBannerEnabled = searchBannerEnabled,
            resultInterstitialEnabled = resultInterstitialEnabled,
            resultBannerEnabled = resultBannerEnabled,
            onBack = onBack,
            allowWhatsNew = externalRef == null && !isExternalOrigin
        )
    }
}
