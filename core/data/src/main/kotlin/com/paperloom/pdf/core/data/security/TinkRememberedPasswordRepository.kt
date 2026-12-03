/**
 * [RememberedPasswordRepository] backed by Tink + Preferences DataStore (`core:data`, P6.3, ADR-007).
 *
 * How a password is stored:
 * - An AES-256-GCM Tink keyset is created on first use. The keyset itself sits in a private
 *   SharedPreferences file, encrypted by a master key that lives in the Android Keystore and never
 *   leaves it ([AndroidKeysetManager]). `EncryptedSharedPreferences` / Jetpack Security is
 *   deprecated (BUILD_PLAN §9), which is why Tink is used directly.
 * - Each password is encrypted with that keyset and written, Base64-encoded, to its own DataStore
 *   file (`remembered_passwords.preferences_pb`), separate from settings.
 * - The entry key is the SHA-256 of the document URI, so this file holds no URIs (ADR-007). The
 *   same hash is the AEAD's associated data: a ciphertext copied to another entry won't decrypt.
 *
 * Nothing here is logged except error codes and exception types. Bound in `di/DataModule`.
 */
package com.paperloom.pdf.core.data.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.data.file.WriteThrowableMapper
import com.paperloom.pdf.core.domain.viewer.RememberedPasswordRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Encrypted per-document password memory. One instance per process (it owns its DataStore file). */
@Singleton
internal class TinkRememberedPasswordRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : RememberedPasswordRepository {

    /**
     * Created on first use, not at injection: building it touches the Keystore (tens of ms) and
     * must happen on IO. A second DataStore on the same file would throw, hence the singleton.
     */
    private val dataStore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { context.preferencesDataStoreFile(STORE_FILE) }
        )
    }

    private val aeadLock = Mutex()
    private var aead: Aead? = null

    override suspend fun get(document: PdfDocumentRef): AppResult<String?> = withContext(dispatchers.io) {
        val id = documentId(document)
        val stored = runCatchingApp { dataStore.data.first()[stringPreferencesKey(id)] }
        val encoded = when (stored) {
            is AppResult.Success -> stored.value ?: return@withContext AppResult.Success(null)
            is AppResult.Failure -> return@withContext stored.also { logFailure("read", it.error.code) }
        }
        decryptOrNull(id, encoded)?.let { AppResult.Success(it) } ?: run {
            // Keystore key gone (device reset, lock-screen change on some phones) or data damaged:
            // the password can't be recovered, so drop the entry and let the user type it again.
            forget(document)
            AppResult.Success(null)
        }
    }

    override suspend fun remember(document: PdfDocumentRef, password: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            val id = documentId(document)
            runCatchingApp(WriteThrowableMapper) {
                val cipherText = aead().encrypt(password.toByteArray(Charsets.UTF_8), id.toByteArray(Charsets.UTF_8))
                val encoded = Base64.getEncoder().encodeToString(cipherText)
                dataStore.edit { it[stringPreferencesKey(id)] = encoded }
                Unit
            }.onFailure { logFailure("write", it.code) }
        }

    override suspend fun forget(document: PdfDocumentRef): AppResult<Unit> = withContext(dispatchers.io) {
        val id = documentId(document)
        runCatchingApp(WriteThrowableMapper) {
            dataStore.edit { it.remove(stringPreferencesKey(id)) }
            Unit
        }.onFailure { logFailure("delete", it.code) }
    }

    /** Decrypts one stored value; null when it can't be (wrong key, damaged data, Keystore error). */
    private suspend fun decryptOrNull(id: String, encoded: String): String? {
        val result = runCatchingApp {
            val cipherText = Base64.getDecoder().decode(encoded)
            String(aead().decrypt(cipherText, id.toByteArray(Charsets.UTF_8)), Charsets.UTF_8)
        }
        return when (result) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> {
                logger.w(TAG) { "decrypt failed (${result.error.cause?.javaClass?.simpleName})" }
                null
            }
        }
    }

    /**
     * The AEAD primitive, built once. Throws [GeneralSecurityException] or `IOException` when the
     * Keystore is unavailable; callers wrap it in `runCatchingApp`.
     */
    private suspend fun aead(): Aead = aeadLock.withLock {
        aead ?: run {
            AeadConfig.register()
            val handle = AndroidKeysetManager.Builder()
                .withSharedPref(context, KEYSET_NAME, KEYSET_PREFS)
                .withKeyTemplate(KeyTemplates.get(KEY_TEMPLATE))
                .withMasterKeyUri(MASTER_KEY_URI)
                .build()
                .keysetHandle
            handle.getPrimitive(RegistryConfiguration.get(), Aead::class.java).also { aead = it }
        }
    }

    /** SHA-256 of the URI as hex: a stable entry key that doesn't reveal the URI. */
    private fun documentId(document: PdfDocumentRef): String =
        MessageDigest.getInstance(HASH_ALGORITHM)
            .digest(document.uri.toByteArray(Charsets.UTF_8))
            .joinToString(separator = "") { HEX_FORMAT.format(Locale.ROOT, it) }

    private fun logFailure(operation: String, code: ErrorCode) {
        logger.w(TAG) { "remembered password $operation failed: $code" }
    }

    private companion object {
        const val TAG = "PasswordMemory"
        const val STORE_FILE = "remembered_passwords"

        // Never rename these: existing keysets (and so every stored password) would be lost.
        const val KEYSET_NAME = "remembered_passwords_keyset"
        const val KEYSET_PREFS = "paperloom_password_keyset"
        const val MASTER_KEY_URI = "android-keystore://paperloom_password_master_key"
        const val KEY_TEMPLATE = "AES256_GCM"

        const val HASH_ALGORITHM = "SHA-256"
        const val HEX_FORMAT = "%02x"
    }
}
