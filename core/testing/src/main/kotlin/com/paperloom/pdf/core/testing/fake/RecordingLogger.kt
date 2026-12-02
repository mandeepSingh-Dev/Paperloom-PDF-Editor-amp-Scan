/**
 * Fake [Logger] that records entries for assertions (`core:testing`, P2.4).
 *
 * Use it to check that code logs failures, and that it never logs personal data (ADR-007), e.g.
 * `assertTrue(logger.entries.none { "statement.pdf" in it.message })`.
 *
 * Convention for fakes: every repository interface added to `core:domain` gets a matching
 * `Fake<Name>` in this package, backed by in-memory state, with knobs to force failures
 * (e.g. `nextError = AppError.StorageFull()`). Tests use fakes, not mocks.
 */
package com.paperloom.pdf.core.testing.fake

import com.paperloom.pdf.core.common.logging.LogLevel
import com.paperloom.pdf.core.common.logging.Logger

/** In-memory logger; every call is evaluated and stored, regardless of level. */
class RecordingLogger : Logger {

    /** One recorded log call. */
    data class Entry(val level: LogLevel, val tag: String, val message: String, val throwable: Throwable?)

    private val recorded = mutableListOf<Entry>()

    /** Everything logged so far, oldest first. */
    val entries: List<Entry> get() = recorded.toList()

    override fun log(level: LogLevel, tag: String, throwable: Throwable?, message: () -> String) {
        recorded += Entry(level, tag, message(), throwable)
    }

    /** Forgets all entries. */
    fun clear() = recorded.clear()
}
