package org.dr460nf1r3.dragoneye.core.device.sealed

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.aead.AeadConfig2026
import com.google.crypto.tink.aead.PredefinedAeadParameters

/** Takes the place of the Android Keystore, which Robolectric does not have. */
internal class MemoryMasterKey : MasterKey {
    private var key: Aead? = null

    /** The next access to the key fails with it. */
    var fault: Exception? = null

    /** The Keystore says that it has no key, although it has one. */
    var isHidden = false

    /** The same for the next answers only. */
    var missedAnswers = 0

    override fun find(): Aead? {
        fault?.let { throw it }
        val isMissed = isHidden || missedAnswers > 0
        if (missedAnswers > 0) missedAnswers--
        return key.takeUnless { isMissed }
    }

    override fun create(): Aead {
        val algorithms = AeadConfig2026.get()
        val keySet = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, algorithms)
        return keySet.getPrimitive(algorithms, Aead::class.java).also { key = it }
    }
}
