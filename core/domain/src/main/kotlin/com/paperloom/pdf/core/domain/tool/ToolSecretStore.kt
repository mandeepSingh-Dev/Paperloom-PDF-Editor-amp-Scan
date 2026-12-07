/**
 * Passwords handed from a tool screen to its processor (`core:domain`, Phase 9, ADR-010).
 *
 * Protect (P9.2) and Unlock (P9.3) need a password inside the background job, but everything that
 * travels to the job is written to disk: the Processing route is kept in saved state and
 * WorkManager stores a job's input `Data` in its database. So the screen puts the password here
 * (process memory only) and sends just the returned id in `ToolOptions`; the processor reads it
 * with [get] and drops it with [remove] when the run succeeds. If the process dies in between,
 * the password is gone and the run fails with E21 `PasswordRequired` (the user types it again).
 *
 * Implemented by `core:data` `InMemoryToolSecretStore` (one per process). Never log values or ids.
 * Pure Kotlin; every function is cheap and thread-safe.
 */
package com.paperloom.pdf.core.domain.tool

/** Short-lived in-memory store for passwords and sensitive document edit drafts. */
interface ToolSecretStore {

    /**
     * Keeps [secret] in memory for a while (see the implementation's expiry).
     *
     * @param secret the password or encoded private draft (may be empty). Never logged.
     * @return a random, unguessable id to put in `ToolOptions` instead of the password.
     */
    fun put(secret: String): String

    /**
     * @param id an id from [put].
     * @return the secret, or null if it was removed, expired or the process restarted.
     */
    fun get(id: String): String?

    /** Forgets the secret behind [id] (no-op for unknown ids). */
    fun remove(id: String)
}
