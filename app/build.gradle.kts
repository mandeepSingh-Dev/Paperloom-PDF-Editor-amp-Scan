/**
 * Build file for the `:app` module, the installable Android application.
 *
 * `app` wires the modules together (DI graph, navigation host, `Application` class, intent
 * filters). Shared Android configuration (compile/min/target SDK, Java 17, test runner) comes
 * from the `paperloom.android.application` convention plugin; Compose is enabled by
 * `paperloom.android.application.compose`; Hilt from `paperloom.hilt`. Only app-specific settings
 * live here: application id, version, build types, signing and app-level libraries.
 *
 * Build variants (P1.3):
 * - `debug`   — applicationId `com.paperloom.pdf.debug`, label "Paperloom Debug" (from
 *               `src/debug/res`), so it installs next to the Play Store build.
 * - `release` — R8 on, keep rules from `src/main/keepRules/` (incl. PdfBox), signed with the
 *               upload key described by `keystore.properties` (never committed; see
 *               `keystore.properties.example`) or `PAPERLOOM_*` environment variables on CI.
 */

import java.util.Properties

plugins {
    alias(libs.plugins.paperloom.android.application)
    alias(libs.plugins.paperloom.android.application.compose)
    alias(libs.plugins.paperloom.hilt)
    // Type-safe Navigation Compose routes are @Serializable classes.
    alias(libs.plugins.kotlin.serialization)
    // Generates the open-source licence list shown in About & licenses (P13.3; required for PdfBox).
    alias(libs.plugins.oss.licenses)
    alias(libs.plugins.androidx.baselineprofile)
}

/** Enables Crashlytics and R8 mapping upload for a dedicated release build. */
val crashlyticsEnabled = providers.gradleProperty("paperloomCrashlytics").orElse("false").get().toBooleanStrict()
/** Enables the Firebase config and the usage sharing switch on release builds. */
val analyticsEnabled = providers.gradleProperty("paperloomFirebaseAnalytics").orElse("false").get().toBooleanStrict()
/** Enables Remote Config, topic updates, Play Integrity and performance on the configured release. */
val firebaseServicesEnabled = providers.gradleProperty("paperloomFirebaseServices").orElse("false").get().toBooleanStrict()
val hasGoogleServicesJson = rootProject.file("app/google-services.json").isFile
if (hasGoogleServicesJson || crashlyticsEnabled || analyticsEnabled || firebaseServicesEnabled) {
    pluginManager.apply(libs.plugins.google.services.get().pluginId)
}
if (crashlyticsEnabled) {
    pluginManager.apply(libs.plugins.firebase.crashlytics.get().pluginId)
}
if (firebaseServicesEnabled) {
    pluginManager.apply(libs.plugins.firebase.performance.get().pluginId)
}

/** Store build mode requires real signing and an explicit version code. */
val storeBuild = providers.gradleProperty("paperloomStoreBuild").orElse("false").get().toBooleanStrict()
val versionCodeOverride = providers.gradleProperty("paperloomVersionCode").orNull
val releaseVersionCode = versionCodeOverride?.toIntOrNull() ?: 1
require(versionCodeOverride == null || versionCodeOverride.toIntOrNull() != null) {
    "paperloomVersionCode must be a whole number."
}
require(releaseVersionCode in 1..2_100_000_000) { "paperloomVersionCode is outside the Play Store range." }
val releaseVersionName = providers.gradleProperty("paperloomVersionName").orElse("1.0").get().trim()
require(releaseVersionName.isNotEmpty()) { "paperloomVersionName must not be blank." }

/**
 * Release signing values, read at configuration time from `keystore.properties` in the project
 * root, falling back to environment variables (for CI, P1.5). Every value is null when not set.
 * Secrets are never printed or logged (ADR-007).
 */
val releaseSigning: Map<String, String?> = run {
    val file = rootProject.file("keystore.properties")
    val props = Properties()
    if (file.isFile) file.inputStream().use(props::load)
    // property key in keystore.properties -> environment variable used when the file is absent
    mapOf(
        "storeFile" to "PAPERLOOM_KEYSTORE_FILE",
        "storePassword" to "PAPERLOOM_KEYSTORE_PASSWORD",
        "keyAlias" to "PAPERLOOM_KEY_ALIAS",
        "keyPassword" to "PAPERLOOM_KEY_PASSWORD"
    ).mapValues { (key, env) ->
        props.getProperty(key)?.takeIf { it.isNotBlank() }
            ?: providers.environmentVariable(env).orNull?.takeIf { it.isNotBlank() }
    }
}

