/**
 * Shared code-quality configuration for the convention plugins (P1.4).
 *
 * - [configureDetekt] applies Detekt (static analysis) to every module, using the shared rules in
 *   `config/detekt/detekt.yml` on top of Detekt's defaults and a per-module `detekt-baseline.xml`.
 * - [configureAndroidLint] sets the same Android Lint policy on the app and every library.
 *
 * Formatting (ktlint via Spotless) is configured once in the root `build.gradle.kts`, not here.
 * Policy: existing findings live in baselines; anything new fails the build (and CI, P1.5).
 */
package com.paperloom.buildlogic

import com.android.build.api.dsl.Lint
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Applies the `dev.detekt` plugin and points it at the shared config and this module's baseline.
 *
 * Run `./gradlew detekt` to check and `./gradlew detektBaseline` to accept current findings.
 * A missing baseline file is fine: Detekt then reports every finding.
 */
internal fun Project.configureDetekt() {
    pluginManager.apply("dev.detekt")
    extensions.configure<DetektExtension> {
        // Our yml only lists differences from the defaults, so new Detekt rules apply automatically.
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.layout.projectDirectory.file("config/detekt/detekt.yml"))
        baseline.set(layout.projectDirectory.file("detekt-baseline.xml"))
        parallel.set(true)
    }
}

/**
 * Applies Paperloom's Android Lint policy.
 *
 * Warnings count as errors so that new issues fail the build; everything already present is
 * recorded in this module's `lint-baseline.xml` (regenerate with `./gradlew updateLintBaseline`).
 * Version-freshness checks are off: they change with every library release, not with our code,
 * and would make CI fail on days nobody touched anything.
 *
 * @param lint the module's `android.lint` block; the baseline file sits in the module directory.
 * @param banRawLog make `LogNotTimber` an error. Only the app sets this: the check ships inside
 *   Timber, which only the app depends on, and the app's `checkDependencies` run covers every
 *   library. In a library without Timber the id is unknown and lint would flag `UnknownIssueId`.
 */
internal fun Project.configureAndroidLint(lint: Lint, banRawLog: Boolean = false) {
    with(lint) {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        warningsAsErrors = true
        checkReleaseBuilds = true
        disable += setOf(
            "GradleDependency",
            "NewerVersionAvailable",
            "AndroidGradlePluginVersion",
            "ObsoleteLintCustomCheck"
        )
        if (banRawLog) {
            // ADR-007: raw android.util.Log is banned; logging goes through Logger (P1.7).
            // Detekt's ForbiddenImport enforces the same rule in pure-Kotlin modules.
            error += "LogNotTimber"
        }
    }
}
