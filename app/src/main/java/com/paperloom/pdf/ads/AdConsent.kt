/**
 * Ad consent and entitlement gate (:app). Initializes Google Mobile Ads only after UMP permits requests.
 */
package com.paperloom.pdf.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.billing.EntitlementRepository
import com.paperloom.pdf.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Consent state shown to ad placements and Settings.
 *
 * @property ready can begin ad requests once Free ownership is confirmed.
 * @property privacyOptionsRequired whether UMP requires an entry to its privacy options form.
 */
data class AdConsentState(val ready: Boolean = false, val privacyOptionsRequired: Boolean = false)

/**
 * Coordinates the process-wide consent request and ad SDK initialization. Call from the main thread.
 *
 * @param context application context for UMP and the Mobile Ads SDK.
 * @param billing confirms Free ownership before production ads are permitted.
 * @param scope application lifetime for the SDK initialization callback.
 * @param dispatchers moves SDK initialization off the main thread.
 */
@Singleton
class AdConsent @Inject constructor(
    @ApplicationContext private val context: Context,
    private val billing: EntitlementRepository,
    @ApplicationScope private val scope: CoroutineScope,
    private val dispatchers: DispatcherProvider
) {
    private val consent by lazy { UserMessagingPlatform.getConsentInformation(context) }
    private val state = MutableStateFlow(AdConsentState())
    private val dismissed = MutableStateFlow<Set<BannerPlacement>>(emptySet())
    private var verifiedFree = false
    private var requesting = false
    private var consentChecked = false
    private var initializing = false
    private var initialized = false

    /** Observable readiness and privacy options visibility. */
    val status = state.asStateFlow()

    /** Banner placements dismissed for the current app process. */
    internal val dismissedBanners = dismissed.asStateFlow()

    /** Suppresses [placement] until the app process restarts. */
    internal fun dismissBanner(placement: BannerPlacement) {
        dismissed.value += placement
    }

    /** Whether a slot can load or display an ad right now. */
    val canServeAds: Boolean
        get() = BuildConfig.ADS_ENABLED && verifiedFree && state.value.ready && !billing.entitlement.value.isPro

    /**
     * Checks eligibility on Home and shows consent if required.
     *
     * @param activity active Home activity that can show the form.
     * @param isHomeActive verifies Home is still the current destination before a callback opens the form.
     */
    suspend fun prepare(activity: Activity, isHomeActive: () -> Boolean) {
        if (!BuildConfig.ADS_ENABLED || billing.entitlement.value.isPro || requesting) return
        requesting = true
        var handedOff = false
        try {
            val sampleWithoutBilling = BuildConfig.DEBUG && BuildConfig.PLAY_LICENSING_PUBLIC_KEY.isBlank()
            verifiedFree = sampleWithoutBilling || billing.refresh().getOrNull()?.isPro == false
            if (!verifiedFree) state.value = state.value.copy(ready = false)
            if (verifiedFree && !billing.entitlement.value.isPro && isHomeActive()) {
                if (consentChecked) {
                    updateReadiness()
                } else {
                    requestConsent(activity, isHomeActive)
                    handedOff = true
                }
            }
        } finally {
            if (!handedOff) requesting = false
        }
    }

    /**
     * Displays UMP privacy options on [activity].
     *
     * @param onFinished receives true if UMP completed without a form error.
     */
    fun showPrivacyOptions(activity: Activity, onFinished: (Boolean) -> Unit) {
        state.value = state.value.copy(ready = false)
        consentChecked = false
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            consentChecked = error == null
            updateReadiness()
            onFinished(consentChecked)
        }
    }

    private fun requestConsent(activity: Activity, isHomeActive: () -> Boolean) {
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                if (isHomeActive() && !activity.isDestroyed && !billing.entitlement.value.isPro) {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                        requesting = false
                        consentChecked = error == null
                        updateReadiness()
                    }
                } else {
                    requesting = false
                    updateReadiness()
                }
            },
            {
                requesting = false
                updateReadiness()
            }
        )
    }

    private fun updateReadiness() {
        val allowed = consentChecked && consent.canRequestAds()
        val privacyOptions =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        state.value = AdConsentState(
            ready = allowed && initialized && verifiedFree,
            privacyOptionsRequired = privacyOptions
        )
        val needsInitialization = allowed && !initialized && !initializing
        if (needsInitialization && verifiedFree && !billing.entitlement.value.isPro) {
            initializing = true
            scope.launch(dispatchers.io) {
                MobileAds.initialize(context) {
                    scope.launch(dispatchers.main) {
                        initializing = false
                        initialized = true
                        updateReadiness()
                    }
                }
            }
        }
    }
}
