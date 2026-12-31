package org.dr460nf1r3.dragoneye

import android.security.keystore.KeyGenParameterSpec
import org.junit.rules.ExternalResource
import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStoreSpi
import java.security.Provider
import java.security.SecureRandom
import java.security.Security
import java.security.UnrecoverableKeyException
import java.security.cert.Certificate
import java.security.spec.AlgorithmParameterSpec
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.KeyGenerator
import javax.crypto.KeyGeneratorSpi
import javax.crypto.SecretKey

private const val NAME = "AndroidKeyStore"
private const val AUTHORITIES = "AndroidCAStore"

/**
 * Takes the place of the stores of Android, which Robolectric does not have. The Android Keystore only has keys for
 * AES, and the user of the phone installed the [authority].
 */
class FakeKeystore(
    private val authority: Certificate? = null,
) : ExternalResource() {
    private val keys: MutableMap<String, SecretKey> = ConcurrentHashMap<String, SecretKey>()

    /** As a phone whose Keystore is busy. It then also says that it has no key. */
    var isBusy = false

    override fun before() {
        Security.addProvider(Keys())
    }

    override fun after() {
        Security.removeProvider(NAME)
    }

    private inner class Keys : Provider(NAME, 1.0, "The keys of a test") {
        init {
            putService(service(type = "KeyStore", algorithm = NAME) { Store(this@FakeKeystore.keys, authority = null) })
            putService(service(type = "KeyStore", algorithm = AUTHORITIES) { Store(mutableMapOf(), authority) })
            putService(service(type = "KeyGenerator", algorithm = "AES") { Generator() })
        }

        private fun service(
            type: String,
            algorithm: String,
            create: () -> Any,
        ) = object : Service(this, type, algorithm, "", null, null) {
            override fun newInstance(parameter: Any?): Any = create()
        }
    }

    private inner class Generator : KeyGeneratorSpi() {
        private var alias = ""

        override fun engineInit(random: SecureRandom?) = Unit

        override fun engineInit(
            keysize: Int,
            random: SecureRandom?,
        ) = Unit

        override fun engineInit(
            params: AlgorithmParameterSpec,
            random: SecureRandom?,
        ) {
            alias = (params as KeyGenParameterSpec).keystoreAlias
        }

        override fun engineGenerateKey(): SecretKey =
            KeyGenerator.getInstance("AES", "SunJCE").generateKey().also { keys[alias] = it }
    }

    private inner class Store(
        private val keys: MutableMap<String, SecretKey>,
        private val authority: Certificate?,
    ) : KeyStoreSpi() {
        private val aliases get() = keys.keys + setOf(AUTHORITIES).filter(::engineIsCertificateEntry)

        override fun engineGetKey(
            alias: String,
            password: CharArray?,
        ): Key? = if (isBusy) throw UnrecoverableKeyException("busy") else keys[alias]

        override fun engineContainsAlias(alias: String): Boolean = !isBusy && alias in aliases

        override fun engineAliases(): Enumeration<String> = Collections.enumeration(aliases)

        override fun engineSize(): Int = aliases.size

        override fun engineIsKeyEntry(alias: String): Boolean = alias in keys

        override fun engineDeleteEntry(alias: String) {
            keys -= alias
        }

        override fun engineLoad(
            stream: InputStream?,
            password: CharArray?,
        ) = Unit

        override fun engineStore(
            stream: OutputStream?,
            password: CharArray?,
        ) = Unit

        override fun engineGetCertificateChain(alias: String): Array<Certificate>? = null

        override fun engineGetCertificate(alias: String): Certificate? = authority.takeIf { alias == AUTHORITIES }

        override fun engineGetCreationDate(alias: String): Date? = null

        override fun engineIsCertificateEntry(alias: String): Boolean = engineGetCertificate(alias) != null

        override fun engineGetCertificateAlias(certificate: Certificate): String? = null

        override fun engineSetKeyEntry(
            alias: String,
            key: Key,
            password: CharArray?,
            chain: Array<out Certificate>?,
        ) = error("Only the generator makes a key")

        override fun engineSetKeyEntry(
            alias: String,
            key: ByteArray,
            chain: Array<out Certificate>?,
        ) = error("Only the generator makes a key")

        override fun engineSetCertificateEntry(
            alias: String,
            certificate: Certificate,
        ) = error("Only the generator makes a key")
    }
}
