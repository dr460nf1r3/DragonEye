package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** One push service on the phone. It gives its endpoints, problems and messages to [PushEvents], possibly later. */
public interface PushTransport {
    public val way: PushWay

    /** Whether the phone and the relay can use it now. */
    public suspend fun isAvailable(offer: PushOffer): Boolean

    /** Can be called again for a [profile] that is registered, and then gives the endpoint again. */
    public suspend fun register(
        profile: ProfileId,
        offer: PushOffer,
    )

    /** Also succeeds for a [profile] that is not registered. */
    public suspend fun unregister(profile: ProfileId)
}
