package org.dr460nf1r3.dragoneye.push.unifiedpush

import org.junit.rules.ExternalResource
import java.security.Security

private const val ENTRY = "KeyStore.AndroidKeyStore"

/** Robolectric has no Android Keystore, and the connector encrypts its private keys with it. */
internal class FakeAndroidKeyStore : ExternalResource() {
    private val provider = Security.getProvider("BC")

    override fun before() {
        provider[ENTRY] = OneKeyStore::class.java.name
    }

    override fun after() = remove()

    /** As on a phone with a broken keystore. */
    fun remove() {
        provider -= ENTRY
    }
}
