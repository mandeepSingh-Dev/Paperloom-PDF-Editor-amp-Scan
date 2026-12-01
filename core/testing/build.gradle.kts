/**
 * Build file for `:core:testing`.
 *
 * Test helpers shared by all modules: fakes for repository interfaces, coroutine test rules, screenshot test setup and the golden PDF corpus (P2.4, P2.5).
 *
 * Shared configuration (SDK levels, Java 17, namespace, test setup) comes from the
 * `paperloom.android.library` convention plugin in `build-logic`; this file only lists dependencies.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.library)
}

dependencies {
    api(projects.core.domain)
    api(libs.junit)
    // runTest, TestDispatcher and friends for coroutine-based tests.
    api(libs.kotlinx.coroutines.test)
}