/** True when all four signing values are present and the keystore file exists. */
val hasReleaseSigning: Boolean =
    releaseSigning.values.all { it != null } && rootProject.file(releaseSigning.getValue("storeFile")!!).isFile

if (storeBuild) {
    require(hasReleaseSigning) { "A Paperloom store build requires the upload keystore and signing credentials." }
    require(versionCodeOverride != null) { "A Paperloom store build requires an explicit paperloomVersionCode." }
}

/** Public Play identifiers and licensing key. See app/README.md for the Gradle property names. */
val playCatalog = mapOf(
    "SUBSCRIPTION_ID" to ("paperloomPlaySubscriptionId" to "paperloom_pro"),
    "MONTHLY_BASE_PLAN_ID" to ("paperloomPlayMonthlyBasePlanId" to "monthly"),
    "YEARLY_BASE_PLAN_ID" to ("paperloomPlayYearlyBasePlanId" to "yearly"),
    "YEARLY_TRIAL_OFFER_ID" to ("paperloomPlayYearlyTrialOfferId" to "7-day-trial"),
    "LIFETIME_ID" to ("paperloomPlayLifetimeId" to "paperloom_pro_lifetime"),
    "LICENSING_PUBLIC_KEY" to ("paperloomPlayLicensingPublicKey" to "")
)
/** Character set shared by Play IDs and the Base64 licensing key. */
val playConfigCharacters = Regex("[A-Za-z0-9._+/=-]*")

/** Google's sample app ID keeps builds installable when production AdMob IDs are unset. */
val sampleAdMobAppId = "ca-app-pub-3940256099942544~3347511713"
val adMobAppId = providers.gradleProperty("paperloomAdMobAppId").orElse("").get().trim()
val nativeAdId = providers.gradleProperty("paperloomAdMobNativeId").orElse("").get().trim()
val resultAdId = providers.gradleProperty("paperloomAdMobResultId").orElse("").get().trim()
val homeBannerAdId = providers.gradleProperty("paperloomAdMobHomeBannerId").orElse("").get().trim()
val resultBannerAdId = providers.gradleProperty("paperloomAdMobResultBannerId").orElse("").get().trim()
val adUnitIds = listOf(nativeAdId, resultAdId, homeBannerAdId, resultBannerAdId)
val sampleAdMobPublisher = "ca-app-pub-3940256099942544"
fun String.productionId(): String = takeUnless { it.startsWith(sampleAdMobPublisher) }.orEmpty()
val testAdsEnabled = providers.gradleProperty("paperloomAdMobTestAds").orElse("true").get().toBooleanStrict()
val productionAdIds = listOf(adMobAppId) + adUnitIds
val validAdId = Regex("ca-app-pub-[0-9]{16}[~/][0-9]{10}")
require(productionAdIds.all { it.isEmpty() || validAdId.matches(it) }) { "Invalid Paperloom AdMob ID." }
require(adMobAppId.isEmpty() || '~' in adMobAppId) { "AdMob application ID must contain ~." }
require(adUnitIds.all { it.isEmpty() || '/' in it }) { "AdMob unit IDs must contain /." }
val productionAdsEnabled = adMobAppId.productionId().isNotEmpty() &&
    adUnitIds.any { it.productionId().isNotEmpty() }

