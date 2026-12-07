/**
 * Authenticated, versioned PIN verifier, recovery digest and cooldown data.
 */
package com.paperloom.pdf.core.data.vault

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException

/**
 * Private credential data. None of the entered PIN or recovery code is persisted.
 */
internal data class VaultCredentials(
    val pinLength: Int,
    val verifier: VaultPinVerifier,
    val recoveryDigest: ByteArray,
    val pinWait: VaultThrottle = VaultThrottle(),
    val recoveryWait: VaultThrottle = VaultThrottle(),
    val biometric: VaultBiometricProof? = null
) {
    /** Avoids printing credential metadata or verifiers. */
    override fun toString(): String = "VaultCredentials(<redacted>)"
}

/** Keystore-encrypted proof that Android biometrics were enrolled for this vault. */
internal class VaultBiometricProof(val iv: ByteArray, val ciphertext: ByteArray)

/** Stores credentials in a separate encrypted atomic file outside backup directories. */
internal class VaultCredentialFile(private val root: File) {
    private val directory = File(root, "auth")
    private val file = File(directory, "credentials.bin")
    private val keys = VaultKeysets(root)

    /** Reads the complete authenticated record, or null before first PIN setup. */
    fun read(): VaultCredentials? {
        if (!file.exists()) {
            val existingRecords = root.listFiles()?.any { it.name.endsWith(".vault") } == true
            if (existingRecords) throw VaultKeyUnavailable()
            return null
        }
        if (!file.isFile || file.length() !in 1..MAX_RECORD_BYTES) throw IOException("Invalid credential record")
        return file.inputStream().use { source ->
            DataInputStream(keys.open().newDecryptingStream(source, AUTH_AAD)).use { input ->
                if (input.readInt() != RECORD_VERSION) throw IOException("Unsupported credential record")
                val length = input.readInt()
                if (length != 4 && length != 6) throw IOException("Invalid PIN length in credential record")
                val verifier = VaultPinVerifier(
                    input.readBytesOfSize(VAULT_SALT_BYTES),
                    input.readBytesOfSize(VAULT_HASH_BYTES)
                )
                val recovery = input.readBytesOfSize(VAULT_HASH_BYTES)
                val pinWait = input.readThrottle()
                val recoveryWait = input.readThrottle()
                val bio = if (input.readBoolean()) VaultBiometricProof(
                    input.readBytesOfSize(BIOMETRIC_IV_BYTES),
                    input.readBytesOfSize(BIOMETRIC_PROOF_BYTES)
                ) else null
                if (input.read() >= 0) throw IOException("Unexpected credential record data")
                VaultCredentials(length, verifier, recovery, pinWait, recoveryWait, bio)
            }
        }
    }

    /** Replaces [credentials] as one atomically committed, encrypted record. */
    suspend fun write(credentials: VaultCredentials) {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Vault credential directory unavailable")
        val cipher = keys.open()
        atomicVaultWrite(directory, file) { pending ->
            pending.outputStream().use { output ->
                DataOutputStream(cipher.newEncryptingStream(output, AUTH_AAD)).use { sealed ->
                    sealed.writeInt(RECORD_VERSION)
                    sealed.writeInt(credentials.pinLength)
                    sealed.write(credentials.verifier.salt)
                    sealed.write(credentials.verifier.hash)
                    sealed.write(credentials.recoveryDigest)
                    sealed.writeThrottle(credentials.pinWait)
                    sealed.writeThrottle(credentials.recoveryWait)
                    sealed.writeBoolean(credentials.biometric != null)
                    credentials.biometric?.let { proof ->
                        sealed.write(proof.iv)
                        sealed.write(proof.ciphertext)
                    }
                }
            }
        }
    }
}

/** Reads a fixed-size field, failing on early EOF. */
private fun DataInputStream.readBytesOfSize(count: Int): ByteArray = ByteArray(count).also(::readFully)

/** Reads this authenticated record's fixed-size cooldown state. */
private fun DataInputStream.readThrottle(): VaultThrottle =
    VaultThrottle(readInt(), readInt(), readLong(), readLong())

/** Encodes one [throttle] using fixed-size numeric fields. */
private fun DataOutputStream.writeThrottle(throttle: VaultThrottle) {
    writeInt(throttle.failures)
    writeInt(throttle.boot)
    writeLong(throttle.elapsedUntil)
    writeLong(throttle.delayMillis)
}

private const val RECORD_VERSION = 1
private const val MAX_RECORD_BYTES = 4096L
private val AUTH_AAD = "paperloom:vault:credentials:v1".toByteArray(Charsets.UTF_8)
