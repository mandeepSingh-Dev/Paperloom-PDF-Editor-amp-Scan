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

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.paperloom.pdf.ads.AdConsent
import com.paperloom.pdf.ads.ResultInterstitial
import com.paperloom.pdf.core.billing.PlayPurchaseLauncher
import com.paperloom.pdf.core.domain.billing.EntitlementRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.settings.AppSettings
import com.paperloom.pdf.core.model.settings.ThemeMode
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.firstrun.FirstRunHost
import com.paperloom.pdf.intent.ExternalOpenParser
import com.paperloom.pdf.intent.ExternalOpenViewModel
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

    private val externalOpenViewModel: ExternalOpenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_PDFEditorScan)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Hand off to Compose as soon as its first frame is ready.
            splashScreen.setOnExitAnimationListener { view -> view.remove() }
        }
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            ExternalOpenParser.parse(intent)?.let { ref ->
                externalOpenViewModel.handleExternalOpen(ref)
            }
        }

        setContent {
            val preferences by settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val darkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            PaperloomTheme(darkTheme = darkTheme) {
                FirstRunHost(window = window) {
                    PaperloomApp(
                        entitlement = entitlements.entitlement,
                        onPurchase = { offer -> purchaseLauncher.launch(this, offer) },
                        adConsent = adConsent,
                        resultInterstitial = resultInterstitial,
                        externalOpenViewModel = externalOpenViewModel,
                        onFinishActivity = { finish() }
                    )
                }
            }
        }
    }

    /** Restores cached Pro and reconciles active Play ownership on each foreground entry. */
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { entitlements.refresh() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ExternalOpenParser.parse(intent)?.let { ref ->
            externalOpenViewModel.handleExternalOpen(ref)
        }
    }
}
