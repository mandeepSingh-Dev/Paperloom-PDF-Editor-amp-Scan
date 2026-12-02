/**
 * Timber tree used in release builds (`:app`, logging infrastructure, P1.7, ADR-007).
 *
 * Keeps only WARN and ERROR, and runs the message (which already includes the stack trace)
 * through [LogRedactor] so file paths, URIs, file names and e-mail addresses never reach logcat.
 * When crash reporting is added (needs the Firebase project), errors will also be forwarded from
 * here as non-fatals.
 *
 * Extends `Timber.DebugTree` only to reuse its logcat writer (line splitting for long messages),
 * so this file never imports `android.util.Log`, which Detekt/Lint ban everywhere.
 */
package com.paperloom.pdf.logging

import com.paperloom.pdf.core.common.logging.LogRedactor
import timber.log.Timber

/** Release logging: warnings and errors only, always redacted. */
class ReleaseTree : Timber.DebugTree() {

    override fun isLoggable(tag: String?, priority: Int): Boolean = priority >= MIN_PRIORITY

    /**
     * Writes a redacted entry. Timber has already appended the throwable's stack trace to
     * [message], so the throwable is not passed on again (it would be printed unredacted).
     */
    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        super.log(priority, tag ?: DEFAULT_TAG, LogRedactor.redact(message), null)
    }

    private companion object {
        /** `android.util.Log.WARN`, written as a constant to avoid importing `Log`. */
        const val MIN_PRIORITY = 5
        const val DEFAULT_TAG = "Paperloom"
    }
}
