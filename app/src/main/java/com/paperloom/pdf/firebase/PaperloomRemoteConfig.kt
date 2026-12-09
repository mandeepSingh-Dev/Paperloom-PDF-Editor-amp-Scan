/**
 * Reads and validates Remote Config flags for release updates and advertising.
 */
package com.paperloom.pdf.firebase

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

/**
 * Remote flags with local fallbacks. The existing native and interstitial placements keep their
 * current behavior until an explicit remote value changes them.
 *
 * @property homeNative existing Home native placement.
 * @property homeBanner Phase 20 Home banner placement.
 * @property resultBanner Phase 20 Result banner placement.
 * @property resultInterstitial existing Result exit placement.
 * @property requiredVersion version code required to keep using the app, or zero.
 * @property recommendedVersion version code eligible for a dismissible prompt, or zero.
 * @property latestVersionName optional version label shown in the update dialog.
 * @property requiredMessage optional message for the required update.
 * @property optionalOpenInterval fresh launches between optional prompts, or zero to disable them.
 * @property updateUrl optional Play Store URL for this app.
 */
internal data class ReleaseConfig(
    val homeNative: Boolean = true,
    val homeBanner: Boolean = true,
    val searchBanner: Boolean = true,
    val resultBanner: Boolean = true,
    val resultInterstitial: Boolean = true,
    val requiredVersion: Int = 0,
    val recommendedVersion: Int = 0,
    val latestVersionName: String = "",
    val requiredMessage: String = "",
    val optionalOpenInterval: Int = 5,
    val updateUrl: String = ""
)

/**
 * Publishes activated release settings and tracks the cadence of optional update prompts.
 *
 * @param context application context for the persisted launch count.
 * @param scope application lifetime scope.
 * @param dispatchers provides the disk I/O dispatcher for the launch count.
 */
