/**
 * Build file for the `:app` module, the installable Android application.
 *
 * `app` wires the modules together (DI graph, navigation host, `Application` class, intent
 * filters). Shared Android configuration (compile/min/target SDK, Java 17, test runner) comes
 * from the `paperloom.android.application` convention plugin; Compose is enabled by
 * `paperloom.android.application.compose`. Only app-specific settings live here: application
 * id, version and build types.
 */

plugins {
    alias(libs.plugins.paperloom.android.application)
    alias(libs.plugins.paperloom.android.application.compose)
}

android {
    namespace = "com.paperloom.pdf"

    defaultConfig {
        // Never change after the first Play upload (ADR-001).
        applicationId = "com.paperloom.pdf"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
}

dependencies {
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
    testImplementation(projects.core.testing)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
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