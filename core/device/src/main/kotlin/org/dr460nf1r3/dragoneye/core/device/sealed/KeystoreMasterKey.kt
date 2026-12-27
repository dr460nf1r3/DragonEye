package org.dr460nf1r3.dragoneye.core.device.sealed

import com.google.crypto.tink.Aead
import com.google.crypto.tink.integration.android.AndroidKeystore

/** Android keeps this key outside the app, in secure hardware if the phone has it. */
internal object KeystoreMasterKey : MasterKey {
    private const val ALIAS = "dragoneye-master"

    override fun find(): Aead? = if (AndroidKeystore.hasKey(ALIAS)) AndroidKeystore.getAead(ALIAS) else null

    override fun create(): Aead {
        AndroidKeystore.generateNewAes256GcmKey(ALIAS)
        return AndroidKeystore.getAead(ALIAS)
    }
}
