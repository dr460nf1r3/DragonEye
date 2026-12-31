package org.dr460nf1r3.dragoneye.push.unifiedpush

import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStore
import java.security.KeyStoreSpi
import java.security.Security
import java.security.cert.Certificate
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import javax.crypto.spec.SecretKeySpec

private const val KEY_BYTES = 32

internal const val PROVIDER = "BC"

/** A property of the provider, because Java loads this class with another class loader than the test. */
internal const val KEY_CONTENT = "TestKeyContent"

/** Has the same key for each alias. Java creates it by its name. Without [KEY_CONTENT] there is no keystore. */
class OneKeyStore : KeyStoreSpi() {
    private val content = checkNotNull(Security.getProvider(PROVIDER).getProperty(KEY_CONTENT)).toByte()
    private val key = SecretKeySpec(ByteArray(KEY_BYTES) { content }, "AES")

    override fun engineGetKey(
        alias: String,
        password: CharArray?,
    ): Key = key

    override fun engineGetEntry(
        alias: String,
        protection: KeyStore.ProtectionParameter?,
    ): KeyStore.Entry = KeyStore.SecretKeyEntry(key)

    override fun engineContainsAlias(alias: String): Boolean = true

    override fun engineIsKeyEntry(alias: String): Boolean = true

    override fun engineIsCertificateEntry(alias: String): Boolean = false

    override fun engineSize(): Int = 1

    override fun engineAliases(): Enumeration<String> = Collections.emptyEnumeration()

    override fun engineGetCertificateChain(alias: String): Array<Certificate>? = null

    override fun engineGetCertificate(alias: String): Certificate? = null

    override fun engineGetCertificateAlias(certificate: Certificate): String? = null

    override fun engineGetCreationDate(alias: String): Date? = null

    override fun engineSetKeyEntry(
        alias: String,
        key: Key,
        password: CharArray?,
        chain: Array<Certificate>?,
    ) = Unit

    override fun engineSetKeyEntry(
        alias: String,
        key: ByteArray,
        chain: Array<Certificate>?,
    ) = Unit

    override fun engineSetCertificateEntry(
        alias: String,
        certificate: Certificate,
    ) = Unit

    override fun engineDeleteEntry(alias: String) = Unit

    override fun engineStore(
        stream: OutputStream?,
        password: CharArray?,
    ) = Unit

    override fun engineLoad(
        stream: InputStream?,
        password: CharArray?,
    ) = Unit
}
