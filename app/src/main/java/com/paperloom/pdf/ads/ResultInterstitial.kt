/**
 * Result interstitial (:app). Loads on Result and shows at its explicit exit, at most once per process.
 */
package com.paperloom.pdf.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.paperloom.pdf.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single Result ad slot, called on the main thread.
 *
 * @param context application context for loading the ad.
 * @param consent verifies consent and Free ownership.
 */
@Singleton
class ResultInterstitial @Inject constructor(
    @ApplicationContext private val context: Context,
    private val consent: AdConsent
) {
    private var cached: InterstitialAd? = null
    private var loadedAt = 0L
    private var loading = false
    private var shown = false
    private var showing = false
    private var requestId = 0

    /** Discards an ad loaded under an earlier consent or ownership state. */
    fun invalidate() {
        cached = null
        requestId++
        loading = false
    }

    /** Preloads on Result if a fresh ad may be shown during this process. */
    fun prepare() {
        if (BuildConfig.RESULT_INTERSTITIAL_AD_ID.isBlank()) return
        if (shown || loading || !consent.canServeAds) return
        if (cached != null && SystemClock.elapsedRealtime() - loadedAt < MAX_AGE_MILLIS) return
        val request = ++requestId
        cached = null
        loading = true
        InterstitialAd.load(
            context,
            BuildConfig.RESULT_INTERSTITIAL_AD_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    if (request != requestId) return
                    loading = false
                    if (consent.canServeAds && !shown) {
                        cached = ad
                        loadedAt = SystemClock.elapsedRealtime()
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (request == requestId) loading = false
                }
            }
        )
    }

    /**
     * Completes an explicit Result exit, showing a ready interstitial on [activity] when eligible.
     *
     * @param onExit navigation to run immediately or after dismissal.
     */
    fun exit(activity: Activity, onExit: () -> Unit) {
        if (showing) return
        val ad = cached
        val fresh = SystemClock.elapsedRealtime() - loadedAt < MAX_AGE_MILLIS
        val eligible = !shown && fresh && consent.canServeAds
        val active = !activity.isFinishing && !activity.isDestroyed
        if (ad == null || !eligible || !active) {
            onExit()
        } else {
            cached = null
            showing = true
            var completed = false
            val completeExit = {
                if (!completed) {
                    completed = true
                    showing = false
                    onExit()
                }
            }
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    shown = true
                }

                override fun onAdDismissedFullScreenContent() {
                    completeExit()
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    completeExit()
                }
            }
            // A synchronous SDK failure must not strand the user on Result.
            val failed = runCatching { ad.show(activity) }.isFailure
            if (failed && !completed) completeExit()
        }
    }

    private companion object {
        const val MAX_AGE_MILLIS = 45 * 60 * 1_000L
    }
}
