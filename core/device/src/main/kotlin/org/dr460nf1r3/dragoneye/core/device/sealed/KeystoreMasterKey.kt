package org.dr460nf1r3.dragoneye.core.device.sealed

import com.google.crypto.tink.Aead
import com.google.crypto.tink.integration.android.AndroidKeystore
import java.security.KeyStore

/** Android keeps this key outside the app, in secure hardware if the phone has it. */
internal object KeystoreMasterKey : MasterKey {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "dragoneye-master"

    /** `AndroidKeystore.hasKey` also says no during a fault. `getKey` then throws and gives null only without a key. */
    override fun find(): Aead? {
        val keys = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        return keys.getKey(ALIAS, null)?.let { AndroidKeystore.getAead(ALIAS) }
    }

    override fun create(): Aead {
        AndroidKeystore.generateNewAes256GcmKey(ALIAS)
        return AndroidKeystore.getAead(ALIAS)
    }
}
