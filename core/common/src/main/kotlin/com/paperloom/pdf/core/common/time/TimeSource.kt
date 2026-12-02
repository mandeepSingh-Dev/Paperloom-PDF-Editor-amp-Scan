/**
 * Injectable wall clock (`core:common`, P4.5).
 *
 * Repositories that stamp records (recent files, tool history) take a [TimeSource] instead of
 * calling `System.currentTimeMillis()`, so tests can control time. `core:data` binds
 * [SystemTimeSource].
 */
package com.paperloom.pdf.core.common.time

/** Current time in epoch milliseconds. */
fun interface TimeSource {

    /** @return now, in milliseconds since 1970-01-01 UTC. */
    fun nowMillis(): Long
}

/** The real clock. */
object SystemTimeSource : TimeSource {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
