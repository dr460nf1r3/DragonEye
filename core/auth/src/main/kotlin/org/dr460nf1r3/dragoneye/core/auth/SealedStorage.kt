package org.dr460nf1r3.dragoneye.core.auth

import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer

/** Keeps a value in a file that is encrypted with a key from the Android Keystore. */
public interface SealedStorage {
    /** Gives the same store for the same [name]. A file that cannot be decrypted has the default value. */
    public fun <T> open(
        name: String,
        serializer: Serializer<T>,
    ): DataStore<T>
}
