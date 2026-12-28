package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.core.notify.PushTransport
import org.dr460nf1r3.dragoneye.core.notify.PushWay

/** Records the registrations. The test gives the endpoint to `PushEvents`, as a push service does it later. */
class FakePushTransport(
    override val way: PushWay,
    /** False for example without a distributor or without the Play services. */
    var isAvailable: Boolean = true,
) : PushTransport {
    val registered = mutableMapOf<ProfileId, PushOffer>()

    override suspend fun isAvailable(offer: PushOffer): Boolean = isAvailable

    override suspend fun register(
        profile: ProfileId,
        offer: PushOffer,
    ) {
        registered[profile] = offer
    }

    override suspend fun unregister(profile: ProfileId) {
        registered -= profile
    }
}
