/**
 * Values returned by the app-private encrypted vault storage.
 */
package com.paperloom.pdf.core.model.vault

import java.util.UUID

/** Readiness of on-device storage; PIN and biometric state are managed separately. */
enum class VaultStorageStatus {
    /** No vault storage has been prepared. */
    NotPrepared,

    /** Storage can be authenticated with the current device's Keystore. */
    Ready
}

/**
 * Metadata decrypted for an authorized vault caller.
 *
 * @property id opaque storage identity.
 * @property displayName name copied from the original provider.
 * @property sizeBytes original provider's reported size, or -1 when unavailable.
 * @property addedAtMillis when the copy was added.
 */
data class VaultEntry(val id: UUID, val displayName: String, val sizeBytes: Long, val addedAtMillis: Long) {
    /** Keeps file names and storage identities out of diagnostics. */
    override fun toString(): String = "VaultEntry(<redacted>)"
}
