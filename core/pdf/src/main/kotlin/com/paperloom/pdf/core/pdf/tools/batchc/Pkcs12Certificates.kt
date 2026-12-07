/** Loads PKCS#12 identities locally and creates detached CMS signatures. */
package com.paperloom.pdf.core.pdf.tools.batchc

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.domain.tool.SigningCertificates
import com.paperloom.pdf.core.domain.tool.SigningIdentity
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.pdf.source.DocumentSourceResolver
import org.bouncycastle.asn1.ASN1ObjectIdentifier
import org.bouncycastle.asn1.cms.CMSObjectIdentifiers
import org.bouncycastle.cert.jcajce.JcaCertStore
import org.bouncycastle.cms.CMSSignedDataGenerator
import org.bouncycastle.cms.CMSTypedData
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import java.security.PrivateKey
import java.security.UnrecoverableKeyException
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.inject.Inject
import kotlinx.coroutines.withContext

/** Keeps the PKCS#12 password and private keys out of preferences, saved state and WorkManager. */
internal class Pkcs12Certificates @Inject constructor(
    private val sources: DocumentSourceResolver,
    private val dispatchers: DispatcherProvider
) : SigningCertificates {
    override suspend fun inspect(uri: String, password: String): AppResult<List<SigningIdentity>> =
        withContext(dispatchers.io) {
            runCatchingApp {
                withStore(uri, password) { store, pin ->
                    val aliases = store.aliases().toList()
                    val identities = aliases.mapNotNull { alias ->
                        store.keyMaterial(alias, pin)?.let {
                            SigningIdentity(
                                alias,
                                it.leaf.subjectX500Principal.name,
                                it.leaf.issuerX500Principal.name,
                                it.leaf.notAfter.time
                            )
                        }
                    }
                    if (identities.isEmpty()) {
                        AppResult.Failure(AppError.ToolFailed())
                    } else {
                        AppResult.Success(identities)
                    }
                }
            }.flatMap { it }
        }

    /** Opens the selected identity again and checks it is still suitable when the worker starts. */
    fun identity(uri: String, password: String, alias: String): AppResult<CertificateKey> =
        withStore(uri, password) { store, pin ->
            val material = store.keyMaterial(alias, pin)
            if (material == null) AppResult.Failure(AppError.ToolFailed()) else AppResult.Success(material)
        }

    private fun <T> withStore(
        uri: String,
        password: String,
        read: (KeyStore, CharArray) -> AppResult<T>
    ): AppResult<T> {
        val pin = password.toCharArray()
        try {
            val bytes = sources.openInputStream(PdfDocumentRef(uri)).use { it.readContainer() }
            try {
                val store = KeyStore.getInstance("PKCS12", BouncyCastleProvider())
                try {
                    store.load(bytes.inputStream(), pin)
                } catch (error: IOException) {
                    return AppResult.Failure(AppError.WrongPassword(error))
                }
                return read(store, pin)
            } finally {
                bytes.fill(0)
            }
        } finally {
            pin.fill(0.toChar())
        }
    }
}

private fun InputStream.readContainer(): ByteArray {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    val output = ByteArrayOutputStream()
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (count > MAX_CONTAINER_BYTES - output.size()) throw IOException("Certificate container too large")
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private const val MAX_CONTAINER_BYTES = 8 * 1024 * 1024

/** A private key and the certificate chain embedded in the CMS signature. */
internal class CertificateKey(
    private val key: PrivateKey,
    val leaf: X509Certificate,
    private val chain: List<X509Certificate>,
    private val algorithm: String
) {
    /** Signs PDF byte ranges as detached CMS without copying the entire PDF into memory. */
    fun sign(content: InputStream): ByteArray {
        val provider = BouncyCastleProvider()
        val signer = JcaContentSignerBuilder(algorithm).setProvider(provider).build(key)
        val digests = JcaDigestCalculatorProviderBuilder().setProvider(provider).build()
        return CMSSignedDataGenerator().apply {
            addSignerInfoGenerator(JcaSignerInfoGeneratorBuilder(digests).build(signer, leaf))
            addCertificates(JcaCertStore(chain))
        }.generate(PdfByteRanges(content), false).encoded
    }
}

private fun KeyStore.keyMaterial(alias: String, pin: CharArray): CertificateKey? {
    if (!isKeyEntry(alias)) return null
    val key = try {
        getKey(alias, pin) as? PrivateKey
    } catch (_: UnrecoverableKeyException) {
        null
    } ?: return null
    val leaf = getCertificate(alias) as? X509Certificate ?: return null
    if (!leaf.canSign()) return null
    val algorithm = when (key.algorithm.uppercase(java.util.Locale.ROOT)) {
        "RSA" -> "SHA256withRSA"
        "EC", "ECDSA" -> "SHA256withECDSA"
        else -> return null
    }
    val chain = getCertificateChain(alias)?.filterIsInstance<X509Certificate>().orEmpty()
    return CertificateKey(key, leaf, chain.ifEmpty { listOf(leaf) }, algorithm)
}

private fun X509Certificate.canSign(): Boolean = try {
    checkValidity()
    val usage = keyUsage
    usage == null || usage.getOrNull(0) == true || usage.getOrNull(1) == true
} catch (_: CertificateException) {
    false
}

private class PdfByteRanges(private val input: InputStream) : CMSTypedData {
    override fun getContentType(): ASN1ObjectIdentifier = CMSObjectIdentifiers.data
    override fun getContent(): Any = input

    override fun write(out: OutputStream) {
        input.copyTo(out)
    }
}