@Singleton
internal class PaperloomRemoteConfig @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
    private val dispatchers: DispatcherProvider
) {
    private val current = MutableStateFlow(ReleaseConfig())
    private val launchCounter = MutableStateFlow(0L)
    private val launchMutex = Mutex()
    private var client: FirebaseRemoteConfig? = null

    /** The most recently activated configuration, or the local defaults. */
    val state = current.asStateFlow()

    /** Number of fresh app launches on this installation, or zero until loaded. */
    val appOpenCount = launchCounter.asStateFlow()

    /** Counts one fresh activity launch without blocking startup or counting recreation. */
    fun recordAppOpen() {
        if (!firebaseServicesAvailable(context)) return
        scope.launch(dispatchers.io) {
            launchMutex.withLock {
                val prefs = context.getSharedPreferences(UPDATE_PROMPT_PREFS, Context.MODE_PRIVATE)
                val previous = prefs.getLong(APP_OPEN_COUNT, 0L)
                val count = if (previous in 0 until Long.MAX_VALUE) previous + 1 else 1L
                prefs.edit { putLong(APP_OPEN_COUNT, count) }
                launchCounter.value = count
            }
        }
    }

    /** Loads activated values immediately and starts a fetch without delaying the splash. */
    fun start() {
        val config = FirebaseRemoteConfig.getInstance()
        client = config
        config.ensureInitialized().addOnSuccessListener {
            Timber.w("PaperloomRemoteConfig: Initialized successfully")
            applyValues(config)
            val settings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(FETCH_INTERVAL_SECONDS)
                .build()
            config.setConfigSettingsAsync(settings).addOnSuccessListener {
                Timber.w("PaperloomRemoteConfig: Settings applied, refreshing...")
                refresh()
            }
        }
        config.addOnConfigUpdateListener(object : ConfigUpdateListener {
            override fun onUpdate(configUpdate: ConfigUpdate) {
                Timber.w("PaperloomRemoteConfig: Real-time config update received")
                config.activate().addOnSuccessListener { applyValues(config) }
            }

            override fun onError(error: FirebaseRemoteConfigException) {
                Timber.e(error, "PaperloomRemoteConfig: Config update error")
            }
        })
    }

    /** Checks for newer values using Firebase's configured cache interval. */
    fun refresh() {
        val config = client ?: return
        config.fetchAndActivate().addOnSuccessListener {
            Timber.w("PaperloomRemoteConfig: Fetch and activate success")
            applyValues(config)
        }.addOnFailureListener { exception ->
            Timber.e(exception, "PaperloomRemoteConfig: Fetch and activate failed")
        }
    }

    private fun applyValues(config: FirebaseRemoteConfig) {
        val required = config.version(MINIMUM_VERSION)
        val recommended = config.version(LATEST_VERSION)
        val intervalRaw = config.getValue(OPTIONAL_UPDATE_INTERVAL).asString().trim()
        val interval = intervalRaw.toIntOrNull() ?: intervalRaw.toDoubleOrNull()?.toInt()
            ?: ReleaseConfig().optionalOpenInterval
        val cfg = ReleaseConfig(
            homeNative = config.flag(HOME_NATIVE, fallback = true),
            homeBanner = config.flag(HOME_BANNER, fallback = true),
            searchBanner = config.flag(SEARCH_BANNER, fallback = true),
            resultBanner = config.flag(RESULT_BANNER, fallback = true),
            resultInterstitial = config.flag(RESULT_INTERSTITIAL, fallback = true),
            requiredVersion = required.takeIf { it > BuildConfig.VERSION_CODE } ?: 0,
            recommendedVersion = recommended.takeIf { it > BuildConfig.VERSION_CODE } ?: 0,
            latestVersionName = config.getValue(LATEST_VERSION_NAME).asString().trim().take(MAX_VERSION_LABEL_LENGTH),
            requiredMessage = config.getValue(FORCE_UPDATE_MESSAGE).asString().trim().take(MAX_UPDATE_MESSAGE_LENGTH),
            optionalOpenInterval = interval.coerceAtLeast(0),
            updateUrl = config.getValue(UPDATE_URL).asString().trim()
        )
        Timber.w("PaperloomRemoteConfig: Applied config -> requiredVersion=${cfg.requiredVersion}, recommendedVersion=${cfg.recommendedVersion}, homeBanner=${cfg.homeBanner}, searchBanner=${cfg.searchBanner}, resultBanner=${cfg.resultBanner}")
        current.value = cfg
    }

    private fun FirebaseRemoteConfig.flag(key: String, fallback: Boolean = false): Boolean =
        getValue(key).asString().trim().lowercase().toBooleanStrictOrNull() ?: fallback

    private fun FirebaseRemoteConfig.version(key: String): Int {
        val raw = getValue(key).asString().trim()
        val intVal = raw.toIntOrNull()
        if (intVal != null && intVal in 1..MAX_PLAY_VERSION) {
            return intVal
        }
        val dbl = raw.toDoubleOrNull()
        if (dbl != null) {
            val converted = dbl.toInt()
            if (converted in 1..MAX_PLAY_VERSION) {
                return converted
            }
        }
        return 0
    }

    private companion object {
        const val FETCH_INTERVAL_SECONDS = 3_600L
        const val MAX_PLAY_VERSION = 2_100_000_000
        const val HOME_NATIVE = "home_native_enabled"
        const val HOME_BANNER = "home_banner_enabled"
        const val SEARCH_BANNER = "search_banner_enabled"
        const val RESULT_BANNER = "result_banner_enabled"
        const val RESULT_INTERSTITIAL = "result_interstitial_enabled"
        const val FORCE_UPDATE_MESSAGE = "force_update_message"
        const val MINIMUM_VERSION = "min_required_version_code"
        const val LATEST_VERSION = "latest_version_code"
        const val LATEST_VERSION_NAME = "latest_version_name"
        const val OPTIONAL_UPDATE_INTERVAL = "optional_update_open_interval"
        const val UPDATE_URL = "update_url"
        const val UPDATE_PROMPT_PREFS = "paperloom_update_prompt"
        const val APP_OPEN_COUNT = "app_open_count"
        const val MAX_VERSION_LABEL_LENGTH = 40
        const val MAX_UPDATE_MESSAGE_LENGTH = 500
    }
}
