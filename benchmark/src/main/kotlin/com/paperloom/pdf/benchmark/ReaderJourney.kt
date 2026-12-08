/**
 * Shared on-device interactions with Paperloom's Home and PDF viewer.
 */
package com.paperloom.pdf.benchmark

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

/** Application ID of the release-like target variant. */
internal const val TARGET_PACKAGE = "com.paperloom.pdf"

private const val FIXTURE = "large_300_pages.pdf"
private const val RENDERED_PAGE = "paperloom_rendered_pdf_page"
private const val SHORT_WAIT_MS = 1_500L
private const val PAGE_TIMEOUT_MS = 10_000L
private const val POLL_MS = 16L
private const val SWIPE_STEPS = 35

/**
 * Finds the seeded corpus document in the Home recents.
 * @return The document row, or throws if the benchmark fixture has not been opened on this build.
 */
internal fun UiDevice.findCorpusRow(): UiObject2 {
    val selector = By.text(FIXTURE)
    val visible = wait(Until.findObject(selector), SHORT_WAIT_MS)
    if (visible != null) return visible
    swipe(displayWidth / 2, displayHeight * 3 / 4, displayWidth / 2, displayHeight / 3, SWIPE_STEPS)
    return checkNotNull(wait(Until.findObject(selector), SHORT_WAIT_MS)) {
        "Open the benchmark corpus PDF once, return to Home, and retry."
    }
}

/** Waits for a loaded page image and throws if the viewer never renders a page. */
internal fun UiDevice.awaitRenderedPage() {
    val deadline = SystemClock.uptimeMillis() + PAGE_TIMEOUT_MS
    val page = By.res(RENDERED_PAGE).pkg(TARGET_PACKAGE)
    while (!hasObject(page)) {
        check(SystemClock.uptimeMillis() < deadline) { "The PDF viewer did not render a page." }
        SystemClock.sleep(POLL_MS)
    }
}

/** Swipes through the document in both directions to limit drift in the saved reading position. */
internal fun UiDevice.scrollPdf() {
    val x = displayWidth / 2
    val top = displayHeight / 3
    val bottom = displayHeight * 3 / 4
    repeat(3) { check(swipe(x, bottom, x, top, SWIPE_STEPS)) }
    repeat(3) { check(swipe(x, top, x, bottom, SWIPE_STEPS)) }
}

/**
 * Publishes the observed open latencies in the instrumentation output.
 * @param samples Elapsed times in milliseconds for successful measurement iterations.
 */
internal fun reportOpenTimes(samples: List<Long>) {
    val message = Bundle().apply { putString("stream", "\nPDF open latency (ms): $samples\n") }
    InstrumentationRegistry.getInstrumentation().sendStatus(Activity.RESULT_OK, message)
}
