/**
 * Persisted vault retry delays. A monotonic deadline governs retries within the current boot.
 */
package com.paperloom.pdf.core.data.vault

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Supplies Android's monotonic clock and boot identity for persistent retry waits. */
internal class VaultClock @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /** Current boot identity and clock values. */
    fun now(): VaultTime = VaultTime(boot = bootCount(), elapsed = SystemClock.elapsedRealtime())

    /** Some vendor builds restrict the global boot counter. */
    private fun bootCount(): Int = try {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, UNKNOWN_BOOT)
    } catch (_: SecurityException) {
        UNKNOWN_BOOT
    }
}

/** A coherent time snapshot for a retry operation. */
internal data class VaultTime(val boot: Int, val elapsed: Long)

/**
 * Retry state for one factor. Failed attempts and deadlines are written before reporting failure.
 */
internal data class VaultThrottle(
    val failures: Int = 0,
    val boot: Int = UNKNOWN_BOOT,
    val elapsedUntil: Long = 0,
    val delayMillis: Long = 0
) {
    /** Re-arms an outstanding delay after [now]'s boot changes instead of trusting a changed wall clock. */
    fun rebase(now: VaultTime): VaultThrottle {
        val bootChanged = now.boot != UNKNOWN_BOOT && boot != UNKNOWN_BOOT && boot != now.boot
        val elapsedReset = now.elapsed < elapsedUntil - delayMillis
        return if (delayMillis > 0 && (bootChanged || elapsedReset)) deadline(now, delayMillis) else this
    }

    /** Persists elapsed cooldowns as expired while retaining their retry escalation. */
    fun currentAt(now: VaultTime): VaultThrottle {
        val current = rebase(now)
        return if (current.secondsLeft(now) == 0L && current.delayMillis > 0) {
            current.copy(elapsedUntil = 0, delayMillis = 0)
        } else {
            current
        }
    }

    /** Retry seconds rounded up for [now]. */
    fun secondsLeft(now: VaultTime): Long {
        if (delayMillis == 0L) return 0
        val remaining = elapsedUntil - now.elapsed
        return (remaining.coerceIn(0L, delayMillis) + MILLIS - 1) / MILLIS
    }

    /** First delay after [FREE_ATTEMPTS] failures, then doubles up to a bounded wait. */
    fun failed(now: VaultTime): VaultThrottle {
        val count = (failures + 1).coerceAtMost(FREE_ATTEMPTS + MAX_DOUBLINGS)
        if (count < FREE_ATTEMPTS) return copy(failures = count)
        val delay = (BASE_DELAY_MILLIS shl (count - FREE_ATTEMPTS)).coerceAtMost(MAX_DELAY_MILLIS)
        return copy(failures = count).deadline(now, delay)
    }

    /** Attempts left before the first cooldown. */
    val attemptsLeft: Int get() = (FREE_ATTEMPTS - failures).coerceAtLeast(0)

    /** Binds [delay] to the monotonic clock for [now]'s boot. */
    private fun deadline(now: VaultTime, delay: Long): VaultThrottle = copy(
        boot = now.boot,
        elapsedUntil = now.elapsed + delay,
        delayMillis = delay
    )
}

private const val UNKNOWN_BOOT = -1
private const val FREE_ATTEMPTS = 5
private const val MAX_DOUBLINGS = 5
private const val MILLIS = 1000L
private const val BASE_DELAY_MILLIS = 30 * MILLIS
private const val MAX_DELAY_MILLIS = 15 * 60 * MILLIS
