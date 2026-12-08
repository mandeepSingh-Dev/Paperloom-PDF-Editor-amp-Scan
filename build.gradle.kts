/**
 * Root build file.
 *
 * Declares every Gradle plugin the modules use with `apply false`. This puts one version of each
 * plugin on the build classpath (taken from `gradle/libs.versions.toml`); the convention plugins
 * in `build-logic` then apply them by id. Shared module configuration lives in `build-logic`,
 * not here.
 *
 * Exception: Spotless (formatting, P1.4) is applied here, once for the whole repository, so one
 * `./gradlew spotlessCheck` / `spotlessApply` covers every module and `build-logic` too.
 * Rules: ktlint (android_studio style, `.editorconfig`) + Compose rules.
 */
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.oss.licenses) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.firebase.performance) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless)
}

spotless {
    val ktlintVersion = libs.versions.ktlint.get()
    // CLAUDE.md requires a KDoc file header at the top of every Kotlin file and script; ktlint's
    // kdoc rule rejects KDoc not attached to a declaration, so it is off (also in .editorconfig,
    // repeated here because Spotless doesn't apply every editorconfig section to *.kts).
    // The Compose-rules allowlist is repeated here for the same reason: theme CompositionLocals
    // (P3.1, P4K.4) must pass the compositionlocal-allowlist rule.
    val overrides = mapOf<String, Any>(
        "ktlint_standard_kdoc" to "disabled",
        "compose_allowed_composition_locals" to
            "LocalPaperloomColors,LocalPaperloomSpacing,LocalPaperloomGradients,LocalPaperloomMotion,LocalPaperloomTones"
    )
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**", "**/.gradle/**")
        ktlint(ktlintVersion)
            .setEditorConfigPath(rootProject.file(".editorconfig"))
            .editorConfigOverride(overrides)
            .customRuleSets(listOf(libs.compose.rules.ktlint.get().toString()))
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**", "**/.gradle/**")
        ktlint(ktlintVersion)
            .setEditorConfigPath(rootProject.file(".editorconfig"))
            .editorConfigOverride(overrides)
    }
}
