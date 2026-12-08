/**
 * Runs release-like performance journeys from the separate benchmark APK.
 */
package com.paperloom.pdf.benchmark

import android.os.SystemClock
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.Configurator
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Collects startup and viewer code paths for ART precompilation. */
@RunWith(AndroidJUnit4::class)
class PaperloomProfile {
    /** AndroidX rule that saves the captured profile. */
    @get:Rule
    val profile = BaselineProfileRule()

    /** Launches the app, opens the corpus document, and scrolls in the viewer. */
    @Test
    fun capture() = profile.collect(packageName = TARGET_PACKAGE, includeInStartupProfile = false) {
        pressHome()
        startActivityAndWait()
        device.findCorpusRow().click()
        device.awaitRenderedPage()
        device.scrollPdf()
        device.pressBack()
    }
}

/** Measures the budgets in P14.1 against a profileable Paperloom build. */
@RunWith(AndroidJUnit4::class)
class PerformanceBenchmarks {
    /** AndroidX rule that records metrics and Perfetto traces for each iteration. */
    @get:Rule
    val benchmark = MacrobenchmarkRule()

    /** Measures cold startup before the app has a running process. */
    @Test
    fun coldStart() = benchmark.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.DEFAULT,
        iterations = ITERATIONS,
        startupMode = StartupMode.COLD,
        setupBlock = { pressHome() }
    ) {
        startActivityAndWait()
    }

    /** Measures elapsed time from opening the corpus row until the page image is observable. */
    @Test
    fun openPdf() {
        val elapsedTimes = mutableListOf<Long>()
        val configuration = Configurator.getInstance()
        val originalIdleTimeout = configuration.waitForIdleTimeout
        try {
            configuration.waitForIdleTimeout = 0
            benchmark.measureRepeated(
                packageName = TARGET_PACKAGE,
                metrics = listOf(FrameTimingMetric()),
                compilationMode = CompilationMode.DEFAULT,
                iterations = ITERATIONS,
                setupBlock = {
                    killProcess()
                    pressHome()
                    startActivityAndWait()
                    device.findCorpusRow()
                }
            ) {
                val row = device.findCorpusRow()
                val start = SystemClock.elapsedRealtime()
                row.click()
                device.awaitRenderedPage()
                elapsedTimes += SystemClock.elapsedRealtime() - start
                device.pressBack()
            }
        } finally {
            configuration.waitForIdleTimeout = originalIdleTimeout
        }
        reportOpenTimes(elapsedTimes)
    }

    /** Measures viewer frame timing during fixed-duration swipes. */
    @Test
    fun scrollViewer() = benchmark.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.DEFAULT,
        iterations = ITERATIONS,
        setupBlock = {
            killProcess()
            pressHome()
            startActivityAndWait()
            device.findCorpusRow().click()
            device.awaitRenderedPage()
        }
    ) {
        device.scrollPdf()
    }

    private companion object {
        const val ITERATIONS = 8
    }
}
