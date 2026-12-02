/**
 * Time-window gate that lets one click through and drops repeats (`core:ui`, motion, P3.1b).
 *
 * Pure Kotlin so it's unit-tested without Android. Used by `debouncedClickable` and
 * `rememberDebouncedOnClick`, which every clickable component goes through (CLAUDE.md), so a
 * double tap never opens two screens or starts two tool jobs.
 */
package com.paperloom.pdf.core.ui.motion

/**
 * Lets a click through if at least [windowMillis] passed since the last accepted click.
 *
 * @param windowMillis minimum gap between accepted clicks.
 * @param clock monotonic milliseconds; `System.nanoTime` based by default (unaffected by the
 *   user changing the wall clock). Tests pass a fake.
 */
class ClickDebouncer(
    private val windowMillis: Long = DEFAULT_WINDOW_MILLIS,
    private val clock: () -> Long = { System.nanoTime() / NANOS_PER_MILLI }
) {
    private var lastAccepted: Long? = null

    /** Returns true (and starts a new window) if this click should run, false if it's a repeat. */
    fun tryAcquire(): Boolean {
        val now = clock()
        val last = lastAccepted
        if (last != null && now - last < windowMillis) return false
        lastAccepted = now
        return true
    }

    companion object {
        /** Default window: long enough to absorb a double tap, short enough to feel instant. */
        const val DEFAULT_WINDOW_MILLIS = 500L

        private const val NANOS_PER_MILLI = 1_000_000L
    }
}
