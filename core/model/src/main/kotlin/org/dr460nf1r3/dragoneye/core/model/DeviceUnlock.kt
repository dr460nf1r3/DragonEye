package org.dr460nf1r3.dragoneye.core.model

/** Asks the person who holds the phone for the fingerprint, the face or the screen lock. */
public interface DeviceUnlock {
    /** Suspends until the person answers. Without a prompt on the screen it refuses at once. */
    public suspend fun request(): UnlockResult
}
