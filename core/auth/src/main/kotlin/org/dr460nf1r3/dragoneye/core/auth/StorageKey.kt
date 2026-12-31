package org.dr460nf1r3.dragoneye.core.auth

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** The key of the Android Keystore that all encrypted files and the kept data need. */
public interface StorageKey {
    /**
     * True if the Keystore said at the last attempt that it does not have the key. Nobody can read the files then. A
     * Keystore that does not answer is not a reason.
     */
    public val missing: Flow<Boolean>

    /**
     * Makes a new key, so all encrypted data is lost and its files start empty. Only the user can decide this. It
     * changes nothing if the Keystore has the key again. After a failure, the user can try again.
     */
    public suspend fun replaceMissing(): Outcome<Unit>
}
