package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer

/** Keeps the devices of all relays in memory. */
class FakeDeviceRegistry(
    var offer: PushOffer = PushOffer(vapidKey = "key"),
    /** Each call fails with this error while it is not null. */
    var error: StackError? = null,
) : DeviceRegistry {
    val devices = mutableMapOf<DeviceId, PushEndpoint>()

    override suspend fun offer(profile: Profile): Outcome<PushOffer> = errorFor(profile).orElse { offer }

    override suspend fun register(
        profile: Profile,
        device: DeviceId,
        endpoint: PushEndpoint,
    ): Outcome<Unit> = errorFor(profile).orElse { devices[device] = endpoint }

    override suspend fun remove(
        profile: Profile,
        device: DeviceId,
    ): Outcome<Unit> =
        errorFor(profile).orElse {
            devices -= device
        }

    private fun errorFor(profile: Profile) = error ?: StackError.NotFound.takeIf { profile.relayUrl == null }
}
