/** Certificate identification performed on the device before a signing job is queued. */
package com.paperloom.pdf.core.domain.tool

import com.paperloom.pdf.core.common.result.AppResult

/** A usable PKCS#12 signing identity. The private key remains inside the PDF engine. */
data class SigningIdentity(val alias: String, val subject: String, val issuer: String, val expiresAtMillis: Long) {
    override fun toString(): String = "SigningIdentity(<redacted>)"
}

/** Reads local .p12/.pfx containers without importing keys into a persistent app store. */
interface SigningCertificates {
    /** Returns currently valid signing identities in [uri] using its [password]. */
    suspend fun inspect(uri: String, password: String): AppResult<List<SigningIdentity>>
}
