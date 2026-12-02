/**
 * Build file for `:core:testing`.
 *
 * Test helpers shared by all modules: fakes for repository interfaces, coroutine test rules, screenshot test setup and the golden PDF corpus (P2.4, P2.5).
 *
 * Shared configuration (SDK levels, Java 17, namespace, test setup) comes from the
 * `paperloom.android.library.compose` convention plugin in `build-logic`; this file only lists dependencies.
 * Compose-enabled because `captureVariants` takes composable content.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.library.compose)
}

android {
    // Corpus tests open PDFs with PdfBox, whose font/glyph data are Android assets of its AAR.
    testOptions.unitTests.isIncludeAndroidResources = true
}

tasks.withType<Test>().configureEach {
    // The corpus generator draws the "scanned page" bitmap; needs real pixels.
    systemProperty("robolectric.graphicsMode", "NATIVE")
}

dependencies {
    api(projects.core.domain)
    api(libs.junit)
    // runTest, TestDispatcher and friends for coroutine-based tests.
    api(libs.kotlinx.coroutines.test)
    // Robolectric + Roborazzi for captureVariants (screenshot tests run on the JVM).
    api(libs.robolectric)
    api(libs.roborazzi)
    api(libs.roborazzi.compose)
    api(libs.androidx.test.core.ktx)
    api(libs.androidx.compose.ui.test.junit4)
    // Generates and verifies the golden PDF corpus (P2.5). Only this module's own tests use PdfBox;
    // the shared CorpusFile API is plain Java I/O, so PdfBox (and its Bouncy Castle) stay off the
    // main classpath of every module that depends on core:testing.
    testImplementation(libs.pdfbox.android)
}
