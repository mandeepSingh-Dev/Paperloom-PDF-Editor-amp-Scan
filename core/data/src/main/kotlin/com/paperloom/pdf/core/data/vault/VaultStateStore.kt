/**
 * Authenticated vault setup state stored in a no-backup Preferences DataStore.
 */
package com.paperloom.pdf.core.data.vault

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.crypto.tink.StreamingAead
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.Base64
import kotlinx.coroutines.flow.first

/**
 * Authenticates a versioned readiness marker independently of the encrypted PDF records.
 *
 * @param root private no-backup vault directory.
 */
internal class VaultStateStore(root: File) {
    private val preferences = PreferenceDataStoreFactory.create(
        produceFile = { File(root, "vault_state.preferences_pb") }
    )

    /** Returns the stored ciphertext, or null before setup completes. */
    suspend fun marker(): String? = preferences.data.first()[MARKER]

    /** Creates a readiness marker protected by [cipher] for this installation. */
    suspend fun initialize(cipher: StreamingAead) {
        val buffer = ByteArrayOutputStream()
        cipher.newEncryptingStream(buffer, STATE_AAD).use { it.write(READY) }
        val sealed = Base64.getEncoder().encodeToString(buffer.toByteArray())
        preferences.edit { it[MARKER] = sealed }
    }

    /** Verifies [encoded] with [cipher], rejecting damaged or substituted state. */
    fun verify(cipher: StreamingAead, encoded: String) {
        if (encoded.length !in 1..MAX_ENCODED_MARKER) throw VaultKeyUnavailable()
        try {
            val bytes = Base64.getDecoder().decode(encoded)
            cipher.newDecryptingStream(ByteArrayInputStream(bytes), STATE_AAD).use { input ->
                if (!input.readBytes().contentEquals(READY)) throw VaultKeyUnavailable()
            }
        } catch (e: IllegalArgumentException) {
            throw VaultKeyUnavailable(e)
        } catch (e: IOException) {
            throw VaultKeyUnavailable(e)
        } catch (e: GeneralSecurityException) {
            if (e is VaultKeyUnavailable) throw e
            throw VaultKeyUnavailable(e)
        }
    }

    private companion object {
        val MARKER = stringPreferencesKey("sealed_storage_state")
        val STATE_AAD = "paperloom:vault:state:v1".toByteArray(Charsets.UTF_8)
        val READY = "ready:v1".toByteArray(Charsets.UTF_8)
        const val MAX_ENCODED_MARKER = 512
    }
}
