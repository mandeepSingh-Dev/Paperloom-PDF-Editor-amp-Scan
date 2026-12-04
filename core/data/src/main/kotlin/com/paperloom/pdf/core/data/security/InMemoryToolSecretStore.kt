/**
 * The process-memory [ToolSecretStore] (`core:data`, Phase 9, ADR-010).
 *
 * Holds the passwords Protect / Unlock hand to their background job. Nothing is written to disk,
 * so a password never ends up in WorkManager's database, saved state or a backup. Entries expire
 * after [EXPIRY_MILLIS] (long enough for a big file's run and a Retry, short enough that a
 * forgotten entry doesn't linger) and are dropped by the processor after a successful run. Bound
 * as a singleton in `di/DataModule`.
 */
package com.paperloom.pdf.core.data.security

import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Thread-safe, expiring map of tool passwords. */
@Singleton
internal class InMemoryToolSecretStore @Inject constructor(private val time: TimeSource) : ToolSecretStore {

    /** One stored password and when it was put. */
    private class Entry(val secret: String, val createdAt: Long)

    private val entries = ConcurrentHashMap<String, Entry>()

    override fun put(secret: String): String {
        dropExpired()
        // A random UUID: unguessable and carries nothing about the password or file.
        val id = UUID.randomUUID().toString()
        entries[id] = Entry(secret, time.nowMillis())
        return id
    }

    override fun get(id: String): String? {
        dropExpired()
        return entries[id]?.secret
    }

    override fun remove(id: String) {
        entries.remove(id)
    }

    /** Removes entries older than [EXPIRY_MILLIS]. */
    private fun dropExpired() {
        val now = time.nowMillis()
        entries.entries.removeIf { now - it.value.createdAt > EXPIRY_MILLIS }
    }

    private companion object {
        /** 30 minutes. */
        const val EXPIRY_MILLIS = 30L * 60 * 1000
    }
}
