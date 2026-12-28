package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The devices of the relay of a profile. Without a relay URL, each call gives `NotFound`. */
public interface DeviceRegistry {
    public suspend fun offer(profile: Profile): Outcome<PushOffer>

    /** Also replaces the endpoint and the matchers of a device that the relay knows. */
    public suspend fun register(
        profile: Profile,
        device: DeviceId,
        registration: DeviceRegistration,
    ): Outcome<Unit>

    /** Also succeeds if the relay does not know the device. */
    public suspend fun remove(
        profile: Profile,
        device: DeviceId,
    ): Outcome<Unit>
}
