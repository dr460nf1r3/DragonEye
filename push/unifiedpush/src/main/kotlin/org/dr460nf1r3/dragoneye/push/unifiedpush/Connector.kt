package org.dr460nf1r3.dragoneye.push.unifiedpush

import org.dr460nf1r3.dragoneye.core.notify.PushDistributor

/** The part of the UnifiedPush library that keeps its state on the phone. An instance is one registration. */
internal interface Connector {
    suspend fun installed(): List<PushDistributor>

    /** The package name of the chosen distributor, or null if it is not on the phone any longer. */
    suspend fun saved(): String?

    /** Ends the registrations at another distributor. */
    suspend fun save(packageName: String)

    /**
     * The endpoint comes later to the [UnifiedPushService]. False if the relay gave a [vapidKey] that is not a key, or
     * if the keystore of the phone does not work.
     */
    suspend fun register(
        instance: String,
        vapidKey: String,
    ): Boolean

    /** Also forgets the distributor if it was the last [instance]. */
    suspend fun unregister(instance: String)
}
