/**
 * Logging facade for every Paperloom module (`core:common`, pure Kotlin).
 *
 * All code logs through [Logger] instead of `android.util.Log` (banned by Detekt/Lint, ADR-007).
 * The app module binds it to Timber with Hilt (`TimberLogger`): full logs in debug, only
 * redacted warnings/errors in release. Pure-Kotlin modules and tests can use [NoOpLogger].
 *
 * Privacy rule: never pass file names, paths, URIs, file contents, passwords or PINs. The release
 * backend also runs [LogRedactor] as a safety net, but callers must not rely on it.
 */
package com.paperloom.pdf.core.common.logging

/** Severity of a log entry, lowest first. */
enum class LogLevel { DEBUG, INFO, WARN, ERROR }

/**
 * Writes log entries. Implementations decide where entries go and which levels are kept.
 *
 * Messages are lambdas so building the string (e.g. interpolation) costs nothing when the level
 * is filtered out, as happens for DEBUG/INFO in release builds.
 */
interface Logger {

    /**
     * Writes one entry.
     *
     * @param level severity of the entry.
     * @param tag short component name, e.g. `"PdfRepository"`; never user data.
     * @param throwable optional error whose stack trace is attached.
     * @param message builds the text; only called if [level] is kept.
     */
    fun log(level: LogLevel, tag: String, throwable: Throwable? = null, message: () -> String)

    /** Debug detail; dropped in release builds. */
    fun d(tag: String, message: () -> String) = log(LogLevel.DEBUG, tag, null, message)

    /** Notable normal events; dropped in release builds. */
    fun i(tag: String, message: () -> String) = log(LogLevel.INFO, tag, null, message)

    /** Recoverable problems; kept (redacted) in release. */
    fun w(tag: String, throwable: Throwable? = null, message: () -> String) =
        log(LogLevel.WARN, tag, throwable, message)

    /** Failures; kept (redacted) in release and, later, sent to crash reporting as non-fatals. */
    fun e(tag: String, throwable: Throwable? = null, message: () -> String) =
        log(LogLevel.ERROR, tag, throwable, message)
}

/** Logger that discards everything; for unit tests and pure-Kotlin code without DI. */
object NoOpLogger : Logger {
    override fun log(level: LogLevel, tag: String, throwable: Throwable?, message: () -> String) = Unit
}
