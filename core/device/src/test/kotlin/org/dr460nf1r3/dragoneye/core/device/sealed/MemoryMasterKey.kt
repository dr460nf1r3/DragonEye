package org.dr460nf1r3.dragoneye.core.device.sealed

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.aead.AeadConfig2026
import com.google.crypto.tink.aead.PredefinedAeadParameters
import java.security.GeneralSecurityException

/** Takes the place of the Android Keystore, which Robolectric does not have. */
internal class MemoryMasterKey : MasterKey {
    private var key: Aead? = null

    /** The next access to the key fails with it. */
    var fault: Exception? = null

    /** The next use of a new key fails with it. */
    var encryptionFault: GeneralSecurityException? = null

    fun lose() {
        key = null
    }

    override fun find(): Aead? {
        fault?.let { throw it }
        return key
    }

    override fun create(): Aead {
        fault?.let { throw it }
        val algorithms = AeadConfig2026.get()
        val keySet = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, algorithms)
        return Faulty(keySet.getPrimitive(algorithms, Aead::class.java)).also { key = it }
    }

    private inner class Faulty(
        private val key: Aead,
    ) : Aead by key {
        override fun encrypt(
            plaintext: ByteArray,
            associatedData: ByteArray?,
        ): ByteArray {
            encryptionFault?.let { throw it }
            return key.encrypt(plaintext, associatedData)
        }
    }
}
