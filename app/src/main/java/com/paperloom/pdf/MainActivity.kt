/**
 * Single activity hosting all Compose UI (`:app` module).
 *
 * `@AndroidEntryPoint` lets Hilt inject into this activity and makes `hiltViewModel()` work in
 * the composables it hosts. Content is the navigation shell `PaperloomApp` (P2.3), which replaced
 * the template greeting. `PaperloomTheme` (core:ui, P3.1) replaced the template theme;
 * incoming VIEW and SEND PDF intents are parsed and handled in P6.2. The first-run host (P13.1)
 * resolves onboarding before it hands off to navigation. The activity applies theme settings and refreshes Play Pro.
 */
package com.paperloom.pdf

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.paperloom.pdf.ads.AdConsent
import com.paperloom.pdf.ads.ResultInterstitial
import com.paperloom.pdf.applock.AppLockHost
import com.paperloom.pdf.applock.AppLockViewModel
import com.paperloom.pdf.core.analytics.OpenSource
import com.paperloom.pdf.core.analytics.UsageAnalytics
import com.paperloom.pdf.core.analytics.UsageEvent
import com.paperloom.pdf.core.billing.PlayPurchaseLauncher
import com.paperloom.pdf.core.domain.billing.EntitlementRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.settings.ThemeMode
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.firstrun.FirstRunHost
import com.paperloom.pdf.firebase.AppUpdateDialog
import com.paperloom.pdf.firebase.PaperloomRemoteConfig
import com.paperloom.pdf.firebase.TopicUpdates
import com.paperloom.pdf.firstrun.StartupSplash
import com.paperloom.pdf.intent.ExternalOpenParser
import com.paperloom.pdf.intent.ExternalOpenViewModel
import com.paperloom.pdf.language.AppLanguages
import com.paperloom.pdf.navigation.PaperloomApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/** The app's only activity; sets up edge-to-edge drawing, intent parsing, and Compose content. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    /** Preferences driving the app-wide appearance. */
    @Inject
    lateinit var settings: SettingsRepository

    /** Receives fixed app and tool events when usage sharing is enabled. */
    @Inject
    lateinit var usageAnalytics: UsageAnalytics

    /** Activated Firebase release configuration. */
    @Inject
    internal lateinit var remoteConfig: PaperloomRemoteConfig

    /** Optional Paperloom updates topic. */
    @Inject
    internal lateinit var topicUpdates: TopicUpdates

    /** Rechecks Play ownership when the activity comes to the foreground. */
    @Inject
    lateinit var entitlements: EntitlementRepository

    /** Opens Play checkout from the paywall on this activity. */
    @Inject
    lateinit var purchaseLauncher: PlayPurchaseLauncher

    /** Holds the app-level consent and entitlement gate for ads. */
    @Inject
    lateinit var adConsent: AdConsent

    /** Holds the one-shot Result interstitial for this process. */
    @Inject
    lateinit var resultInterstitial: ResultInterstitial

    private val appLock: AppLockViewModel by viewModels()
    private var appLockSecureFlag = false
    private var lockGateComposed = false
    private val externalOpenViewModel: ExternalOpenViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguages.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_PDFEditorScan)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Hand off to Compose as soon as its first frame is ready.
            splashScreen.setOnExitAnimationListener { view -> view.remove() }
        }
        enableEdgeToEdge()
        applyRecentsProtection(appLock.state.value.policy?.hideRecents != false)
        // Android can start drawing before Compose replaces a resumed PDF with the gate.
        window.decorView.viewTreeObserver.addOnPreDrawListener { !appLock.state.value.locked || lockGateComposed }
        lifecycleScope.launch {
            appLock.state.collect { applyRecentsProtection(it.policy?.hideRecents != false) }
        }

        if (savedInstanceState == null) {
            remoteConfig.recordAppOpen()
            handleOpenIntent(intent, isLaunch = true)
        }

        setContent {
            val preferences by settings.settings.collectAsStateWithLifecycle(initialValue = null)
            val releaseConfig by remoteConfig.state.collectAsStateWithLifecycle()
            val appOpenCount by remoteConfig.appOpenCount.collectAsStateWithLifecycle()
            val darkTheme = when (preferences?.themeMode) {
                null, ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            PaperloomTheme(darkTheme = darkTheme) {
                var introFinished by rememberSaveable { mutableStateOf(false) }
                if (introFinished) {
                    AppLockHost(appLock, onExit = { finish() }, onGateComposed = { lockGateComposed = it }) {
                        FirstRunHost(window = window, appearanceReady = preferences != null) {
                            PaperloomApp(
                                entitlement = entitlements.entitlement,
                                onPurchase = { offer -> purchaseLauncher.launch(this, offer) },
                                adConsent = adConsent,
                                resultInterstitial = resultInterstitial,
                                usageAnalytics = usageAnalytics,
                                homeNativeAdEnabled = releaseConfig.homeNative,
                                homeBannerEnabled = releaseConfig.homeBanner,
                                searchBannerEnabled = releaseConfig.searchBanner,
                                resultBannerEnabled = releaseConfig.resultBanner,
                                resultInterstitialEnabled = releaseConfig.resultInterstitial,
                                externalOpenViewModel = externalOpenViewModel,
                                onFinishActivity = { finish() }
                            )
                        }
                    }
                    AppUpdateDialog(config = releaseConfig, openCount = appOpenCount, onExit = { finish() })
                } else {
                    // The pre-draw lock check can draw this surface because it contains only branding.
                    SideEffect { lockGateComposed = true }
                    StartupSplash(onIntroFinished = { introFinished = true })
                }
            }
        }
    }

    override fun onStart() {
        appLock.onStart()
        super.onStart()
    }

    override fun onStop() {
        if (!isChangingConfigurations) appLock.onStop()
        super.onStop()
    }

    private fun applyRecentsProtection(hide: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!hide)
        } else if (hide != appLockSecureFlag) {
            // Before API 33 the secure window flag protects task snapshots and screenshots together.
            val secure = WindowManager.LayoutParams.FLAG_SECURE
            if (hide) window.addFlags(secure) else window.clearFlags(secure)
            appLockSecureFlag = hide
        }
    }

    /** Restores cached Pro and reconciles active Play ownership on each foreground entry. */
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { entitlements.refresh() }
        remoteConfig.refresh()
        topicUpdates.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenIntent(intent, isLaunch = false)
    }

    private fun handleOpenIntent(intent: Intent, isLaunch: Boolean) {
        val ref = ExternalOpenParser.parse(intent)
        val source = when {
            ref == null -> OpenSource.Launcher
            intent.action == Intent.ACTION_SEND -> OpenSource.ShareIntent
            else -> OpenSource.ViewIntent
        }
        if (isLaunch) usageAnalytics.record(UsageEvent.AppOpened(source))
        if (ref != null) {
            usageAnalytics.record(UsageEvent.PdfOpenRequested(source))
            externalOpenViewModel.handleExternalOpen(ref)
        }
    }
}
