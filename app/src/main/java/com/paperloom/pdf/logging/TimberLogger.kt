/**
 * Timber-backed implementation of the [Logger] facade (`:app`, logging infrastructure, P1.7).
 *
 * Bound as the app-wide `Logger` by `LoggingModule`. It only forwards to Timber; which entries
 * survive is decided by the tree planted in `PaperloomApplication`: `Timber.DebugTree` in debug,
 * [ReleaseTree] (warnings/errors only, redacted) in release. Both builds omit raw exception text.
 */
package com.paperloom.pdf.logging

import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.core.common.logging.LogLevel
import com.paperloom.pdf.core.common.logging.LogRedactor
import com.paperloom.pdf.core.common.logging.Logger
import javax.inject.Inject
import javax.inject.Singleton
import timber.log.Timber

/** Forwards [Logger] calls to Timber with the given tag. */
@Singleton
class TimberLogger @Inject constructor() : Logger {

    override fun log(level: LogLevel, tag: String, throwable: Throwable?, message: () -> String) {
        // Release keeps WARN/ERROR only; return early so the message lambda is never evaluated.
        if (!BuildConfig.DEBUG && level < LogLevel.WARN) return

        // Exception text can contain document data that pattern-based redaction cannot recognize.
        val text = message()
        val diagnostic = if (throwable == null) text else "$text (${throwable.javaClass.simpleName})"
        val safeMessage = if (BuildConfig.DEBUG) LogRedactor.redact(diagnostic) else diagnostic
        Timber.tag(tag).log(level.toPriority(), safeMessage)
    }

    /** Maps [LogLevel] to `android.util.Log` priorities (constants avoid importing `Log`). */
    private fun LogLevel.toPriority(): Int = when (this) {
        LogLevel.DEBUG -> PRIORITY_DEBUG
        LogLevel.INFO -> PRIORITY_INFO
        LogLevel.WARN -> PRIORITY_WARN
        LogLevel.ERROR -> PRIORITY_ERROR
    }

    private companion object {
        const val PRIORITY_DEBUG = 3
        const val PRIORITY_INFO = 4
        const val PRIORITY_WARN = 5
        const val PRIORITY_ERROR = 6
    }
}
