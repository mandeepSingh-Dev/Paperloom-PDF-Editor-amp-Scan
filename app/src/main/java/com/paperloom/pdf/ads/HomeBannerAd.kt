/**
 * The fixed Home banner placement. It uses the existing Home consent and entitlement flow.
 */
package com.paperloom.pdf.ads

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.BuildConfig
import kotlinx.coroutines.launch

/**
 * Shows Home's banner only after UMP and verified Free ownership allow it.
 *
 * @param activity host for the consent form and ad.
 * @param consent current ad-eligibility state.
 * @param freeLoaded true when the current plan has loaded and is Free.
 * @param isHomeActive checks the current navigation destination for asynchronous consent callbacks.
 * @param modifier positions the banner above navigation.
 */
@Composable
internal fun HomeBannerAd(
    activity: Activity,
    consent: AdConsent,
    freeLoaded: Boolean,
    isHomeActive: () -> Boolean,
    modifier: Modifier = Modifier
) {
    ConsentBannerAd(
        activity = activity,
        consent = consent,
        placement = BannerPlacement.Home,
        unitId = BuildConfig.HOME_BANNER_AD_ID,
        freeLoaded = freeLoaded,
        isPlacementActive = isHomeActive,
        modifier = modifier
    )
}

/**
 * Applies [consent] and verified Free ownership before loading [unitId].
 *
 * @param activity host for UMP and the ad.
 * @param placement session dismissal identity for this slot.
 * @param freeLoaded whether Free ownership has loaded.
 * @param isPlacementActive guards asynchronous consent callbacks.
 * @param modifier position away from app actions.
 */
@Composable
internal fun ConsentBannerAd(
    activity: Activity,
    consent: AdConsent,
    placement: BannerPlacement,
    unitId: String,
    freeLoaded: Boolean,
    isPlacementActive: () -> Boolean,
    modifier: Modifier = Modifier
) {
    val dismissed by consent.dismissedBanners.collectAsStateWithLifecycle()
    if (placement in dismissed || unitId.isBlank() || !BuildConfig.ADS_ENABLED) return

    val status by consent.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val currentPlacementCheck by rememberUpdatedState(isPlacementActive)
    LifecycleResumeEffect(activity, freeLoaded) {
        val request = if (freeLoaded && !consent.canServeAds) {
            scope.launch { consent.prepare(activity) { currentPlacementCheck() } }
        } else {
            null
        }
        onPauseOrDispose { request?.cancel() }
    }
    if (freeLoaded && status.ready && consent.canServeAds) {
        DismissibleBannerAd(
            activity = activity,
            unitId = unitId,
            onDismiss = { consent.dismissBanner(placement) },
            modifier = modifier
        )
    }
}
