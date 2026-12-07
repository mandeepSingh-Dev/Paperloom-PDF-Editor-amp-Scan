/**
 * Auth-per-use Android Keystore operations for enrollment and vault unlock.
 */
package com.paperloom.pdf.core.data.vault

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** The separate key can be recovered by PIN re-enrollment after Android invalidates it. */
internal object VaultBiometricKey {
    /** Opens an enrollment cipher. The repository requires a credential-authenticated session. */
    fun enrollment(): Cipher {
        val keyStore = store()
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        return try {
            encrypt(existing ?: generate())
        } catch (_: KeyPermanentlyInvalidatedException) {
            keyStore.deleteEntry(KEY_ALIAS)
            encrypt(generate())
        }
    }

    /** Opens a decrypt operation for the previously enrolled [proof]. */
    fun unlock(proof: VaultBiometricProof): Cipher {
        val key = store().getKey(KEY_ALIAS, null) as? SecretKey ?: throw VaultKeyUnavailable()
        return Cipher.getInstance(TRANSFORM).apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, proof.iv))
        }
    }

    /** Finalizes enrollment only after Android unlocks this [cipher]. */
    fun finishEnrollment(cipher: Cipher): VaultBiometricProof {
        cipher.updateAAD(BIO_AAD)
        return VaultBiometricProof(cipher.iv, cipher.doFinal(PROOF))
    }

    /** Finalizes and checks the proof once after Android unlocks this [cipher]. */
    fun finishUnlock(cipher: Cipher, proof: VaultBiometricProof): Boolean {
        cipher.updateAAD(BIO_AAD)
        return MessageDigest.isEqual(PROOF, cipher.doFinal(proof.ciphertext))
    }

    /** The Android Keystore containing the biometric key. */
    private fun store(): KeyStore = KeyStore.getInstance(STORE).apply { load(null) }

    /** Creates an encryption operation bound to [key]. */
    private fun encrypt(key: SecretKey): Cipher = Cipher.getInstance(TRANSFORM).apply {
        init(Cipher.ENCRYPT_MODE, key)
    }

    /** Creates an auth-per-use strong biometric key across the app's supported Android versions. */
    @Suppress("DEPRECATION") // The per-use equivalent of setUserAuthenticationParameters on API 28–29.
    private fun generate(): SecretKey {
        val parameters = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setKeySize(KEY_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            parameters.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            parameters.setUserAuthenticationValidityDurationSeconds(-1)
        }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE).apply {
            init(parameters.build())
        }.generateKey()
    }

    private const val STORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "paperloom_vault_biometric_v1"
    private const val TRANSFORM = "AES/GCM/NoPadding"
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private val PROOF = ByteArray(16) { it.toByte() }
    private val BIO_AAD = "paperloom:vault:biometric:v1".toByteArray(Charsets.UTF_8)
}

internal const val BIOMETRIC_IV_BYTES = 12
internal const val BIOMETRIC_PROOF_BYTES = 32
