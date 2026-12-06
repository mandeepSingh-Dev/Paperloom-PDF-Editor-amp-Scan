/**
 * Client-side Play receipt verification (core:billing). Checks the signed payload before it can grant access.
 */
package com.paperloom.pdf.core.billing

import com.android.billingclient.api.Purchase
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.inject.Inject

/**
 * Checks Play signatures against the configured app licensing key.
 *
 * @param config supplies the public key. The private signing key stays with Google Play.
 */
internal class PlaySignatureVerifier @Inject constructor(config: PlayBillingConfig) {
    private val publicKey = try {
        val encoded = Base64.getDecoder().decode(config.licensingPublicKey)
        KeyFactory.getInstance(KEY_ALGORITHM).generatePublic(X509EncodedKeySpec(encoded))
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /** Whether the configured signing key can be used for verification. */
    val isConfigured: Boolean get() = publicKey != null

    /**
     * Verifies the Play signature on [purchase].
     *
     * @return true only if the receipt matches the configured key.
     */
    fun verify(purchase: Purchase): Boolean = try {
        val verifier = Signature.getInstance(SIGNATURE_ALGORITHM)
        verifier.initVerify(publicKey)
        verifier.update(purchase.originalJson.toByteArray(Charsets.UTF_8))
        verifier.verify(Base64.getDecoder().decode(purchase.signature))
    } catch (_: GeneralSecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

    private companion object {
        const val KEY_ALGORITHM = "RSA"
        // Google Play signs this receipt format with SHA1withRSA.
        const val SIGNATURE_ALGORITHM = "SHA1withRSA"
    }
}