android {
    namespace = "com.paperloom.pdf"

    defaultConfig {
        // Never change after the first Play upload (ADR-001).
        applicationId = "com.paperloom.pdf"
        versionCode = releaseVersionCode
        versionName = releaseVersionName
        manifestPlaceholders["crashlyticsCollectionEnabled"] = crashlyticsEnabled.toString()
        buildConfigField("boolean", "ANALYTICS_ENABLED", analyticsEnabled.toString())
        manifestPlaceholders["analyticsCollectionDeactivated"] = (!analyticsEnabled).toString()
        buildConfigField("boolean", "FIREBASE_SERVICES_ENABLED", firebaseServicesEnabled.toString())
        manifestPlaceholders["performanceCollectionDeactivated"] = (!firebaseServicesEnabled).toString()
        manifestPlaceholders["adMobAppId"] = adMobAppId.ifEmpty { sampleAdMobAppId }
        playCatalog.forEach { (field, configuration) ->
            val (propertyName, defaultValue) = configuration
            val value = providers.gradleProperty(propertyName).orElse(defaultValue).get().trim()
            require(playConfigCharacters.matches(value)) { "Invalid Play billing property: $propertyName" }
            buildConfigField("String", "PLAY_$field", "\"$value\"")
        }
    }

    buildFeatures {
        // BuildConfig.DEBUG decides StrictMode and the Timber tree at startup (P1.6, P1.7).
        buildConfig = true
    }

    signingConfigs {
        // Only created when the upload key is available, so a fresh clone still configures.
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseSigning.getValue("storeFile")!!)
                storePassword = releaseSigning.getValue("storePassword")
                keyAlias = releaseSigning.getValue("keyAlias")
                keyPassword = releaseSigning.getValue("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Installs side by side with the store build; omitted when google-services.json is present.
            if (!rootProject.file("app/google-services.json").isFile) {
                applicationIdSuffix = ".debug"
                versionNameSuffix = "-debug"
            }
            buildConfigField("boolean", "ADS_ENABLED", testAdsEnabled.toString())
            buildConfigField("String", "HOME_NATIVE_AD_ID", "\"ca-app-pub-3940256099942544/2247696110\"")
            buildConfigField("String", "RESULT_INTERSTITIAL_AD_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "HOME_BANNER_AD_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "RESULT_BANNER_AD_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "SEARCH_BANNER_AD_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
        }
        release {
            manifestPlaceholders["crashlyticsCollectionEnabled"] = crashlyticsEnabled.toString()
            buildConfigField("boolean", "ANALYTICS_ENABLED", analyticsEnabled.toString())
            manifestPlaceholders["analyticsCollectionDeactivated"] = (!analyticsEnabled).toString()
            buildConfigField("boolean", "FIREBASE_SERVICES_ENABLED", firebaseServicesEnabled.toString())
            manifestPlaceholders["performanceCollectionDeactivated"] = (!firebaseServicesEnabled).toString()
            buildConfigField("boolean", "ADS_ENABLED", productionAdsEnabled.toString())
            buildConfigField("String", "HOME_NATIVE_AD_ID", "\"${nativeAdId.productionId()}\"")
            buildConfigField("String", "RESULT_INTERSTITIAL_AD_ID", "\"${resultAdId.productionId()}\"")
            buildConfigField("String", "HOME_BANNER_AD_ID", "\"${homeBannerAdId.productionId()}\"")
            buildConfigField("String", "RESULT_BANNER_AD_ID", "\"${resultBannerAdId.productionId()}\"")
            buildConfigField("String", "SEARCH_BANNER_AD_ID", "\"${homeBannerAdId.productionId()}\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
                // Rules are picked up from src/main/keepRules/ (rules.keep, pdfbox.keep).
            }
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                // No upload key on this machine: sign with the local debug key so the release
                // build can still be installed and smoke-tested. Play rejects debug-signed
                // uploads, so this can never reach the store by accident.
                logger.warn("Paperloom: keystore.properties not found - release is signed with the debug key.")
                signingConfigs.getByName("debug")
            }
        }
    }
}

dependencies {
    baselineProfile(projects.benchmark)
    implementation(libs.androidx.profileinstaller)
    if (crashlyticsEnabled) {
        releaseImplementation(libs.firebase.crashlytics)
    }
    // The app module is the composition root: it may depend on every core module.
    // (Features are added in their own phases.)
    implementation(projects.core.common)
    implementation(projects.core.model)
    implementation(projects.core.domain)
    implementation(projects.core.ui)
    implementation(projects.core.data)
    implementation(projects.core.pdf)
    implementation(projects.core.work)
    implementation(projects.core.billing)
    implementation(projects.core.analytics)
    implementation(libs.firebase.analytics)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.config)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.appcheck.playintegrity)
    implementation(libs.firebase.performance)
    implementation(libs.kotlinx.coroutines.play.services)
    // Feature modules (each a NavHost destination).
    implementation(projects.feature.files)
    implementation(projects.feature.home)
    implementation(projects.feature.viewer)
    implementation(projects.feature.tools)
    implementation(projects.feature.toolsPages)
    implementation(projects.feature.toolsSecurity)
    implementation(projects.feature.toolsCreate)
    implementation(projects.feature.annotate)
    implementation(projects.feature.sign)
    testImplementation(projects.core.testing)
    // P7.5: the Application supplies WorkManager's configuration with Hilt's worker factory.
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    implementation(libs.play.review)

    // Navigation host, Hilt-aware ViewModels and lifecycle-aware state collection.
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)

    // Logging backend behind the Logger facade (planted in P1.7).
    implementation(libs.timber)
    // Singleton ImageLoader with the PDF thumbnail fetcher (P5.1).
    implementation(libs.coil.compose)
    implementation(libs.play.services.oss.licenses)
    implementation(libs.google.mobile.ads)
    implementation(libs.google.ump)

    // Debug-only memory leak detection; installs itself, never shipped in release (P1.6).
    debugImplementation(libs.leakcanary.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.lottie.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
