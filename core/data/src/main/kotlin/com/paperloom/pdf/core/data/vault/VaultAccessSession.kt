/**
 * Process-local vault authorization with a generation fence for stale prompt callbacks.
 */
package com.paperloom.pdf.core.data.vault

import com.paperloom.pdf.core.domain.vault.VaultSession
import javax.inject.Inject
import javax.inject.Singleton

/** Authentication never survives process death. */
@Singleton
internal class VaultAccessSession @Inject constructor() : VaultSession {
    private val monitor = Any()
    private var generation = 0L
    private var method: UnlockMethod? = null

    /** Current authorization, used by encrypted record operations. */
    override val isUnlocked: Boolean get() = synchronized(monitor) { method != null }

    /** PIN and recovery may enroll biometrics or replace recovery credentials. */
    val allowsCredentialChanges: Boolean get() = synchronized(monitor) { method == UnlockMethod.Credential }

    /** Snapshot for a pending authentication or streaming read. */
    fun ticket(): Long = synchronized(monitor) { generation }

    /** True when the unlocked generation associated with [ticket] is still active. */
    fun permits(ticket: Long): Boolean = synchronized(monitor) { generation == ticket && method != null }

    /** True if a credential change may still be committed for [ticket]. */
    fun canChange(ticket: Long): Boolean = synchronized(monitor) {
        generation == ticket && method == UnlockMethod.Credential
    }

    /** Opens [via] only if [ticket] has not been invalidated by Lock. */
    fun open(ticket: Long, via: UnlockMethod): Boolean = synchronized(monitor) {
        if (generation != ticket) {
            false
        } else {
            method = via
            true
        }
    }

    /** Locks and rejects all outstanding tickets. */
    override fun lock() {
        synchronized(monitor) {
            generation++
            method = null
        }
    }
}

/** Which class of operation established the active session. */
internal enum class UnlockMethod { Credential, Biometric }
