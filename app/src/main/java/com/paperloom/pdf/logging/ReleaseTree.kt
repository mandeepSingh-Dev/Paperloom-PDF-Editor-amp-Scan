/**
 * Timber tree used in release builds (`:app`, logging infrastructure, P1.7, ADR-007).
 *
 * Keeps only WARN and ERROR and redacts matched paths, URIs, file names, and email addresses.
 * The application logger passes an exception type with its message and omits the exception text.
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
     * Writes the redacted [message]. Timber already formats any throwable supplied by direct callers,
     * so only the redacted string is forwarded to the log writer.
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
