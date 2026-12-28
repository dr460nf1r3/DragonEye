package org.dr460nf1r3.dragoneye.push.unifiedpush

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushTransport
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import javax.inject.Inject

/** The instance of the connector is the ID of the profile. */
internal class UnifiedPushTransport
    @Inject
    constructor(
        private val connector: Connector,
        private val distributors: PushDistributors,
        private val events: PushEvents,
    ) : PushTransport {
        override val way: PushWay = PushWay.UNIFIED_PUSH

        override suspend fun isAvailable(offer: PushOffer): Boolean = distributors.current() != null

        override suspend fun register(
            profile: ProfileId,
            offer: PushOffer,
        ) {
            val isAccepted = connector.register(instance = profile.value, vapidKey = offer.vapidKey)
            if (!isAccepted) events.onProblem(profile, way, PushProblem.SERVICE_FAILED)
        }

        /** Keeps the choice of the user, because a change of the relay ends a registration and starts another one. */
        override suspend fun unregister(profile: ProfileId) {
            val distributor = connector.saved()
            connector.unregister(profile.value)
            if (distributor != null && connector.saved() == null) connector.save(distributor)
        }
    }
