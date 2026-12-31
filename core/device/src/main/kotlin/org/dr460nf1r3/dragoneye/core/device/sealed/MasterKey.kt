package org.dr460nf1r3.dragoneye.core.device.sealed

import com.google.crypto.tink.Aead

/** The key that encrypts the key set of the app. */
internal interface MasterKey {
    /** Null only if the Keystore says that there is no key. Each other fault is an exception. */
    fun find(): Aead?

    /** Replaces the key, so nothing that the old key encrypted can be read again. */
    fun create(): Aead
}
