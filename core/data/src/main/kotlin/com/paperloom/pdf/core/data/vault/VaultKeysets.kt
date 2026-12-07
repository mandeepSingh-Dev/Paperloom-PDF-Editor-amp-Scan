/**
 * Device-bound Tink streaming keys and durable atomic writes for vault storage.
 */
package com.paperloom.pdf.core.data.vault

import com.google.crypto.tink.BinaryKeysetReader
import com.google.crypto.tink.BinaryKeysetWriter
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.StreamingAead
import com.google.crypto.tink.integration.android.AndroidKeystoreKmsClient
import com.google.crypto.tink.streamingaead.PredefinedStreamingAeadParameters
import com.google.crypto.tink.streamingaead.StreamingAeadConfig
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.security.KeyStore
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** An existing vault cannot be unlocked with the current device key. */
internal class VaultKeyUnavailable(cause: Throwable? = null) : GeneralSecurityException(cause)

/**
 * Loads the vault streaming keyset under its dedicated Android Keystore key.
 *
 * @param root app-private vault directory outside backup and FileProvider paths.
 */
internal class VaultKeysets(private val root: File) {
    private val file = File(root, "keyset.bin")

    /** Whether an encrypted keyset exists on disk. */
    val exists: Boolean get() = file.exists()

    /** Reads only the encrypted keyset format. A missing or unusable master key never provisions a replacement. */
    fun open(): StreamingAead = keyOperation {
        if (!file.isFile || file.length() !in 1..MAX_KEYSET_BYTES) throw VaultKeyUnavailable()
        val master = AndroidKeystoreKmsClient().getAead(MASTER_URI)
        file.inputStream().use { input ->
            KeysetHandle.readWithAssociatedData(BinaryKeysetReader.withInputStream(input), master, KEYSET_AAD)
                .getPrimitive(RegistryConfiguration.get(), StreamingAead::class.java)
        }
    }

    /** Creates a new wrapped keyset for an empty vault. An interrupted first setup can reuse its master key. */
    suspend fun create() {
        if (exists) return
        val master = keyOperation {
            val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (!store.containsAlias(MASTER_ALIAS)) AndroidKeystoreKmsClient.generateNewAeadKey(MASTER_URI)
            AndroidKeystoreKmsClient().getAead(MASTER_URI)
        }
        atomicVaultWrite(root, file) { pending ->
            val handle = keyOperation {
                KeysetHandle.generateNew(PredefinedStreamingAeadParameters.AES256_GCM_HKDF_1MB)
            }
            pending.outputStream().use { output ->
                handle.writeWithAssociatedData(BinaryKeysetWriter.withOutputStream(output), master, KEYSET_AAD)
            }
        }
    }

    /** Maps unusable Keystore or keyset state to E80 through the repository. */
    private inline fun <T> keyOperation(block: () -> T): T = try {
        StreamingAeadConfig.register()
        block()
    } catch (e: VaultKeyUnavailable) {
        throw e
    } catch (e: GeneralSecurityException) {
        throw VaultKeyUnavailable(e)
    } catch (e: IOException) {
        throw VaultKeyUnavailable(e)
    }

    private companion object {
        const val MASTER_ALIAS = "paperloom_vault_master_v1"
        const val MASTER_URI = "android-keystore://$MASTER_ALIAS"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val MAX_KEYSET_BYTES = 64L * 1024
        val KEYSET_AAD = "paperloom:vault:keyset:v1".toByteArray(Charsets.UTF_8)
    }
}

/**
 * Fsyncs a completed [write] before atomically publishing [target] inside [directory].
 *
 * On interruption the previous file, if any, remains untouched; the pending file contains only ciphertext.
 */
internal suspend fun atomicVaultWrite(directory: File, target: File, write: suspend (File) -> Unit) {
    val pending = File.createTempFile("pending-", ".part", directory)
    try {
        write(pending)
        FileOutputStream(pending, true).use { it.fd.sync() }
        currentCoroutineContext().ensureActive()
        Files.move(
            pending.toPath(), target.toPath(),
            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING
        )
    } finally {
        pending.delete()
    }
}
