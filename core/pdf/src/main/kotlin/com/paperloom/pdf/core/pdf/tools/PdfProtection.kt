/**
 * Password protection helpers for the security tools (`core:pdf`, Phase 9).
 *
 * Protect (P9.2) encrypts a file with the user's password; Compress (P9.1) and Unlock (P9.3) have
 * to save files that stay encrypted. PdfBox can't save a loaded encrypted document without a new
 * protection policy, so [keepLimits] applies one again that keeps the file's permissions (the
 * same approach as `PdfBoxPageOpsRepository` in P4.6). Passwords are never logged. Blocking only
 * in the sense of PdfBox calls; call on IO.
 */
package com.paperloom.pdf.core.pdf.tools

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import java.util.UUID

/** Applies standard (password) encryption. */
internal object PdfProtection {

    /** AES-256 (PDF 2.0 / Acrobat X+ "AESV3"), the default. */
    const val AES_256_BITS = 256

    /** AES-128 ("AESV2"), for very old readers. */
    const val AES_128_BITS = 128

    /**
     * Marks [document] to be saved encrypted (takes effect on `save`).
     *
     * @param userPassword needed to open the file; empty = opens without one.
     * @param ownerPassword grants full rights (changing security, lifting limits).
     * @param keyBits [AES_256_BITS] or [AES_128_BITS]; AES is always used, never RC4.
     * @param permissions what someone with only the user password may do; all allowed by default.
     */
    fun protect(
        document: PDDocument,
        userPassword: String,
        ownerPassword: String,
        keyBits: Int = AES_256_BITS,
        permissions: AccessPermission = AccessPermission()
    ) {
        val policy = StandardProtectionPolicy(ownerPassword, userPassword, permissions)
        policy.encryptionKeyLength = keyBits
        // Without this PdfBox picks RC4 for 128-bit keys; 256-bit is always AES.
        policy.isPreferAES = true
        document.protect(policy)
    }

    /**
     * Re-protects a loaded encrypted [document] so it can be saved: it opens without a password
     * and keeps the print / copy / edit limits it was opened with, now with AES-256. The original
     * owner password isn't known, so a random one is set: nobody can lift the limits with the old
     * one afterwards (the user can still with this app's Unlock if they know an owner password of
     * the original).
     */
    fun keepLimits(document: PDDocument) {
        protect(
            document = document,
            userPassword = "",
            ownerPassword = UUID.randomUUID().toString(),
            permissions = document.currentAccessPermission
        )
    }
}
