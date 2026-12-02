/**
 * Unit tests for [ClickDebouncer] (`core:ui`, P3.1b) with a fake clock.
 */
package com.paperloom.pdf.core.ui.motion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClickDebouncerTest {

    private var now = 1_000L
    private val debouncer = ClickDebouncer(windowMillis = 500) { now }

    @Test
    fun firstClickPasses() = assertTrue(debouncer.tryAcquire())

    @Test
    fun repeatInsideWindowIsDropped() {
        debouncer.tryAcquire()
        now += 499
        assertFalse(debouncer.tryAcquire())
    }

    @Test
    fun clickAfterWindowPassesAndRestartsWindow() {
        debouncer.tryAcquire()
        now += 500
        assertTrue(debouncer.tryAcquire())
        now += 100
        assertFalse(debouncer.tryAcquire())
    }

    @Test
    fun droppedClicksDoNotExtendTheWindow() {
        debouncer.tryAcquire() // t = 1000
        now += 300
        debouncer.tryAcquire() // dropped at 1300; window still ends at 1500
        now += 200
        assertTrue(debouncer.tryAcquire()) // 1500
    }
}
