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
    val status by consent.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val currentHomeCheck by rememberUpdatedState(isHomeActive)
    LifecycleResumeEffect(activity, freeLoaded) {
        val request = if (freeLoaded) scope.launch { consent.prepare(activity) { currentHomeCheck() } } else null
        onPauseOrDispose { request?.cancel() }
    }
    if (freeLoaded && status.ready && consent.canServeAds) {
        DismissibleBannerAd(
            activity = activity,
            unitId = BuildConfig.HOME_BANNER_AD_ID,
            onDismiss = { consent.dismissBanner(BannerPlacement.Home) },
            modifier = modifier
        )
    }
}
