/**
 * Root build file.
 *
 * Declares every Gradle plugin the modules use with `apply false`. This puts one version of each
 * plugin on the build classpath (taken from `gradle/libs.versions.toml`); the convention plugins
 * in `build-logic` then apply them by id. Shared module configuration lives in `build-logic`,
 * not here.
 */
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.oss.licenses) apply false
}
