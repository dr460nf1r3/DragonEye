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

/** Takes the place of the Android Keystore, which Robolectric does not have. It only has keys for AES. */
class FakeKeystore : ExternalResource() {
    private val keys: MutableMap<String, SecretKey> = ConcurrentHashMap<String, SecretKey>()

    override fun before() {
        Security.addProvider(Keys())
    }

    override fun after() {
        Security.removeProvider(NAME)
    }

    private inner class Keys : Provider(NAME, 1.0, "The keys of a test") {
        init {
            putService(service(type = "KeyStore", algorithm = NAME) { Store() })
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

    private inner class Store : KeyStoreSpi() {
        override fun engineGetKey(
            alias: String,
            password: CharArray?,
        ): Key? = keys[alias]

        override fun engineContainsAlias(alias: String): Boolean = alias in keys

        override fun engineAliases(): Enumeration<String> = Collections.enumeration(keys.keys)

        override fun engineSize(): Int = keys.size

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

        override fun engineGetCertificate(alias: String): Certificate? = null

        override fun engineGetCreationDate(alias: String): Date? = null

        override fun engineIsCertificateEntry(alias: String): Boolean = false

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
